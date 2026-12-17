package dev.yns.hud.mixin;

import dev.yns.hud.feature.More;
import net.minecraft.text.TextVisitFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(TextVisitFactory.class)
public class TextVisitMixin {
    @ModifyVariable(method = "visitFormatted(Ljava/lang/String;ILnet/minecraft/text/Style;Lnet/minecraft/text/Style;Lnet/minecraft/text/CharacterVisitor;)Z",
        at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private static String yns$nickHider(String text) {
        var n = More.NickHider.INSTANCE;
        return n == null ? text : n.apply(text);
    }
}
