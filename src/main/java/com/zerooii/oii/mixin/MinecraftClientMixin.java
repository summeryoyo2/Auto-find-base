package com.zerooii.oii.mixin;

import com.zerooii.oii.action.AutoMiner;
import com.zerooii.oii.action.AutoMover;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Prevents the game from opening the pause menu when the window loses focus
 * while auto-mode is active. This is crucial because alt-tabbing normally
 * pauses the game, which would interrupt auto-walk/mine operations.
 */
@Mixin(MinecraftClient.class)
public class MinecraftClientMixin {

    /**
     * Intercept the window focus change event.
     * When auto-mode is enabled and the window loses focus, cancel the
     * default behavior (which would open the pause/game menu).
     */
    @Inject(method = "onWindowFocusChanged", at = @At("HEAD"), cancellable = true)
    private void oii_onFocusChange(boolean focused, CallbackInfo ci) {
        if (!focused && (AutoMover.isEnabled() || AutoMiner.isEnabled())) {
            // Cancel the focus change handler to prevent pause menu from opening.
            // The game will continue running as if the player is still focused.
            ci.cancel();
        }
    }
}
