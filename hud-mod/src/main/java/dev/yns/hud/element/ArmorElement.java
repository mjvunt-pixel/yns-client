package dev.yns.hud.element;

import dev.yns.hud.Draw;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.util.ArrayList;
import java.util.List;

public class ArmorElement extends HudElement {
    private static final EquipmentSlot[] SLOTS = {
        EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND
    };

    public ArmorElement() { super("armor", "Armor", -5, 120, true); }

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
            items.add(new ItemStack(Items.DIAMOND_HELMET));
            items.add(new ItemStack(Items.DIAMOND_CHESTPLATE));
        }

        int textW = 0;
        for (ItemStack s : items) textW = Math.max(textW, mc.textRenderer.getWidth(label(s)));
        width = 6 + 16 + 4 + textW + 5;
        height = Math.max(1, items.size()) * 18 + 4;
        if (items.isEmpty()) return;

        Draw.panel(ctx, x, y, width, height);
        for (int i = 0; i < items.size(); i++) {
            ItemStack s = items.get(i);
            int iy = y + 2 + i * 18;
            ctx.drawItem(s, x + 6, iy + 1);
            ctx.drawTextWithShadow(mc.textRenderer, label(s), x + 26, iy + 5, color(s));
        }
    }

    private static String label(ItemStack s) {
        if (s.isDamageable()) return String.valueOf(s.getMaxDamage() - s.getDamage());
        return s.getCount() > 1 ? "x" + s.getCount() : "";
    }

    private static int color(ItemStack s) {
        if (!s.isDamageable()) return Draw.WHITE;
        float left = 1f - (float) s.getDamage() / s.getMaxDamage();
        return left > 0.5f ? 0xFF7CFFA0 : left > 0.2f ? 0xFFFFD166 : 0xFFFF6B6B;
    }
}
