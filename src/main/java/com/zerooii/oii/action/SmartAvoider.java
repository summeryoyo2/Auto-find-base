package com.zerooii.oii.action;

import com.zerooii.oii.mixin.KeyboardInvoker;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.input.KeyInput;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import org.lwjgl.glfw.GLFW;

/**
 * Smart Avoidance module for Find Base v2.
 *
 * Detects lava and holes ahead of the player using a 10-block lookahead scan.
 * When danger is found, it evaluates both left and right sides for safety
 * (lava density + walkability + wall check) and strafes toward the better side.
 *
 * State machine:
 *   CLEAR    — No danger detected, walk normally.
 *   SCANNING — Danger detected 5-10 blocks ahead. Pre-calculate best direction
 *              but keep walking forward (early warning).
 *   AVOIDING — Danger is close (< 3 blocks). Pause AutoMover and strafe.
 *
 * Uses GLFW keyboard callback (KeyboardInvoker mixin) for A/D strafe keys
 * so the input is indistinguishable from real keyboard presses.
 */
public class SmartAvoider {

    // ── State machine ──────────────────────────────────────────────────
    private enum State { CLEAR, SCANNING, AVOIDING }

    private static boolean enabled = false;
    private static State state = State.CLEAR;
    private static int currentStrafe = 0; // -1 = A (left), 1 = D (right), 0 = none
    private static int plannedDirection = 0; // Pre-calculated strafe direction during SCANNING

    // ── Tuning constants ───────────────────────────────────────────────
    /** Maximum distance to scan ahead for danger (blocks). */
    private static final int LOOKAHEAD_DISTANCE = 10;
    /** Distance at which we transition from SCANNING to AVOIDING. */
    private static final int CLOSE_DANGER_THRESHOLD = 3;
    /** Width of the perpendicular lava scan on each side. */
    private static final int PERPENDICULAR_SCAN_WIDTH = 5;
    /** How far out to check for walkability when the immediate side is blocked. */
    private static final int EXTENDED_WALKABILITY_SCAN = 3;

    // ── Public API ─────────────────────────────────────────────────────

    public static boolean isEnabled() {
        return enabled;
    }

    public static void setEnabled(boolean value) {
        if (enabled && !value) {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client != null) stop(client);
        }
        enabled = value;
    }

    /**
     * Called every client tick while the mod is active.
     * Runs the full lookahead scan and state machine transitions.
     */
    public static void tick(MinecraftClient client) {
        if (!enabled || client.player == null || client.world == null) return;

        // Don't interfere while a screen is open
        if (client.currentScreen != null) {
            if (currentStrafe != 0) releaseStrafe(client);
            return;
        }

        Direction facing = client.player.getHorizontalFacing();
        BlockPos playerPos = client.player.getBlockPos();

        // ── 1. Lookahead scan: find the nearest danger distance ────────
        int nearestDanger = scanAhead(client, playerPos, facing);

        // ── 2. State transitions ───────────────────────────────────────
        if (nearestDanger < 0) {
            // No danger at all within LOOKAHEAD_DISTANCE
            if (state != State.CLEAR) {
                transitionToClear(client);
            }
        } else if (nearestDanger <= CLOSE_DANGER_THRESHOLD) {
            // Danger is close — must actively avoid NOW
            if (state != State.AVOIDING) {
                enterAvoiding(client, playerPos, facing);
            } else {
                // Already avoiding. Keep strafe held, but verify direction is still good
                applyStrafe(client, currentStrafe);
            }
        } else {
            // Danger is 4-10 blocks ahead — start scanning / pre-calculating
            if (state == State.CLEAR) {
                enterScanning(client, playerPos, facing);
            }
            // In SCANNING state we keep walking forward; direction already planned
        }
    }

    public static void stop(MinecraftClient client) {
        releaseStrafe(client);
        state = State.CLEAR;
        plannedDirection = 0;
        AutoMover.setPaused(false);
    }

    // ── State transitions ──────────────────────────────────────────────

    private static void transitionToClear(MinecraftClient client) {
        releaseStrafe(client);
        AutoMover.setPaused(false);
        state = State.CLEAR;
        plannedDirection = 0;
    }

    private static void enterScanning(MinecraftClient client, BlockPos playerPos, Direction facing) {
        // Pre-calculate the best direction to strafe if danger gets closer
        plannedDirection = evaluateBestDirection(client, playerPos, facing);
        state = State.SCANNING;
        // Keep walking — don't pause AutoMover yet
    }

    private static void enterAvoiding(MinecraftClient client, BlockPos playerPos, Direction facing) {
        // Pause forward walking so we don't walk into the danger
        AutoMover.setPaused(true);

        // Use planned direction from SCANNING if available, otherwise calculate now
        int dir = (plannedDirection != 0)
                ? plannedDirection
                : evaluateBestDirection(client, playerPos, facing);

        applyStrafe(client, dir);
        state = State.AVOIDING;
    }

    // ── Lookahead scan ─────────────────────────────────────────────────

    /**
     * Scans up to LOOKAHEAD_DISTANCE blocks ahead in the facing direction.
     * @return distance (1-based) to the nearest danger, or -1 if all clear.
     */
    private static int scanAhead(MinecraftClient client, BlockPos playerPos, Direction facing) {
        BlockPos cursor = playerPos;
        for (int dist = 1; dist <= LOOKAHEAD_DISTANCE; dist++) {
            cursor = cursor.offset(facing);
            if (isDanger(client, cursor)) {
                return dist;
            }
        }
        return -1; // No danger found
    }

    // ── Direction evaluation ───────────────────────────────────────────

    /**
     * Evaluates both left and right sides and returns the best strafe direction.
     *
     * Criteria (in priority order):
     *   1. Wall check — disqualify a side if there's a wall at feet/head level.
     *   2. Lava density — perpendicular scan: prefer the side with less lava.
     *   3. Walkability — the side must have solid ground and no wall.
     *   4. Extended scan — if the immediate side is blocked, try 2-3 blocks out.
     *
     * @return -1 for left (A), 1 for right (D).
     */
    private static int evaluateBestDirection(MinecraftClient client, BlockPos playerPos, Direction facing) {
        Direction leftDir = facing.rotateYCounterclockwise();
        Direction rightDir = facing.rotateYClockwise();

        // ── Wall check (immediate neighbor) ────────────────────────────
        boolean leftWall = isWall(client, playerPos.offset(leftDir));
        boolean rightWall = isWall(client, playerPos.offset(rightDir));

        // If one side is walled off, pick the other
        if (leftWall && !rightWall) return 1;   // right
        if (rightWall && !leftWall) return -1;  // left

        // ── Lava density on each side (perpendicular to facing) ────────
        int leftLava = countPerpendicularLava(client, playerPos, facing, leftDir);
        int rightLava = countPerpendicularLava(client, playerPos, facing, rightDir);

        if (leftLava < rightLava) return -1;  // Less lava on left
        if (rightLava < leftLava) return 1;   // Less lava on right

        // ── Walkability (immediate + extended) ─────────────────────────
        boolean leftWalkable = isWalkable(client, playerPos, leftDir);
        boolean rightWalkable = isWalkable(client, playerPos, rightDir);

        if (leftWalkable && !rightWalkable) return -1;
        if (rightWalkable && !leftWalkable) return 1;

        // Both sides equal — try extended scan (2-3 blocks out)
        boolean leftExtended = isWalkableExtended(client, playerPos, leftDir);
        boolean rightExtended = isWalkableExtended(client, playerPos, rightDir);

        if (leftExtended && !rightExtended) return -1;
        if (rightExtended && !leftExtended) return 1;

        // Absolute tie — default to right (arbitrary but consistent)
        return 1;
    }

    // ── Lava scanning ──────────────────────────────────────────────────

    /**
     * Scans a perpendicular stripe for lava. For each of the LOOKAHEAD_DISTANCE blocks
     * ahead, we check PERPENDICULAR_SCAN_WIDTH blocks in the given side direction.
     * Returns the total number of lava-containing positions found.
     */
    private static int countPerpendicularLava(MinecraftClient client, BlockPos playerPos,
                                               Direction facing, Direction sideDir) {
        int count = 0;
        BlockPos cursor = playerPos;
        for (int ahead = 1; ahead <= LOOKAHEAD_DISTANCE; ahead++) {
            cursor = cursor.offset(facing);
            BlockPos sideCursor = cursor;
            for (int side = 1; side <= PERPENDICULAR_SCAN_WIDTH; side++) {
                sideCursor = sideCursor.offset(sideDir);
                BlockState feet = client.world.getBlockState(sideCursor);
                BlockState head = client.world.getBlockState(sideCursor.up());
                if (isLava(feet) || isLava(head)) {
                    count++;
                }
            }
        }
        return count;
    }

    // ── Danger detection ───────────────────────────────────────────────

    /**
     * Checks if a position is dangerous to walk into.
     * Dangerous = lava at feet/head level OR no solid ground below (hole).
     */
    private static boolean isDanger(MinecraftClient client, BlockPos targetPos) {
        BlockState feet = client.world.getBlockState(targetPos);
        BlockState head = client.world.getBlockState(targetPos.up());
        BlockState below = client.world.getBlockState(targetPos.down());

        // Lava at feet or head level
        if (isLava(feet) || isLava(head)) {
            return true;
        }

        // Hole / drop — no solid ground to stand on
        if (!below.isSolidBlock(client.world, targetPos.down())) {
            return true;
        }

        return false;
    }

    private static boolean isLava(BlockState state) {
        return state.getFluidState().isOf(net.minecraft.fluid.Fluids.LAVA)
                || state.getBlock() == Blocks.LAVA;
    }

    // ── Wall detection ─────────────────────────────────────────────────

    /**
     * Checks if there is a solid wall at feet or head level in the given position.
     * A wall blocks the player from walking in that direction.
     */
    private static boolean isWall(MinecraftClient client, BlockPos pos) {
        BlockState feet = client.world.getBlockState(pos);
        BlockState head = client.world.getBlockState(pos.up());
        return feet.isSolidBlock(client.world, pos)
                || head.isSolidBlock(client.world, pos.up());
    }

    // ── Walkability checks ─────────────────────────────────────────────

    /**
     * A side is walkable if:
     *  - It has solid ground below (not a hole)
     *  - There is no wall blocking at feet/head level
     */
    private static boolean isWalkable(MinecraftClient client, BlockPos playerPos, Direction sideDir) {
        BlockPos sidePos = playerPos.offset(sideDir);

        // Must not be a wall
        if (isWall(client, sidePos)) return false;

        // Must have solid ground
        BlockState below = client.world.getBlockState(sidePos.down());
        if (!below.isSolidBlock(client.world, sidePos.down())) return false;

        // Must not be lava
        BlockState feet = client.world.getBlockState(sidePos);
        BlockState head = client.world.getBlockState(sidePos.up());
        if (isLava(feet) || isLava(head)) return false;

        return true;
    }

    /**
     * Extended walkability scan: checks 2 to EXTENDED_WALKABILITY_SCAN blocks out
     * in the side direction. Returns true if ANY of those positions are walkable.
     * Used as a fallback when the immediate side is blocked.
     */
    private static boolean isWalkableExtended(MinecraftClient client, BlockPos playerPos, Direction sideDir) {
        BlockPos cursor = playerPos;
        for (int i = 1; i <= EXTENDED_WALKABILITY_SCAN; i++) {
            cursor = cursor.offset(sideDir);
            // Check if this position itself is walkable (not a wall, has ground, no lava)
            if (!isWall(client, cursor)) {
                BlockState below = client.world.getBlockState(cursor.down());
                BlockState feet = client.world.getBlockState(cursor);
                BlockState head = client.world.getBlockState(cursor.up());
                if (below.isSolidBlock(client.world, cursor.down())
                        && !isLava(feet) && !isLava(head)) {
                    return true;
                }
            }
        }
        return false;
    }

    // ── GLFW keyboard strafing (A/D) ───────────────────────────────────

    /**
     * Press a strafe key via GLFW keyboard callback.
     * Direction: -1 = A (left), 1 = D (right).
     */
    private static void applyStrafe(MinecraftClient client, int direction) {
        if (currentStrafe == direction) return; // Already holding this key
        if (currentStrafe != 0) releaseStrafe(client); // Release opposite key first

        long window = client.getWindow().getHandle();
        int key = (direction == -1) ? GLFW.GLFW_KEY_A : GLFW.GLFW_KEY_D;
        int scancode = GLFW.glfwGetKeyScancode(key);

        KeyInput keyInput = new KeyInput(key, scancode, 0);
        ((KeyboardInvoker) client.keyboard).invokeOnKey(window, GLFW.GLFW_PRESS, keyInput);
        currentStrafe = direction;
    }

    /**
     * Release any currently held strafe key via GLFW keyboard callback.
     */
    private static void releaseStrafe(MinecraftClient client) {
        if (currentStrafe == 0) return;

        long window = client.getWindow().getHandle();
        int key = (currentStrafe == -1) ? GLFW.GLFW_KEY_A : GLFW.GLFW_KEY_D;
        int scancode = GLFW.glfwGetKeyScancode(key);

        KeyInput keyInput = new KeyInput(key, scancode, 0);
        ((KeyboardInvoker) client.keyboard).invokeOnKey(window, GLFW.GLFW_RELEASE, keyInput);
        currentStrafe = 0;
    }
}
