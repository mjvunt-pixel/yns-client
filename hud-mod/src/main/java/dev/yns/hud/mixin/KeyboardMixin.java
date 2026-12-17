package dev.yns.hud.mixin;

import dev.yns.hud.HudManager;
import net.minecraft.client.Keyboard;
import net.minecraft.client.input.KeyInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Keyboard.class)
public class KeyboardMixin {
    @Inject(method = "onKey", at = @At("HEAD"), cancellable = true)
    private void yns$onKey(long window, int action, KeyInput input, CallbackInfo ci) {
        // If this press opened the YNS menu, stop it here so the same press
        // doesn't also reach the new menu (which would close it instantly).
        if (HudManager.onKey(input.key(), action)) ci.cancel();
    }
}
