package dev.yns.hud.mixin;

import dev.yns.hud.feature.More;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(World.class)
public class WorldTweaksMixin {
    @Inject(method = {"getRainGradient", "getThunderGradient"}, at = @At("HEAD"), cancellable = true)
    private void yns$clearWeather(float delta, CallbackInfoReturnable<Float> cir) {
        var w = More.WeatherChanger.INSTANCE;
        if (w != null && w.on() && ((World) (Object) this).isClient()) cir.setReturnValue(0f);
    }
}
