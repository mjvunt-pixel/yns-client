package dev.yns.hud.mixin;

import dev.yns.hud.feature.More;
import net.minecraft.client.render.WorldRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(WorldRenderer.class)
public class WorldRendererMixin {
    private static final String DRAW = "Lnet/minecraft/client/render/WorldRenderer;drawBlockOutline(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumer;DDDLnet/minecraft/client/render/state/OutlineRenderState;IF)V";

    // ordinal 1 = the normal outline (ordinal 0 is the high-contrast backing line)
    @ModifyArg(method = "renderTargetBlockOutline", at = @At(value = "INVOKE", target = DRAW, ordinal = 1), index = 6)
    private int yns$outlineColor(int color) {
        var o = More.BlockOutline.INSTANCE;
        return o != null && o.on() ? o.color() : color;
    }

    @ModifyArg(method = "renderTargetBlockOutline", at = @At(value = "INVOKE", target = DRAW, ordinal = 1), index = 7)
    private float yns$outlineWidth(float width) {
        var o = More.BlockOutline.INSTANCE;
        return o != null && o.on() ? o.width(width) : width;
    }
}
