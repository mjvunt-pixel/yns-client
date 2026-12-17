package dev.yns.hud.element;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.TntEntity;

/** Time until the nearest lit TNT explodes. */
public class TntTimerElement extends TextElement {
    public TntTimerElement() { super("tnttimer", "TNT Timer", 200, 100, false); }

    @Override public String description() { return "Fuse of the nearest lit TNT"; }

    @Override
    protected String[][] rows(MinecraftClient mc, boolean editing) {
        TntEntity near = null;
        double best = 64 * 64;
        if (mc.world != null && mc.player != null) {
            for (var e : mc.world.getEntities()) {
                if (e instanceof TntEntity t) {
                    double d = t.squaredDistanceTo(mc.player);
                    if (d < best) { best = d; near = t; }
                }
            }
        }
        if (near == null) return new String[][]{{"TNT", editing ? "§c2.35s" : "-"}};
        float s = near.getFuse() / 20f;
        return new String[][]{{"TNT", (s < 1 ? "§c" : s < 2 ? "§e" : "§a") + String.format("%.2fs", s) + " §7" + (int) Math.sqrt(best) + "m"}};
    }
}
