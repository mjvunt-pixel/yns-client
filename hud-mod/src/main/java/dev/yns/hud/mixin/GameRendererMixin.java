package dev.yns.hud.mixin;

import dev.yns.hud.feature.Simple;
import dev.yns.hud.feature.Zoom;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void yns$zoom(Camera camera, float tickProgress, boolean changingFov, CallbackInfoReturnable<Float> cir) {
        if (Zoom.INSTANCE != null) cir.setReturnValue(Zoom.INSTANCE.apply(cir.getReturnValueF()));
    }

    @Inject(method = "tiltViewWhenHurt", at = @At("HEAD"), cancellable = true)
    private void yns$noHurtCam(MatrixStack matrices, float tickProgress, CallbackInfo ci) {
        if (Simple.NoHurtCam.INSTANCE != null && Simple.NoHurtCam.INSTANCE.on()) ci.cancel();
    }
}
