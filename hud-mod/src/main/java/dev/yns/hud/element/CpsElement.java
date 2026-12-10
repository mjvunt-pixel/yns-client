package dev.yns.hud.element;

import dev.yns.hud.CpsTracker;
import net.minecraft.client.MinecraftClient;

public class CpsElement extends TextElement {
    public CpsElement() { super("cps", "CPS", 4, 22, true); }

    @Override
    protected String[][] rows(MinecraftClient mc, boolean editing) {
        return new String[][]{{"CPS", CpsTracker.left() + " | " + CpsTracker.right()}};
    }
}
