package dev.yns.hud.element;

import net.minecraft.client.MinecraftClient;

public class FpsElement extends TextElement {
    public FpsElement() { super("fps", "FPS", 4, 4, true); }

    @Override
    protected String[][] rows(MinecraftClient mc, boolean editing) {
        return new String[][]{{"FPS", String.valueOf(mc.getCurrentFps())}};
    }
}
