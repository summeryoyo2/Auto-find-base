package com.zerooii.oii.scanner;

import com.zerooii.oii.OiiClient;
import com.zerooii.oii.config.OiiConfig;
import com.zerooii.oii.network.DiscordWebhook;
import com.zerooii.oii.render.BlockAlertToast;
import net.minecraft.block.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;

import java.util.*;

/**
 * Scans loaded chunks for target blocks (chests, hoppers, shulker boxes, etc.)
 * Scans incrementally (2 chunks per tick) to avoid performance issues.
 *
 * v1.6.3: When a container is found, BaseDetector checks a 10-block radius
 * for house-related blocks to determine if it's a player base.
 *
 * Target block categories for toast alerts:
 * - Block Entities: chest, trapped_chest, shulker_box (all colors), hopper,
 *   dispenser, dropper, crafter, barrel
 * - Regular Blocks: rail, powered_rail, detector_rail, activator_rail,
 *   piston, sticky_piston
 */
public class BlockScanner {

    // Track which chunks have been scanned (using packed long for efficiency)
    private final Set<Long> scannedChunks = new HashSet<>();

    // Alert tracker for duplicate prevention
    private final AlertTracker alertTracker = new AlertTracker();

    // Toast rate limiter: only 1 toast per TOAST_COOLDOWN_TICKS
    private int toastCooldown = 0;
    private static final int TOAST_COOLDOWN_TICKS = 60; // 3 seconds between toasts

    // Scanning rate: chunks per tick
    private static final int CHUNKS_PER_TICK = 2;

    // Track total chunks scanned for HUD display
    private int totalChunksScanned = 0;
    private int totalChunksInRange = 0;

    // Cooldown to prevent base alert spam
    private int baseAlertCooldown = 0;
    private static final int BASE_ALERT_COOLDOWN_TICKS = 100; // 5 seconds

    // Container categories that trigger proximity check
    private static final Set<String> CONTAINER_CATEGORIES = Set.of(
        "chest", "barrel", "shulker_box"
    );

    /**
     * Called every client tick when Find Base mode is active.
     */
    public void tick(MinecraftClient client) {
        if (client.world == null || client.player == null) return;

        // Decrease cooldowns
        if (baseAlertCooldown > 0) baseAlertCooldown--;
        if (toastCooldown > 0) toastCooldown--;

        OiiConfig config = OiiConfig.getInstance();
        ClientWorld world = client.world;

        int playerChunkX = client.player.getBlockPos().getX() >> 4;
        int playerChunkZ = client.player.getBlockPos().getZ() >> 4;
        int chunkRange = config.scanRange / 16;

        // Find unscanned chunks within range, sorted by distance to player
        List<ChunkPos> chunksToScan = new ArrayList<>();
        totalChunksInRange = 0;

        for (int cx = playerChunkX - chunkRange; cx <= playerChunkX + chunkRange; cx++) {
            for (int cz = playerChunkZ - chunkRange; cz <= playerChunkZ + chunkRange; cz++) {
                totalChunksInRange++;
                long key = ChunkPos.toLong(cx, cz);
                if (!scannedChunks.contains(key)) {
                    // Check if chunk is loaded
                    if (world.getChunkManager().isChunkLoaded(cx, cz)) {
                        chunksToScan.add(new ChunkPos(cx, cz));
                    }
                }
            }
        }

        // Sort by distance to player (scan closest first)
        chunksToScan.sort((a, b) -> {
            int distA = Math.abs(a.x - playerChunkX) + Math.abs(a.z - playerChunkZ);
            int distB = Math.abs(b.x - playerChunkX) + Math.abs(b.z - playerChunkZ);
            return Integer.compare(distA, distB);
        });

        // Scan up to CHUNKS_PER_TICK chunks
        int scanned = 0;
        for (ChunkPos chunkPos : chunksToScan) {
            if (scanned >= CHUNKS_PER_TICK) break;
            scanChunk(world, chunkPos, client);
            scannedChunks.add(ChunkPos.toLong(chunkPos.x, chunkPos.z));
            totalChunksScanned++;
            scanned++;
        }
    }

    /**
     * Scan all blocks in a chunk for target block types.
     */
    private void scanChunk(ClientWorld world, ChunkPos chunkPos, MinecraftClient client) {
        int startX = chunkPos.x << 4;
        int startZ = chunkPos.z << 4;
        int bottomY = world.getBottomY();
        int topY = world.getBottomY() + world.getHeight();

        BlockPos.Mutable mutablePos = new BlockPos.Mutable();

        for (int x = startX; x < startX + 16; x++) {
            for (int z = startZ; z < startZ + 16; z++) {
                for (int y = bottomY; y < topY; y++) {
                    mutablePos.set(x, y, z);
                    BlockState state = world.getBlockState(mutablePos);

                    if (state.isAir()) continue;

                    String category = categorizeBlock(state);
                    if (category != null) {
                        BlockPos immutablePos = mutablePos.toImmutable();
                        handleFoundBlock(category, state, immutablePos, client, world);
                    }
                }
            }
        }
    }

    /**
     * Categorize a block state into a target category, or null if not a target.
     */
    private String categorizeBlock(BlockState state) {
        Block block = state.getBlock();

        // Chest & Trapped Chest
        if (block == Blocks.CHEST || block == Blocks.TRAPPED_CHEST) return "chest";

        // Hopper
        if (block == Blocks.HOPPER) return "hopper";

        // Shulker Box (all 17 variants)
        if (block instanceof ShulkerBoxBlock) return "shulker_box";

        // Dispenser
        if (block == Blocks.DISPENSER) return "dispenser";

        // Dropper
        if (block == Blocks.DROPPER) return "dropper";

        // Crafter
        if (block == Blocks.CRAFTER) return "crafter";

        // Barrel
        if (block == Blocks.BARREL) return "barrel";

        // Pistons
        if (block == Blocks.PISTON || block == Blocks.STICKY_PISTON) return "piston";

        // Rails (all types)
        if (block instanceof AbstractRailBlock) return "rail";

        return null;
    }

    /**
     * Handle a newly found target block.
     * Uses cooldown-based rate limiting to prevent toast spam.
     * For container blocks, triggers proximity-based base detection.
     */
    private void handleFoundBlock(String category, BlockState state, BlockPos pos,
                                   MinecraftClient client, ClientWorld world) {
        // Check if already alerted
        if (alertTracker.isAlerted(pos)) return;

        // Mark as alerted
        alertTracker.markAlerted(pos);

        // Show toast only if cooldown is ready (rate limit: 1 toast per 3 seconds)
        // Skip rails entirely — too noisy
        OiiConfig config = OiiConfig.getInstance();
        if (config.toastEnabled && !category.equals("rail") && toastCooldown <= 0) {
            toastCooldown = TOAST_COOLDOWN_TICKS;
            String blockName = getBlockDisplayName(category);
            BlockAlertToast.showBlockFound(blockName, pos, state.getBlock());
        }

        // Send chat message for container blocks (chest, barrel, shulker)
        if (CONTAINER_CATEGORIES.contains(category) && client.player != null) {
            String blockName = getBlockDisplayName(category);
            client.player.sendMessage(
                Text.literal("[0ii] ").formatted(Formatting.LIGHT_PURPLE)
                    .append(Text.literal("Found ! ").formatted(Formatting.GREEN))
                    .append(Text.literal(blockName).formatted(Formatting.GOLD))
                    .append(Text.literal(", at pos ").formatted(Formatting.GRAY))
                    .append(Text.literal(pos.getX() + ", " + pos.getY() + ", " + pos.getZ())
                        .formatted(Formatting.YELLOW)),
                false
            );
        }

        // Proximity-based base detection: only trigger for container blocks
        if (CONTAINER_CATEGORIES.contains(category) && baseAlertCooldown <= 0) {
            checkBaseProximity(client, world, pos);
        }
    }

    /**
     * Use proximity-based detection: scan 10-block radius around the container
     * for house-related block categories.
     */
    private void checkBaseProximity(MinecraftClient client, ClientWorld world, BlockPos containerPos) {
        // Skip if already in a base exclusion zone
        if (alertTracker.isInBaseZone(containerPos)) return;

        BaseDetector.ProximityResult result = BaseDetector.checkProximity(world, containerPos);
        if (result != null) {
            // Found a base!
            alertTracker.addBaseZone(containerPos);
            baseAlertCooldown = BASE_ALERT_COOLDOWN_TICKS;

            // Show base toast
            BlockAlertToast.showBaseFound(containerPos);

            // Send Discord webhook
            OiiConfig config = OiiConfig.getInstance();
            if (config.discordEnabled) {
                String summary = result.buildSummary();
                String server = client.getCurrentServerEntry() != null
                    ? client.getCurrentServerEntry().address : "Singleplayer";
                DiscordWebhook.sendBaseAlert(containerPos, summary, server);
            }

            OiiClient.LOGGER.info("[0ii] Found base at {} — Categories: {}",
                containerPos, result.buildSummary());
        }
    }

    /**
     * Get display name for a block category.
     */
    private String getBlockDisplayName(String category) {
        return switch (category) {
            case "chest" -> "Chest";
            case "hopper" -> "Hopper";
            case "shulker_box" -> "Shulker Box";
            case "dispenser" -> "Dispenser";
            case "dropper" -> "Dropper";
            case "crafter" -> "Crafter";
            case "barrel" -> "Barrel";
            case "piston" -> "Piston";
            case "rail" -> "Rail";
            default -> "Unknown";
        };
    }

    /**
     * Get scan progress as a string for HUD display.
     */
    public String getScanProgress() {
        return totalChunksScanned + "/" + totalChunksInRange + " chunks";
    }

    /**
     * Get the alert tracker.
     */
    public AlertTracker getAlertTracker() {
        return alertTracker;
    }

    /**
     * Reset all scan data (called on disconnect or mode change).
     */
    public void reset() {
        scannedChunks.clear();
        alertTracker.clear();
        totalChunksScanned = 0;
        totalChunksInRange = 0;
        baseAlertCooldown = 0;
        toastCooldown = 0;
    }
}
