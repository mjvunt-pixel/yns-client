package dev.yns.hud.feature;

import dev.yns.hud.HudConfig;
import dev.yns.hud.element.FeatureModule;
import net.minecraft.client.gui.DrawContext;

/** Replaces the vanilla crosshair with a clean one in your colour and size. */
public class Crosshair extends FeatureModule {
    private static final String[] MODES = {"Cross", "Dot", "Cross + Dot", "Circle", "Gap Cross"};
    public static Crosshair INSTANCE;

    public Crosshair() { super("crosshair", "Crosshair", "Custom shape, size & colour", false); INSTANCE = this; }

    @Override public String[] modes() { return MODES; }
    @Override public boolean usesSize() { return true; }
    @Override public boolean usesColor() { return true; }

    public void draw(DrawContext ctx) {
        HudConfig.Slot s = HudConfig.get().slot(this);
        int cx = ctx.getScaledWindowWidth() / 2, cy = ctx.getScaledWindowHeight() / 2;
        int len = Math.round(5 * s.scale), t = Math.max(1, Math.round(s.scale)), c = s.textColor, o = 0xAA000000;
        switch (Math.floorMod(s.mode, MODES.length)) {
            case 1 -> box(ctx, cx - t, cy - t, 2 * t, 2 * t, c, o);
            case 2 -> { cross(ctx, cx, cy, len, t, 3, c, o); box(ctx, cx - t / 2 - 0, cy - t / 2, Math.max(1, t), Math.max(1, t), c, o); }
            case 3 -> circle(ctx, cx, cy, Math.round(4 * s.scale), c);
            case 4 -> cross(ctx, cx, cy, len, t, 3, c, o);
            default -> cross(ctx, cx, cy, len, t, 0, c, o);
        }
    }

    private static void cross(DrawContext ctx, int cx, int cy, int len, int t, int gap, int c, int o) {
        int h = t / 2;
        if (gap == 0) {
            box(ctx, cx - len, cy - h, 2 * len + t, t, c, o);
            box(ctx, cx - h, cy - len, t, 2 * len + t, c, o);
            return;
        }
        box(ctx, cx - len - gap, cy - h, len, t, c, o);
        box(ctx, cx + gap + t, cy - h, len, t, c, o);
        box(ctx, cx - h, cy - len - gap, t, len, c, o);
        box(ctx, cx - h, cy + gap + t, t, len, c, o);
    }

    private static void box(DrawContext ctx, int x, int y, int w, int h, int c, int outline) {
        ctx.fill(x - 1, y - 1, x + w + 1, y + h + 1, outline);
        ctx.fill(x, y, x + w, y + h, c);
    }

    private static void circle(DrawContext ctx, int cx, int cy, int r, int c) {
        for (int a = 0; a < 360; a += 6) {
            int x = cx + (int) Math.round(Math.cos(Math.toRadians(a)) * r);
            int y = cy + (int) Math.round(Math.sin(Math.toRadians(a)) * r);
            ctx.fill(x, y, x + 1, y + 1, c);
        }
        ctx.fill(cx, cy, cx + 1, cy + 1, c);
    }
}
