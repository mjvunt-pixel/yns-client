package dev.yns.hud.element;

import dev.yns.hud.Draw;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.util.ArrayList;
import java.util.List;

/** Items on cooldown (ender pearl, chorus fruit, wind charge, shield...) with a bar. */
public class CooldownsElement extends HudElement {
    private static final Item[] ITEMS = {Items.ENDER_PEARL, Items.CHORUS_FRUIT, Items.WIND_CHARGE, Items.SHIELD, Items.GOAT_HORN, Items.MACE};

    public CooldownsElement() { super("cooldowns", "Cooldowns", 200, 60, false); }

    @Override public String description() { return "Pearl, chorus & more timers"; }

    @Override
    public void render(DrawContext ctx, MinecraftClient mc, int x, int y, boolean editing) {
        List<ItemStack> list = new ArrayList<>();
        List<Float> prog = new ArrayList<>();
        if (mc.player != null) {
            var cd = mc.player.getItemCooldownManager();
            for (Item it : ITEMS) {
                ItemStack s = new ItemStack(it);
                float p = cd.getCooldownProgress(s, 0f);
                if (p > 0) { list.add(s); prog.add(p); }
            }
        }
        if (list.isEmpty() && editing) { list.add(new ItemStack(Items.ENDER_PEARL)); prog.add(0.6f); }
        width = 70;
        height = Math.max(1, list.size()) * 18 + 4;
        if (list.isEmpty()) return;
        Draw.panel(ctx, x, y, width, height);
        for (int i = 0; i < list.size(); i++) {
            int iy = y + 2 + i * 18;
            ctx.drawItem(list.get(i), x + 6, iy + 1);
            ctx.fill(x + 26, iy + 7, x + 64, iy + 11, 0x66000000);
            ctx.fill(x + 26, iy + 7, x + 26 + Math.round(38 * (1 - prog.get(i))), iy + 11, Draw.accent);
        }
    }
}
