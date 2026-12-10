package dev.yns.hud;

import net.minecraft.client.gui.DrawContext;

/** Shared YNS look: dark glass panel with a purple-to-cyan accent bar. */
public final class Draw {
    public static final int PURPLE = 0xFFA77BFF;
    public static final int CYAN = 0xFF4FD8FF;
    public static final int WHITE = 0xFFFFFFFF;
    public static final int MUTED = 0xFFB4B0CC;
    public static final int PANEL = 0x99090912;

    private Draw() {}

    public static void panel(DrawContext ctx, int x, int y, int w, int h) {
        ctx.fill(x, y, x + w, y + h, PANEL);
        ctx.fillGradient(x, y, x + 2, y + h, PURPLE, CYAN);
    }
}
