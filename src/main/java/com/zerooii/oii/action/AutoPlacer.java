package com.zerooii.oii.action;

import com.zerooii.oii.mixin.MouseInvoker;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.input.MouseInput;
import net.minecraft.util.hit.HitResult;
import org.lwjgl.glfw.GLFW;

/**
 * Auto-place module - simulates holding right mouse button via GLFW mouse callback.
 *
 * Places blocks when the crosshair is pointing at a valid surface.
 * Uses the same GLFW callback approach as AutoMiner for anti-cheat safety.
 *
 * The input flows through the ENTIRE Minecraft input pipeline:
 * GLFW callback → MouseInput → KeyBinding → UseItem/Place → Server packets
 */
public class AutoPlacer {

    private static boolean enabled = false;
    private static boolean isPlacing = false;

    // Cooldown between each right-click (1 tick = spam clicking ~20x/sec)
    private static int placeCooldown = 0;
    private static final int PLACE_COOLDOWN_TICKS = 1; // spam click every tick

    public static boolean isEnabled() {
        return enabled;
    }

    public static void toggle() {
        enabled = !enabled;
        if (!enabled) {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client != null) {
                stop(client);
            }
        }
    }

    public static void setEnabled(boolean value) {
        if (enabled != value) {
            toggle();
        }
    }

    /**
     * Called every client tick.
     * Simulates right click to place blocks via GLFW mouse callback.
     */
    public static void tick(MinecraftClient client) {
        if (!enabled) return;
        if (client.player == null) return;

        // Don't place if a screen is open
        if (client.currentScreen != null) {
            isPlacing = false;
            return;
        }

        // Decrease cooldown
        if (placeCooldown > 0) {
            placeCooldown--;
            return;
        }

        // Only place when crosshair is pointing at a block surface
        if (client.crosshairTarget != null &&
            client.crosshairTarget.getType() == HitResult.Type.BLOCK) {

            // Press right click → place block
            pressUse(client);
            // Release immediately (tap, not hold) to avoid opening containers
            releaseUse(client);
            isPlacing = true;
            placeCooldown = PLACE_COOLDOWN_TICKS;
        } else {
            isPlacing = false;
        }
    }

    /**
     * Simulate pressing right mouse button through the GLFW mouse callback.
     */
    private static void pressUse(MinecraftClient client) {
        long window = client.getWindow().getHandle();
        MouseInput mouseInput = new MouseInput(GLFW.GLFW_MOUSE_BUTTON_2, 0);
        ((MouseInvoker) client.mouse).invokeOnMouseButton(
            window, mouseInput, GLFW.GLFW_PRESS
        );
    }

    /**
     * Simulate releasing right mouse button through the GLFW mouse callback.
     */
    private static void releaseUse(MinecraftClient client) {
        long window = client.getWindow().getHandle();
        MouseInput mouseInput = new MouseInput(GLFW.GLFW_MOUSE_BUTTON_2, 0);
        ((MouseInvoker) client.mouse).invokeOnMouseButton(
            window, mouseInput, GLFW.GLFW_RELEASE
        );
    }

    /**
     * Release the use key when stopping auto-place.
     */
    public static void stop(MinecraftClient client) {
        if (isPlacing) {
            releaseUse(client);
            isPlacing = false;
        }
        placeCooldown = 0;
    }
}
