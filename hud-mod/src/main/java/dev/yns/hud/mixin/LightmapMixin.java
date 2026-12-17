package dev.yns.hud.mixin;

import dev.yns.hud.feature.Simple;
import net.minecraft.client.option.SimpleOption;
import net.minecraft.client.render.LightmapTextureManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(LightmapTextureManager.class)
public class LightmapMixin {
    /** The third option read in update() is brightness (gamma). Fullbright pushes it far past the slider. */
    @Redirect(method = "update", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/option/SimpleOption;getValue()Ljava/lang/Object;", ordinal = 2))
    private Object yns$fullbright(SimpleOption<?> option) {
        if (Simple.Fullbright.INSTANCE != null && Simple.Fullbright.INSTANCE.on()) return 12.0;
        return option.getValue();
    }
}
