package dev.yns.hud.element;

import dev.yns.hud.CombatTracker;
import net.minecraft.client.MinecraftClient;

public class ReachElement extends TextElement {
    public ReachElement() { super("reach", "Reach", 4, 250, false); }

    @Override
    protected String[][] rows(MinecraftClient mc, boolean editing) {
        boolean fresh = CombatTracker.lastReach >= 0 && System.currentTimeMillis() - CombatTracker.lastReachAt < 3000;
        String v = fresh ? String.format("%.2f blocks", CombatTracker.lastReach) : editing ? "3.04 blocks" : "-";
        return new String[][]{{"REACH", v}};
    }
}
