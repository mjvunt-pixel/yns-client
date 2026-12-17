package dev.yns.hud;

import net.minecraft.client.gui.DrawContext;

/** Shared YNS look: dark glass panel with a purple-to-cyan accent bar. */
public final class Draw {
    public static final int PURPLE = 0xFFA77BFF;
    public static final int CYAN = 0xFF4FD8FF;
    public static final int WHITE = 0xFFFFFFFF;
    public static final int MUTED = 0xFFB4B0CC;
    public static final int PANEL = 0x99090912;

    /** Style of the element being drawn right now (set by HudManager). */
    public static int text = WHITE, accent = PURPLE;
    public static boolean background = true;
    public static int mode = 0;

    private Draw() {}

    public static void style(HudConfig.Slot s) {
        text = s.textColor; accent = s.accent; background = s.background; mode = s.mode;
    }

    public static void resetStyle() {
        text = WHITE; accent = PURPLE; background = true; mode = 0;
    }

    /** Fill colour for key boxes etc: normal glass, or faint when background is off. */
    public static int box() {
        return background ? PANEL : 0x33000000;
    }

    public static void panel(DrawContext ctx, int x, int y, int w, int h) {
        if (!background) return;
        ctx.fill(x, y, x + w, y + h, PANEL);
        ctx.fillGradient(x, y, x + 2, y + h, accent, CYAN);
    }

    public static void rect(DrawContext ctx, int x, int y, int w, int h, int color) {
        ctx.fill(x, y, x + w, y + h, color);
    }

    public static void outline(DrawContext ctx, int x, int y, int w, int h, int color) {
        ctx.drawStrokedRectangle(x, y, w, h, color);
    }

    public static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
