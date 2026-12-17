package dev.yns.hud.element;

import net.minecraft.client.MinecraftClient;

public class LightElement extends TextElement {
    public LightElement() { super("light", "Light Level", 4, 298, false); }

    @Override
    protected String[][] rows(MinecraftClient mc, boolean editing) {
        if (mc.player == null || mc.world == null) return new String[][]{{"LIGHT", "-"}};
        int l = mc.world.getLightLevel(mc.player.getBlockPos());
        return new String[][]{{"LIGHT", (l == 0 ? "§c" : l < 8 ? "§e" : "§a") + l}};
    }
}
