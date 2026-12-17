package dev.yns.hud;

import dev.yns.hud.element.HudElement;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/** Drag HUDs around. They snap to screen edges, the centre lines and each other. */
public class HudEditScreen extends Screen {
    private static final int SNAP = 4;

    private final Screen parent;
    private HudElement dragging;
    private int dragOffX, dragOffY;
    private Integer guideX, guideY;

    public HudEditScreen(Screen parent) {
        super(Text.literal("YNS Layout"));
        this.parent = parent;
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0x44000000);
        // faint centre lines
        ctx.drawVerticalLine(width / 2, 0, height, 0x22FFFFFF);
        ctx.drawHorizontalLine(0, width, height / 2, 0x22FFFFFF);
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        super.render(ctx, mx, my, delta);
        HudManager.renderAll(ctx, client, true);
        HudConfig cfg = HudConfig.get();
        for (HudElement e : HudManager.ELEMENTS) {
            HudConfig.Slot s = cfg.slot(e);
            if (!s.enabled || !e.isHud()) continue;
            int x = HudManager.resolveX(s, e, width), y = HudManager.resolveY(s, e, height);
            int w = HudManager.w(s, e), h = HudManager.h(s, e);
            boolean hover = e == dragging || (dragging == null && Draw.in(mx, my, x, y, w, h));
            Draw.outline(ctx, x - 1, y - 1, w + 2, h + 2, hover ? Draw.CYAN : 0x55FFFFFF);
            if (hover && dragging == null) {
                ctx.drawTextWithShadow(textRenderer, e.name + " §7· right-click for settings", x, y + h + 3, Draw.WHITE);
            }
        }
        if (dragging != null) {
            if (guideX != null) ctx.drawVerticalLine(guideX, 0, height, 0xCC4FD8FF);
            if (guideY != null) ctx.drawHorizontalLine(0, width, guideY, 0xCC4FD8FF);
        }

        // top bar
        String hint = "Drag to move  ·  Hold Alt to stop snapping  ·  Esc to go back";
        int bw = textRenderer.getWidth(hint) + 20;
        Draw.rect(ctx, (width - bw) / 2, 4, bw, 16, 0xE00B0B12);
        ctx.fillGradient((width - bw) / 2, 4, (width + bw) / 2, 5, Draw.PURPLE, Draw.CYAN);
        ctx.drawCenteredTextWithShadow(textRenderer, hint, width / 2, 9, Draw.MUTED);
    }

    private HudElement at(double mx, double my) {
        HudConfig cfg = HudConfig.get();
        for (int i = HudManager.ELEMENTS.size() - 1; i >= 0; i--) {
            HudElement e = HudManager.ELEMENTS.get(i);
            HudConfig.Slot s = cfg.slot(e);
            if (s.enabled && e.isHud() && Draw.in(mx, my, HudManager.resolveX(s, e, width), HudManager.resolveY(s, e, height),
                    HudManager.w(s, e), HudManager.h(s, e))) return e;
        }
        return null;
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        HudElement e = at(click.x(), click.y());
        if (e != null && click.button() == 1) {
            client.setScreen(new YnsMenuScreen(e));
            return true;
        }
        if (e != null && click.button() == 0) {
            HudConfig.Slot s = HudConfig.get().slot(e);
            dragging = e;
            dragOffX = (int) click.x() - HudManager.resolveX(s, e, width);
            dragOffY = (int) click.y() - HudManager.resolveY(s, e, height);
            return true;
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double dx, double dy) {
        if (dragging == null) return super.mouseDragged(click, dx, dy);
        HudConfig cfg = HudConfig.get();
        HudConfig.Slot s = cfg.slot(dragging);
        int w = HudManager.w(s, dragging), h = HudManager.h(s, dragging);
        int x = (int) click.x() - dragOffX, y = (int) click.y() - dragOffY;
        guideX = null;
        guideY = null;

        boolean snap = (click.modifiers() & GLFW.GLFW_MOD_ALT) == 0;
        if (snap) {
            // candidate lines: screen edges (with a 2px margin), centre, and other HUDs' edges
            int bestDx = SNAP + 1, bestDy = SNAP + 1;
            int[][] xs = {{2, 0}, {width - 2, 1}, {width / 2, 2}};
            int[][] ys = {{2, 0}, {height - 2, 1}, {height / 2, 2}};
            for (int[] c : xs) { int d = trySnapX(c[0], c[1], x, w); if (Math.abs(d) < Math.abs(bestDx)) { bestDx = d; guideX = c[0]; } }
            for (int[] c : ys) { int d = trySnapX(c[0], c[1], y, h); if (Math.abs(d) < Math.abs(bestDy)) { bestDy = d; guideY = c[0]; } }
            for (HudElement o : HudManager.ELEMENTS) {
                HudConfig.Slot os = cfg.slot(o);
                if (o == dragging || !os.enabled || !o.isHud()) continue;
                int ox = HudManager.resolveX(os, o, width), oy = HudManager.resolveY(os, o, height);
                int ow = HudManager.w(os, o), oh = HudManager.h(os, o);
                for (int line : new int[]{ox, ox + ow}) {
                    for (int mode = 0; mode < 2; mode++) {
                        int d = trySnapX(line, mode, x, w);
                        if (Math.abs(d) < Math.abs(bestDx)) { bestDx = d; guideX = line; }
                    }
                }
                for (int line : new int[]{oy, oy + oh, oy + oh + 2, oy - 2}) {
                    for (int mode = 0; mode < 2; mode++) {
                        int d = trySnapX(line, mode, y, h);
                        if (Math.abs(d) < Math.abs(bestDy)) { bestDy = d; guideY = line; }
                    }
                }
            }
            if (Math.abs(bestDx) <= SNAP) x += bestDx; else guideX = null;
            if (Math.abs(bestDy) <= SNAP) y += bestDy; else guideY = null;
        }

        x = Math.max(0, Math.min(x, width - w));
        y = Math.max(0, Math.min(y, height - h));
        // Keep elements in the right half anchored to the right edge so they survive window resizes.
        s.x = x + w / 2 > width / 2 ? x + w - width - 1 : x;
        s.y = y;
        return true;
    }

    /** Distance to move so that the box's start (mode 0), end (1) or centre (2) lands on the line. */
    private static int trySnapX(int line, int mode, int pos, int size) {
        return switch (mode) {
            case 0 -> line - pos;
            case 1 -> line - (pos + size);
            default -> line - (pos + size / 2);
        };
    }

    @Override
    public boolean mouseReleased(Click click) {
        if (dragging != null) {
            dragging = null;
            guideX = guideY = null;
            HudConfig.get().save();
            return true;
        }
        return super.mouseReleased(click);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (input.key() == HudConfig.get().menuKey) {
            close();
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public void close() {
        HudConfig.get().save();
        client.setScreen(parent);
    }

    @Override
    public boolean shouldPause() { return false; }
}
