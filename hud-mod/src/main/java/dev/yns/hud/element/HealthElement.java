package dev.yns.hud.element;

import net.minecraft.client.MinecraftClient;

public class HealthElement extends TextElement {
    public HealthElement() { super("health", "Health", -5, 190, false); }

    @Override
    protected String[][] rows(MinecraftClient mc, boolean editing) {
        if (mc.player == null) return new String[][]{{"HP", "-"}};
        float hp = mc.player.getHealth(), abs = mc.player.getAbsorptionAmount();
        String c = hp > 12 ? "§a" : hp > 6 ? "§e" : "§c";
        return new String[][]{{"HP", c + String.format("%.1f", hp) + (abs > 0 ? " §6+" + String.format("%.0f", abs) : "") + " §7/ " + (int) mc.player.getMaxHealth()}};
    }
}
