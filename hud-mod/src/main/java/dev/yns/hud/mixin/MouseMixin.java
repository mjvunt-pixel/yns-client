package dev.yns.hud.mixin;

import dev.yns.hud.CombatTracker;
import dev.yns.hud.CpsTracker;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.Mouse;
import net.minecraft.client.input.MouseInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mouse.class)
public class MouseMixin {
    @Inject(method = "onMouseScroll", at = @At("HEAD"), cancellable = true)
    private void yns$zoomScroll(long window, double h, double v, CallbackInfo ci) {
        var z = dev.yns.hud.feature.Zoom.INSTANCE;
        if (z != null && MinecraftClient.getInstance().currentScreen == null && z.scroll(v)) ci.cancel();
    }

    @Inject(method = "onMouseButton", at = @At("HEAD"))
    private void yns$onMouseButton(long window, MouseInput input, int action, CallbackInfo ci) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (action == 1 && mc.currentScreen == null) {
            CpsTracker.click(input.button());
            if (input.button() == 0) CombatTracker.onAttack(mc);
        }
    }
}
