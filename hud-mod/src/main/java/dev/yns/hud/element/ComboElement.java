package dev.yns.hud.element;

import dev.yns.hud.CombatTracker;
import net.minecraft.client.MinecraftClient;

public class ComboElement extends TextElement {
    public ComboElement() { super("combo", "Combo", 4, 266, false); }

    @Override
    protected String[][] rows(MinecraftClient mc, boolean editing) {
        int c = editing && CombatTracker.combo == 0 ? 4 : CombatTracker.combo;
        return new String[][]{{"COMBO", c == 0 ? "-" : c + " hits"}};
    }
}
