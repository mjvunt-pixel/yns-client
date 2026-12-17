package dev.yns.hud.element;

import dev.yns.hud.Draw;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.util.ArrayList;
import java.util.List;

/** Armour and held items with durability, in one of five styles. */
public class ArmorElement extends HudElement {
    private static final EquipmentSlot[] SLOTS = {
        EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET,
        EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND
    };
    private static final String[] MODES = {"List", "Percent", "Bars", "Row", "Compact"};

    public ArmorElement() { super("armor", "Armor", -5, 120, true); }

    @Override
    public String[] modes() { return MODES; }

    @Override
    public void render(DrawContext ctx, MinecraftClient mc, int x, int y, boolean editing) {
        List<ItemStack> items = new ArrayList<>();
        if (mc.player != null) {
            for (EquipmentSlot slot : SLOTS) {
                ItemStack s = mc.player.getEquippedStack(slot);
                if (!s.isEmpty()) items.add(s);
            }
        }
        if (items.isEmpty() && editing) {
            items.add(sample(Items.NETHERITE_HELMET, 0.9f));
            items.add(sample(Items.NETHERITE_CHESTPLATE, 0.55f));
            items.add(sample(Items.DIAMOND_LEGGINGS, 0.3f));
            items.add(sample(Items.DIAMOND_BOOTS, 0.12f));
            items.add(sample(Items.NETHERITE_SWORD, 0.8f));
        }
        if (items.isEmpty()) { width = 40; height = 18; return; }

        var tr = mc.textRenderer;
        switch (Draw.mode) {
            case 3 -> { // Row: icons side by side, value underneath
                width = 4 + items.size() * 20;
                height = 30;
                Draw.panel(ctx, x, y, width, height);
                for (int i = 0; i < items.size(); i++) {
                    ItemStack s = items.get(i);
                    int ix = x + 4 + i * 20;
                    ctx.drawItem(s, ix + 1, y + 2);
                    String v = value(s, true);
                    ctx.drawTextWithShadow(tr, v, ix + 9 - tr.getWidth(v) / 2, y + 20, color(s));
                }
            }
            case 4 -> { // Compact: icons only, with a thin durability line
                width = 4 + items.size() * 18;
                height = 22;
                Draw.panel(ctx, x, y, width, height);
                for (int i = 0; i < items.size(); i++) {
                    ItemStack s = items.get(i);
                    int ix = x + 4 + i * 18;
                    ctx.drawItem(s, ix, y + 2);
                    if (s.isDamageable()) {
                        ctx.fill(ix + 1, y + 19, ix + 15, y + 20, 0x88000000);
                        ctx.fill(ix + 1, y + 19, ix + 1 + Math.round(14 * left(s)), y + 20, color(s));
                    }
                }
            }
            default -> { // List / Percent / Bars: one row per item
                int textW = 0;
                for (ItemStack s : items) textW = Math.max(textW, tr.getWidth(value(s, Draw.mode == 1)));
                int barW = Draw.mode == 2 ? 44 : 0;
                width = 6 + 16 + 4 + (barW > 0 ? barW + 4 : 0) + textW + 5;
                height = items.size() * 18 + 4;
                Draw.panel(ctx, x, y, width, height);
                for (int i = 0; i < items.size(); i++) {
                    ItemStack s = items.get(i);
                    int iy = y + 2 + i * 18;
                    ctx.drawItem(s, x + 6, iy + 1);
                    int tx = x + 26;
                    if (barW > 0) {
                        ctx.fill(tx, iy + 7, tx + barW, iy + 11, 0x66000000);
                        if (s.isDamageable()) ctx.fill(tx, iy + 7, tx + Math.round(barW * left(s)), iy + 11, color(s));
                        tx += barW + 4;
                    }
                    ctx.drawTextWithShadow(tr, value(s, Draw.mode == 1), tx, iy + 5, color(s));
                }
            }
        }
    }

    private static ItemStack sample(net.minecraft.item.Item item, float left) {
        ItemStack s = new ItemStack(item);
        if (s.isDamageable()) s.setDamage(Math.round(s.getMaxDamage() * (1 - left)));
        return s;
    }

    private static float left(ItemStack s) {
        return s.isDamageable() ? 1f - (float) s.getDamage() / s.getMaxDamage() : 1f;
    }

    private static String value(ItemStack s, boolean percent) {
        if (s.isDamageable()) return percent ? Math.round(left(s) * 100) + "%" : String.valueOf(s.getMaxDamage() - s.getDamage());
        return s.getCount() > 1 ? "x" + s.getCount() : "";
    }

    private static int color(ItemStack s) {
        if (!s.isDamageable()) return Draw.text;
        float l = left(s);
        return l > 0.5f ? 0xFF7CFFA0 : l > 0.2f ? 0xFFFFD166 : 0xFFFF6B6B;
    }
}
