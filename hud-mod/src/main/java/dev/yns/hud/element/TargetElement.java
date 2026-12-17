package dev.yns.hud.element;

import dev.yns.hud.CombatTracker;
import dev.yns.hud.Draw;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.LivingEntity;

/** The last thing you hit: name, distance and a health bar. */
public class TargetElement extends HudElement {
    public TargetElement() { super("target", "Target HUD", 200, 140, false); }

    @Override
    public void render(DrawContext ctx, MinecraftClient mc, int x, int y, boolean editing) {
        LivingEntity t = CombatTracker.target;
        String name;
        float hp, max;
        double dist;
        if (t != null && mc.player != null) {
            name = t.getName().getString();
            hp = t.getHealth();
            max = Math.max(1, t.getMaxHealth());
            dist = mc.player.distanceTo(t);
        } else if (editing) {
            name = "Opponent"; hp = 13; max = 20; dist = 2.8;
        } else {
            width = 120; height = 30;
            return;
        }
        width = Math.max(120, mc.textRenderer.getWidth(name) + 60);
        height = 30;
        Draw.panel(ctx, x, y, width, height);
        ctx.drawTextWithShadow(mc.textRenderer, "§l" + name, x + 7, y + 5, Draw.text);
        String d = String.format("%.1fm", dist);
        ctx.drawTextWithShadow(mc.textRenderer, d, x + width - 6 - mc.textRenderer.getWidth(d), y + 5, Draw.MUTED);
        float f = Math.max(0, Math.min(1, hp / max));
        int bw = width - 14;
        ctx.fill(x + 7, y + 18, x + 7 + bw, y + 24, 0x66000000);
        int col = f > 0.6f ? 0xFF3DDC84 : f > 0.3f ? 0xFFFFD166 : 0xFFFF6B6B;
        ctx.fill(x + 7, y + 18, x + 7 + Math.round(bw * f), y + 24, col);
        String h = String.format("%.1f", hp);
        ctx.drawTextWithShadow(mc.textRenderer, h, x + 7 + bw / 2 - mc.textRenderer.getWidth(h) / 2, y + 17, 0xFFFFFFFF);
    }
}
