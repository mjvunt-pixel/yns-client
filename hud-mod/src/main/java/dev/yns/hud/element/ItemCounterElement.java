package dev.yns.hud.element;

import dev.yns.hud.Draw;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

/** How many totems, gapples, pearls and arrows you are carrying. */
public class ItemCounterElement extends HudElement {
    private static final Item[] ITEMS = {Items.TOTEM_OF_UNDYING, Items.GOLDEN_APPLE, Items.ENCHANTED_GOLDEN_APPLE, Items.ENDER_PEARL, Items.ARROW};

    public ItemCounterElement() { super("items", "Item Counter", -5, 300, false); }

    @Override
    public void render(DrawContext ctx, MinecraftClient mc, int x, int y, boolean editing) {
        int[] counts = new int[ITEMS.length];
        if (mc.player != null) {
            var inv = mc.player.getInventory();
            for (int i = 0; i < inv.size(); i++) {
                ItemStack s = inv.getStack(i);
                for (int k = 0; k < ITEMS.length; k++) if (s.isOf(ITEMS[k])) counts[k] += s.getCount();
            }
        }
        int shown = 0;
        for (int k = 0; k < ITEMS.length; k++) if (counts[k] > 0 || editing) shown++;
        width = 6 + shown * 30;
        height = 22;
        if (shown == 0) { width = 40; return; }
        Draw.panel(ctx, x, y, width, height);
        int cx = x + 6;
        for (int k = 0; k < ITEMS.length; k++) {
            int c = editing && counts[k] == 0 ? (k + 1) * 3 : counts[k];
            if (c == 0) continue;
            ctx.drawItem(new ItemStack(ITEMS[k]), cx - 2, y + 3);
            ctx.drawTextWithShadow(mc.textRenderer, String.valueOf(c), cx + 14, y + 8, Draw.text);
            cx += 30;
        }
    }
}
