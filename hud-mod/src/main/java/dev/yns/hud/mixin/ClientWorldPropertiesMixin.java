package dev.yns.hud.mixin;

import dev.yns.hud.feature.More;
import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientWorld.Properties.class)
public class ClientWorldPropertiesMixin {
    @Inject(method = "getTimeOfDay", at = @At("HEAD"), cancellable = true)
    private void yns$time(CallbackInfoReturnable<Long> cir) {
        var t = More.TimeChanger.INSTANCE;
        if (t != null && t.on()) cir.setReturnValue(t.time());
    }
}
