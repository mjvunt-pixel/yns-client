package dev.yns.hud.element;

import dev.yns.hud.CpsTracker;
import dev.yns.hud.Draw;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;

public class KeystrokesElement extends HudElement {
    private static final int K = 22, G = 2;

    public KeystrokesElement() { super("keystrokes", "Keystrokes", 4, 160, true); }

    @Override
    public void render(DrawContext ctx, MinecraftClient mc, int x, int y, boolean editing) {
        width = K * 3 + G * 2;
        height = K * 2 + G + 2 + (K - 4) + G + 12;
        var o = mc.options;
        key(ctx, mc, x + K + G, y, K, K, "W", o.forwardKey);
        int row2 = y + K + G;
        key(ctx, mc, x, row2, K, K, "A", o.leftKey);
        key(ctx, mc, x + K + G, row2, K, K, "S", o.backKey);
        key(ctx, mc, x + 2 * (K + G), row2, K, K, "D", o.rightKey);
        int row3 = row2 + K + G;
        int half = (width - G) / 2;
        key(ctx, mc, x, row3, half, K - 4, "LMB " + CpsTracker.left(), o.attackKey);
        key(ctx, mc, x + half + G, row3, width - half - G, K - 4, "RMB " + CpsTracker.right(), o.useKey);
        int row4 = row3 + K - 4 + G;
        key(ctx, mc, x, row4, width, 12, "———", o.jumpKey);
    }

    private void key(DrawContext ctx, MinecraftClient mc, int x, int y, int w, int h, String label, KeyBinding binding) {
        boolean down = binding.isPressed();
        ctx.fill(x, y, x + w, y + h, down ? 0xE6FFFFFF : Draw.PANEL);
        if (down) ctx.fillGradient(x, y + h - 2, x + w, y + h, Draw.PURPLE, Draw.CYAN);
        int tw = mc.textRenderer.getWidth(label);
        ctx.drawText(mc.textRenderer, label, x + (w - tw) / 2, y + (h - 8) / 2, down ? 0xFF111111 : Draw.WHITE, !down);
    }
}
