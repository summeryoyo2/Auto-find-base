package com.zerooii.oii.mixin;

import net.minecraft.client.Mouse;
import net.minecraft.client.input.MouseInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Mixin invoker to call Mouse.onMouseButton() directly.
 * This is the exact same method that GLFW calls when a real mouse button is clicked.
 *
 * In 1.21.10, the signature changed to use MouseInput record:
 * onMouseButton(long window, MouseInput input, int action)
 *
 * By invoking this directly, the input goes through the ENTIRE Minecraft
 * mouse input processing pipeline — indistinguishable from real mouse clicks.
 */
@Mixin(Mouse.class)
public interface MouseInvoker {

    /**
     * Invoke the GLFW mouse button callback directly.
     *
     * @param window  The GLFW window handle
     * @param input   MouseInput record containing button and modifiers
     * @param action  GLFW_PRESS (1) or GLFW_RELEASE (0)
     */
    @Invoker("onMouseButton")
    void invokeOnMouseButton(long window, MouseInput input, int action);
}
