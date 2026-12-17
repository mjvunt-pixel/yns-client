package dev.yns.hud;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.ResourcePackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public class YnsHudClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        // "YNS Look": clean font + dark hotbar/buttons. On by default; can be turned off in Options > Resource Packs.
        FabricLoader.getInstance().getModContainer("yns-hud").ifPresent(mod ->
            ResourceManagerHelper.registerBuiltinResourcePack(Identifier.of("yns-hud", "yns_look"), mod,
                Text.literal("YNS Look"), ResourcePackActivationType.DEFAULT_ENABLED));
    }
}
