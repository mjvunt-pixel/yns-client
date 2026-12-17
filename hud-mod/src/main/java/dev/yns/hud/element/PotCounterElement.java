package dev.yns.hud.element;

import dev.yns.hud.Draw;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.potion.Potions;

/** How many healing potions (drink + splash) you are carrying. */
public class PotCounterElement extends HudElement {
    public PotCounterElement() { super("potcounter", "Pot Counter", -5, 334, false); }

    @Override public String description() { return "Healing potions left"; }

    @Override
    public void render(DrawContext ctx, MinecraftClient mc, int x, int y, boolean editing) {
        int pots = 0;
        if (mc.player != null) {
            var inv = mc.player.getInventory();
            for (int i = 0; i < inv.size(); i++) {
                ItemStack s = inv.getStack(i);
                if (!(s.isOf(Items.POTION) || s.isOf(Items.SPLASH_POTION))) continue;
                var c = s.get(DataComponentTypes.POTION_CONTENTS);
                if (c != null && (c.matches(Potions.HEALING) || c.matches(Potions.STRONG_HEALING))) pots += s.getCount();
            }
        }
        if (editing && pots == 0) pots = 8;
        width = 46;
        height = 22;
        Draw.panel(ctx, x, y, width, height);
        ctx.drawItem(new ItemStack(Items.SPLASH_POTION), x + 4, y + 3);
        ctx.drawTextWithShadow(mc.textRenderer, String.valueOf(pots), x + 24, y + 8, pots == 0 ? 0xFFFF6B6B : Draw.text);
    }
}
