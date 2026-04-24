package com.zerooii.oii.action;

import com.zerooii.oii.mixin.MouseInvoker;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.input.MouseInput;
import net.minecraft.util.hit.HitResult;
import org.lwjgl.glfw.GLFW;

/**
 * Auto-mine module - simulates holding left mouse button via GLFW mouse callback.
 *
 * Mines whatever the crosshair is pointing at. Does NOT manipulate
 * player rotation — fully anti-cheat safe.
 *
 * The input flows through the ENTIRE Minecraft input pipeline:
 * GLFW callback → MouseInput → KeyBinding → Attack/Mine → Server packets
 */
public class AutoMiner {

    private static boolean enabled = false;
    private static boolean isMining = false;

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
     * Simulates holding left click by invoking the GLFW mouse button callback.
     */
    public static void tick(MinecraftClient client) {
        if (!enabled) return;
        if (client.player == null) return;

        // Don't mine if a screen is open
        if (client.currentScreen != null) {
            isMining = false;
            return;
        }

        // Only mine when crosshair is pointing at a block (not air or entity)
        if (client.crosshairTarget != null &&
            client.crosshairTarget.getType() == HitResult.Type.BLOCK) {

            // If we're not already mining, start (press left click)
            if (!isMining || !client.options.attackKey.isPressed()) {
                pressAttack(client);
                isMining = true;
            }
        } else {
            // Crosshair not on a block — release if we were mining
            if (isMining) {
                releaseAttack(client);
                isMining = false;
            }
        }
    }

    /**
     * Simulate pressing left mouse button through the GLFW mouse callback.
     * Uses MouseInput record (1.21.10 API) for the input data.
     */
    private static void pressAttack(MinecraftClient client) {
        long window = client.getWindow().getHandle();

        // Create MouseInput record with left button data
        MouseInput mouseInput = new MouseInput(GLFW.GLFW_MOUSE_BUTTON_1, 0);

        // Invoke mouse callback with PRESS action — identical to real left click
        ((MouseInvoker) client.mouse).invokeOnMouseButton(
            window,
            mouseInput,
            GLFW.GLFW_PRESS
        );
    }

    /**
     * Simulate releasing left mouse button through the GLFW mouse callback.
     */
    private static void releaseAttack(MinecraftClient client) {
        long window = client.getWindow().getHandle();

        // Create MouseInput record with left button data
        MouseInput mouseInput = new MouseInput(GLFW.GLFW_MOUSE_BUTTON_1, 0);

        // Invoke mouse callback with RELEASE action — identical to real button release
        ((MouseInvoker) client.mouse).invokeOnMouseButton(
            window,
            mouseInput,
            GLFW.GLFW_RELEASE
        );
    }

    /**
     * Release the attack key when stopping auto-mine.
     */
    public static void stop(MinecraftClient client) {
        if (isMining) {
            releaseAttack(client);
            isMining = false;
        }
    }
}
