package dev.yns.hud.element;

import dev.yns.hud.Draw;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

/** A panel of "LABEL value" rows. */
public abstract class TextElement extends HudElement {
    protected TextElement(String id, String name, int x, int y, boolean on) {
        super(id, name, x, y, on);
    }

    /** Each row is {label, value}. */
    protected abstract String[][] rows(MinecraftClient mc, boolean editing);

    @Override
    public void render(DrawContext ctx, MinecraftClient mc, int x, int y, boolean editing) {
        TextRenderer tr = mc.textRenderer;
        String[][] rows = rows(mc, editing);
        int labelW = 0, valueW = 0;
        for (String[] r : rows) {
            labelW = Math.max(labelW, tr.getWidth(r[0]));
            valueW = Math.max(valueW, tr.getWidth(r[1]));
        }
        width = 6 + labelW + 5 + valueW + 5;
        height = rows.length * 11 + 5;
        Draw.panel(ctx, x, y, width, height);
        for (int i = 0; i < rows.length; i++) {
            int ty = y + 4 + i * 11;
            ctx.drawTextWithShadow(tr, rows[i][0], x + 6, ty, Draw.PURPLE);
            ctx.drawTextWithShadow(tr, rows[i][1], x + 6 + labelW + 5, ty, Draw.WHITE);
        }
    }
}
