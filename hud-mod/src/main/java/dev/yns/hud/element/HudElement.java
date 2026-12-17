package dev.yns.hud.element;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

public abstract class HudElement {
    public final String id;
    public final String name;
    public final int defaultX, defaultY;   // defaultX < 0 = anchored to the right edge
    public final boolean enabledByDefault;
    /** Size from the last render, used for dragging and clamping. */
    public int width = 40, height = 14;

    protected HudElement(String id, String name, int defaultX, int defaultY, boolean enabledByDefault) {
        this.id = id;
        this.name = name;
        this.defaultX = defaultX;
        this.defaultY = defaultY;
        this.enabledByDefault = enabledByDefault;
    }

    /** Style names this element offers in its settings (null = none). */
    public String[] modes() { return null; }

    /** Draw at x,y and update width/height. editing = true inside the HUD editor (show sample data). */
    public abstract void render(DrawContext ctx, MinecraftClient mc, int x, int y, boolean editing);
}
