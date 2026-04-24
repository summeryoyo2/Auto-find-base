package com.zerooii.oii.action;

import com.zerooii.oii.mixin.KeyboardInvoker;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.input.KeyInput;
import net.minecraft.util.math.Direction;
import org.lwjgl.glfw.GLFW;

/**
 * Auto-correction module for Builder v2 — keeps the player centered
 * while walking by pressing A/D strafe keys via GLFW keyboard callback.
 *
 * Logic:
 * 1. Determine the player's walking direction (cardinal: N/S/E/W)
 * 2. Calculate the perpendicular axis (X for N/S, Z for E/W)
 * 3. Find the target center position (center of current block column)
 * 4. If player drifts too far from center → press A or D to correct
 * 5. When close enough → release A/D
 *
 * Uses GLFW keyboard callback for anti-cheat safety — identical to real input.
 */
public class AutoCorrector {

    private static boolean enabled = false;

    // Current strafe state: 0=none, -1=strafing left (A), 1=strafing right (D)
    private static int currentStrafe = 0;

    // Drift threshold — start correcting when off by this much
    private static final double DRIFT_THRESHOLD = 0.15;

    public static boolean isEnabled() {
        return enabled;
    }

    public static void setEnabled(boolean value) {
        if (enabled && !value) {
            // Stopping — release any strafe key
            MinecraftClient client = MinecraftClient.getInstance();
            if (client != null) {
                stop(client);
            }
        }
        enabled = value;
    }

    /**
     * Called every client tick when Builder v2 is active.
     * Checks perpendicular drift and presses A/D to correct.
     */
    public static void tick(MinecraftClient client) {
        if (!enabled) return;
        if (client.player == null || client.world == null) return;

        // Don't correct if a screen is open
        if (client.currentScreen != null) {
            if (currentStrafe != 0) {
                releaseStrafe(client);
            }
            return;
        }

        Direction facing = client.player.getHorizontalFacing();
        double playerPos;
        double targetCenter;

        // Determine perpendicular axis based on facing direction
        switch (facing) {
            case NORTH, SOUTH -> {
                // Walking along Z axis, perpendicular is X
                playerPos = client.player.getX();
                targetCenter = Math.floor(playerPos) + 0.5;
            }
            case EAST, WEST -> {
                // Walking along X axis, perpendicular is Z
                playerPos = client.player.getZ();
                targetCenter = Math.floor(playerPos) + 0.5;
            }
            default -> {
                return; // UP/DOWN — shouldn't happen
            }
        }

        double delta = playerPos - targetCenter;

        // Determine which strafe direction corrects the drift
        // A = strafe left, D = strafe right
        // "Left" direction depends on facing:
        //   North: left = -X    South: left = +X
        //   East:  left = -Z    West:  left = +Z
        boolean invertCorrection = (facing == Direction.SOUTH || facing == Direction.WEST);

        if (delta > DRIFT_THRESHOLD) {
            // Player drifted in positive direction → need to go negative
            int needed = invertCorrection ? 1 : -1; // 1=D, -1=A
            applyStrafe(client, needed);
        } else if (delta < -DRIFT_THRESHOLD) {
            // Player drifted in negative direction → need to go positive
            int needed = invertCorrection ? -1 : 1;
            applyStrafe(client, needed);
        } else {
            // Close enough to center — stop strafing
            if (currentStrafe != 0) {
                releaseStrafe(client);
            }
        }
    }

    /**
     * Apply strafe in the given direction. -1=A (left), 1=D (right).
     */
    private static void applyStrafe(MinecraftClient client, int direction) {
        if (currentStrafe == direction) return; // Already strafing this way

        // Release previous strafe if any
        if (currentStrafe != 0) {
            releaseStrafe(client);
        }

        // Press the new strafe key
        long window = client.getWindow().getHandle();
        int key = (direction == -1) ? GLFW.GLFW_KEY_A : GLFW.GLFW_KEY_D;
        int scancode = GLFW.glfwGetKeyScancode(key);

        KeyInput keyInput = new KeyInput(key, scancode, 0);
        ((KeyboardInvoker) client.keyboard).invokeOnKey(
            window, GLFW.GLFW_PRESS, keyInput
        );

        currentStrafe = direction;
    }

    /**
     * Release any currently held strafe key.
     */
    private static void releaseStrafe(MinecraftClient client) {
        if (currentStrafe == 0) return;

        long window = client.getWindow().getHandle();
        int key = (currentStrafe == -1) ? GLFW.GLFW_KEY_A : GLFW.GLFW_KEY_D;
        int scancode = GLFW.glfwGetKeyScancode(key);

        KeyInput keyInput = new KeyInput(key, scancode, 0);
        ((KeyboardInvoker) client.keyboard).invokeOnKey(
            window, GLFW.GLFW_RELEASE, keyInput
        );

        currentStrafe = 0;
    }

    /**
     * Stop all strafe correction.
     */
    public static void stop(MinecraftClient client) {
        releaseStrafe(client);
    }
}
