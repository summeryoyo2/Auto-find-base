package com.zerooii.oii.mixin;

import net.minecraft.client.Keyboard;
import net.minecraft.client.input.KeyInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Mixin invoker to call Keyboard.onKey() directly.
 * This is the exact same method that GLFW calls when a real key is pressed.
 *
 * In 1.21.10, the signature changed to use KeyInput record:
 * onKey(long window, int action, KeyInput input)
 *
 * By invoking this directly, the input goes through the ENTIRE Minecraft
 * input processing pipeline — indistinguishable from real keyboard input.
 */
@Mixin(Keyboard.class)
public interface KeyboardInvoker {

    /**
     * Invoke the GLFW key callback directly.
     *
     * @param window  The GLFW window handle
     * @param action  GLFW_PRESS (1), GLFW_RELEASE (0), or GLFW_REPEAT (2)
     * @param input   KeyInput record containing key code, scancode, and modifiers
     */
    @Invoker("onKey")
    void invokeOnKey(long window, int action, KeyInput input);
}
