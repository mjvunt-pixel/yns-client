package dev.yns.hud.mixin;

import dev.yns.hud.HudManager;
import net.minecraft.client.Keyboard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Keyboard.class)
public class KeyboardMixin {
    @Inject(method = "onKey", at = @At("HEAD"))
    private void yns$onKey(long window, int key, int scancode, int action, int modifiers, CallbackInfo ci) {
        HudManager.onKey(key, action);
    }
}
