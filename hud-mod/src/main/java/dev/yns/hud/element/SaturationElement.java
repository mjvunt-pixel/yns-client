package dev.yns.hud.element;

import net.minecraft.client.MinecraftClient;

public class SaturationElement extends TextElement {
    public SaturationElement() { super("saturation", "Saturation", -5, 206, false); }

    @Override
    protected String[][] rows(MinecraftClient mc, boolean editing) {
        if (mc.player == null) return new String[][]{{"FOOD", "-"}};
        var h = mc.player.getHungerManager();
        return new String[][]{{"FOOD", h.getFoodLevel() + "/20"}, {"SAT", String.format("%.1f", h.getSaturationLevel())}};
    }
}
