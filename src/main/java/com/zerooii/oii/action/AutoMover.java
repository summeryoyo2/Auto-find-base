package com.zerooii.oii.action;

import com.zerooii.oii.mixin.KeyboardInvoker;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.input.KeyInput;
import org.lwjgl.glfw.GLFW;

/**
 * Auto-walk module - simulates holding the W key via GLFW keyboard callback.
 *
 * Instead of directly setting KeyBinding state (which anti-cheat can detect),
 * this module invokes Keyboard.onKey() — the exact same method that GLFW calls
 * when a real key is pressed on the physical keyboard.
 *
 * The input flows through the ENTIRE Minecraft input pipeline:
 * GLFW callback → KeyInput → KeyBinding → Player movement → Server packets
 *
 * This is IDENTICAL to real keyboard input. Server-side anti-cheat cannot
 * distinguish this from a real W key press.
 */
public class AutoMover {

    private static boolean enabled = false;
    private static boolean isWalking = false;
    private static boolean paused = false;

    public static boolean isEnabled() {
        return enabled;
    }

    public static void setPaused(boolean value) {
        paused = value;
        if (paused) {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client != null) stop(client);
        }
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
     * Simulates holding W by invoking the GLFW keyboard callback.
     */
    public static void tick(MinecraftClient client) {
        if (!enabled || paused) return;
        if (client.player == null) return;

        // Don't walk if a screen is open (e.g., inventory, chat, pause menu)
        if (client.currentScreen != null) {
            isWalking = false;
            return;
        }

        // If we should be walking but the key isn't pressed
        // (e.g., after closing a screen, or first tick after enabling)
        if (!isWalking || !client.options.forwardKey.isPressed()) {
            pressForward(client);
            isWalking = true;
        }
    }

    /**
     * Simulate pressing W key through the GLFW keyboard callback.
     * Uses KeyInput record (1.21.10 API) for the input data.
     */
    private static void pressForward(MinecraftClient client) {
        long window = client.getWindow().getHandle();
        int scancode = GLFW.glfwGetKeyScancode(GLFW.GLFW_KEY_W);

        // Create KeyInput record with W key data
        KeyInput keyInput = new KeyInput(GLFW.GLFW_KEY_W, scancode, 0);

        // Invoke keyboard callback with PRESS action — identical to real W key press
        ((KeyboardInvoker) client.keyboard).invokeOnKey(
            window,
            GLFW.GLFW_PRESS, // Same as when OS reports key press
            keyInput
        );
    }

    /**
     * Simulate releasing W key through the GLFW keyboard callback.
     */
    private static void releaseForward(MinecraftClient client) {
        long window = client.getWindow().getHandle();
        int scancode = GLFW.glfwGetKeyScancode(GLFW.GLFW_KEY_W);

        // Create KeyInput record with W key data
        KeyInput keyInput = new KeyInput(GLFW.GLFW_KEY_W, scancode, 0);

        // Invoke keyboard callback with RELEASE action — identical to real key release
        ((KeyboardInvoker) client.keyboard).invokeOnKey(
            window,
            GLFW.GLFW_RELEASE,
            keyInput
        );
    }

    /**
     * Release the forward key when stopping auto-walk.
     */
    public static void stop(MinecraftClient client) {
        if (isWalking) {
            releaseForward(client);
            isWalking = false;
        }
    }
}
