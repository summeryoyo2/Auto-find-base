package com.zerooii.oii.scanner;

import net.minecraft.block.*;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;

import java.util.*;

/**
 * Proximity-based base detector (v1.6.3).
 *
 * Logic: When a container block (chest, barrel, shulker box) is found,
 * scan a 10-block radius around it for house-related block categories.
 * If >= REQUIRED_CATEGORIES different categories are present, declare "Found base!!!"
 *
 * House-related categories (7 total):
 * 1. Crafting   — Crafting Table
 * 2. Smelting   — Furnace, Blast Furnace, Smoker
 * 3. Enchanting — Enchanting Table, Anvil (all damage states)
 * 4. Brewing    — Brewing Stand
 * 5. Sleeping   — Bed (all colors)
 * 6. Storage    — Chest, Trapped Chest, Barrel, Shulker Box
 * 7. Lighting   — Torch, Lantern, Soul Torch, Soul Lantern, Campfire, Soul Campfire
 */
public class BaseDetector {

    // How many different categories must be present to count as a base
    private static final int REQUIRED_CATEGORIES = 5;

    // Scan radius around the container block
    private static final int SCAN_RADIUS = 10;

    // Category names for display
    private static final List<String> CATEGORY_NAMES = List.of(
        "Crafting", "Smelting", "Enchanting", "Brewing", "Sleeping", "Storage", "Lighting"
    );

    /**
     * Check if the area around a container block looks like a player base.
     *
     * @param world    The client world
     * @param centerPos The position of the container block that triggered the check
     * @return null if not a base, or a ProximityResult with details if it is
     */
    public static ProximityResult checkProximity(ClientWorld world, BlockPos centerPos) {
        if (world == null) return null;

        Set<String> foundCategories = new HashSet<>();
        BlockPos.Mutable mutablePos = new BlockPos.Mutable();

        int minX = centerPos.getX() - SCAN_RADIUS;
        int maxX = centerPos.getX() + SCAN_RADIUS;
        int minY = centerPos.getY() - SCAN_RADIUS;
        int maxY = centerPos.getY() + SCAN_RADIUS;
        int minZ = centerPos.getZ() - SCAN_RADIUS;
        int maxZ = centerPos.getZ() + SCAN_RADIUS;

        // Clamp Y to world bounds
        int bottomY = world.getBottomY();
        int topY = world.getBottomY() + world.getHeight();
        minY = Math.max(minY, bottomY);
        maxY = Math.min(maxY, topY - 1);

        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                for (int y = minY; y <= maxY; y++) {
                    mutablePos.set(x, y, z);
                    BlockState state = world.getBlockState(mutablePos);
                    if (state.isAir()) continue;

                    String category = categorizeHouseBlock(state);
                    if (category != null) {
                        foundCategories.add(category);
                    }

                    // Early exit if we already found enough
                    if (foundCategories.size() >= REQUIRED_CATEGORIES) {
                        return new ProximityResult(foundCategories);
                    }
                }
            }
        }

        if (foundCategories.size() >= REQUIRED_CATEGORIES) {
            return new ProximityResult(foundCategories);
        }

        return null; // Not enough categories — not a base
    }

    /**
     * Categorize a block into one of the 7 house-related categories.
     *
     * @return category name, or null if not a house block
     */
    private static String categorizeHouseBlock(BlockState state) {
        Block block = state.getBlock();

        // 1. Crafting
        if (block == Blocks.CRAFTING_TABLE) return "Crafting";

        // 2. Smelting
        if (block == Blocks.FURNACE || block == Blocks.BLAST_FURNACE || block == Blocks.SMOKER) return "Smelting";

        // 3. Enchanting
        if (block == Blocks.ENCHANTING_TABLE) return "Enchanting";
        if (block instanceof AnvilBlock) return "Enchanting"; // All anvil damage states

        // 4. Brewing
        if (block == Blocks.BREWING_STAND) return "Brewing";

        // 5. Sleeping
        if (block instanceof BedBlock) return "Sleeping";

        // 6. Storage
        if (block == Blocks.CHEST || block == Blocks.TRAPPED_CHEST) return "Storage";
        if (block == Blocks.BARREL) return "Storage";
        if (block instanceof ShulkerBoxBlock) return "Storage";

        // 7. Lighting
        if (block == Blocks.TORCH || block == Blocks.WALL_TORCH) return "Lighting";
        if (block == Blocks.SOUL_TORCH || block == Blocks.SOUL_WALL_TORCH) return "Lighting";
        if (block == Blocks.LANTERN || block == Blocks.SOUL_LANTERN) return "Lighting";
        if (block == Blocks.CAMPFIRE || block == Blocks.SOUL_CAMPFIRE) return "Lighting";

        return null;
    }

    /**
     * Result of a proximity check — holds the set of found categories.
     */
    public static class ProximityResult {
        private final Set<String> foundCategories;

        public ProximityResult(Set<String> foundCategories) {
            this.foundCategories = Collections.unmodifiableSet(new LinkedHashSet<>(foundCategories));
        }

        public Set<String> getFoundCategories() {
            return foundCategories;
        }

        public int getCategoryCount() {
            return foundCategories.size();
        }

        /**
         * Build a summary string for Discord webhook / logging.
         * e.g. "Crafting, Smelting, Storage, Sleeping, Lighting (5/7)"
         */
        public String buildSummary() {
            StringBuilder sb = new StringBuilder();
            for (String cat : CATEGORY_NAMES) {
                if (foundCategories.contains(cat)) {
                    if (sb.length() > 0) sb.append(", ");
                    sb.append(cat);
                }
            }
            sb.append(" (").append(foundCategories.size()).append("/").append(CATEGORY_NAMES.size()).append(")");
            return sb.toString();
        }
    }
}
