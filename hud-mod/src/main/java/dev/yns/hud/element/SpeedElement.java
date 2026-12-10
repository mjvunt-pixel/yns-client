package dev.yns.hud.element;

import net.minecraft.client.MinecraftClient;

public class SpeedElement extends TextElement {
    public SpeedElement() { super("speed", "Speed", 4, 124, false); }

    @Override
    protected String[][] rows(MinecraftClient mc, boolean editing) {
        double bps = 0;
        if (mc.player != null) {
            double dx = mc.player.getX() - mc.player.prevX;
            double dz = mc.player.getZ() - mc.player.prevZ;
            bps = Math.sqrt(dx * dx + dz * dz) * 20.0;
        }
        return new String[][]{{"SPEED", String.format("%.2f b/s", bps)}};
    }
}
