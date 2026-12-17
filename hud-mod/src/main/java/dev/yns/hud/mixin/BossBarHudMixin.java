package dev.yns.hud.mixin;

import dev.yns.hud.feature.More;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.BossBarHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BossBarHud.class)
public class BossBarHudMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void yns$head(DrawContext ctx, CallbackInfo ci) {
        var b = More.BossBar.INSTANCE;
        if (b == null || !b.on()) return;
        if (b.hidden()) { ci.cancel(); return; }
        float s = b.scale();
        ctx.getMatrices().pushMatrix();
        float cx = ctx.getScaledWindowWidth() / 2f;
        ctx.getMatrices().translate(cx, 0);
        ctx.getMatrices().scale(s, s);
        ctx.getMatrices().translate(-cx, 0);
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void yns$tail(DrawContext ctx, CallbackInfo ci) {
        var b = More.BossBar.INSTANCE;
        if (b != null && b.on() && !b.hidden()) ctx.getMatrices().popMatrix();
    }
}
