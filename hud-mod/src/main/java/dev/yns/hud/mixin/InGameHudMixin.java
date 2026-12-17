package dev.yns.hud.mixin;

import dev.yns.hud.HudManager;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameHud.class)
public class InGameHudMixin {
    @Inject(method = "render", at = @At("TAIL"))
    private void yns$renderHud(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        HudManager.renderInGame(context);
    }

    @Inject(method = "renderScoreboardSidebar(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/scoreboard/ScoreboardObjective;)V", at = @At("HEAD"), cancellable = true)
    private void yns$scoreHead(DrawContext ctx, net.minecraft.scoreboard.ScoreboardObjective obj, CallbackInfo ci) {
        var b = dev.yns.hud.feature.More.Scoreboard.INSTANCE;
        if (b == null || !b.on()) return;
        if (b.hidden()) { ci.cancel(); return; }
        float s = b.scale();
        float rx = ctx.getScaledWindowWidth(), cy = ctx.getScaledWindowHeight() / 2f;
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(rx, cy);
        ctx.getMatrices().scale(s, s);
        ctx.getMatrices().translate(-rx, -cy);
    }

    @Inject(method = "renderScoreboardSidebar(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/scoreboard/ScoreboardObjective;)V", at = @At("TAIL"))
    private void yns$scoreTail(DrawContext ctx, net.minecraft.scoreboard.ScoreboardObjective obj, CallbackInfo ci) {
        var b = dev.yns.hud.feature.More.Scoreboard.INSTANCE;
        if (b != null && b.on() && !b.hidden()) ctx.getMatrices().popMatrix();
    }

    @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
    private void yns$crosshair(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        var mc = net.minecraft.client.MinecraftClient.getInstance();
        var c = dev.yns.hud.feature.Crosshair.INSTANCE;
        if (c != null && c.on() && mc.options.getPerspective().isFirstPerson() && !mc.getDebugHud().shouldShowDebugHud()) {
            c.draw(context);
            ci.cancel();
        }
    }
}
