package dev.yns.hud.element;

import dev.yns.hud.Draw;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.MathHelper;

/** A heading strip: N / NE / E ... sliding as you turn, with the exact angle under it. */
public class CompassElement extends HudElement {
    private static final String[] LABELS = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};
    private static final int W = 140, PX_PER_DEG = 1;

    public CompassElement() { super("compass", "Direction", 200, 4, false); }

    @Override
    public void render(DrawContext ctx, MinecraftClient mc, int x, int y, boolean editing) {
        width = W;
        height = 24;
        float yaw = mc.player == null ? 0 : MathHelper.wrapDegrees(mc.player.getYaw());
        Draw.panel(ctx, x, y, width, height);
        ctx.enableScissor(x + 3, y, x + width, y + height);   // scissor is in screen space; fine at scale 1
        int cx = x + W / 2;
        for (int deg = -180; deg < 540; deg += 15) {
            float off = MathHelper.wrapDegrees(deg - yaw);
            int px = cx + Math.round(off * PX_PER_DEG);
            if (px < x + 4 || px > x + W - 4) continue;
            int d = Math.floorMod(deg, 360);
            if (d % 45 == 0) {
                String l = LABELS[d / 45];
                int tw = mc.textRenderer.getWidth(l);
                ctx.drawTextWithShadow(mc.textRenderer, l, px - tw / 2, y + 3, l.length() == 1 ? Draw.text : Draw.MUTED);
            } else {
                ctx.fill(px, y + 6, px + 1, y + 9, 0x88FFFFFF);
            }
            if (deg >= 180) break;
        }
        ctx.disableScissor();
        ctx.fill(cx, y + 12, cx + 1, y + 15, Draw.accent);
        String a = Math.round(Math.floorMod((int) yaw + 180, 360)) + "°";
        ctx.drawTextWithShadow(mc.textRenderer, a, cx - mc.textRenderer.getWidth(a) / 2, y + 15, Draw.MUTED);
    }
}
