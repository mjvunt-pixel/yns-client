package dev.yns.hud.mixin;

import dev.yns.hud.feature.More;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemRenderer.class)
public class HeldItemRendererMixin {
    @Inject(method = "renderFirstPersonItem", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/render/item/HeldItemRenderer;applyEquipOffset(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/util/Arm;F)V",
        shift = At.Shift.AFTER))
    private void yns$smaller(AbstractClientPlayerEntity player, float tickProgress, float pitch, Hand hand, float swing,
                             ItemStack item, float equip, MatrixStack matrices, OrderedRenderCommandQueue queue, int light, CallbackInfo ci) {
        var h = More.HeldItem.INSTANCE;
        if (h == null || !h.on()) return;
        float s = h.scale();
        matrices.scale(s, s, s);
    }
}
