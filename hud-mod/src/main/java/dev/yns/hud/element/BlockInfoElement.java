package dev.yns.hud.element;

import dev.yns.hud.Draw;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;

/** What you're looking at: block with icon, or a mob with its health. */
public class BlockInfoElement extends HudElement {
    public BlockInfoElement() { super("blockinfo", "Block Info", 200, 30, false); }

    @Override public String description() { return "What you're looking at"; }

    @Override
    public void render(DrawContext ctx, MinecraftClient mc, int x, int y, boolean editing) {
        ItemStack icon = ItemStack.EMPTY;
        String name = null, sub = null;
        HitResult hit = mc.crosshairTarget;
        if (mc.world != null && hit instanceof BlockHitResult bh && hit.getType() == HitResult.Type.BLOCK) {
            var state = mc.world.getBlockState(bh.getBlockPos());
            name = state.getBlock().getName().getString();
            icon = new ItemStack(state.getBlock().asItem());
            var p = bh.getBlockPos();
            sub = p.getX() + " " + p.getY() + " " + p.getZ();
        } else if (hit instanceof EntityHitResult eh) {
            name = eh.getEntity().getName().getString();
            if (eh.getEntity() instanceof LivingEntity le) sub = String.format("%.1f / %.0f hp", le.getHealth(), le.getMaxHealth());
        } else if (editing) {
            name = "Diamond Ore"; sub = "12 -54 88"; icon = new ItemStack(Items.DIAMOND_ORE);
        }
        var tr = mc.textRenderer;
        if (name == null) { width = 80; height = 26; return; }
        int tx = icon.isEmpty() ? 7 : 26;
        width = tx + Math.max(tr.getWidth(name), sub == null ? 0 : tr.getWidth(sub)) + 7;
        height = 26;
        Draw.panel(ctx, x, y, width, height);
        if (!icon.isEmpty()) ctx.drawItem(icon, x + 6, y + 5);
        ctx.drawTextWithShadow(tr, name, x + tx, y + 4, Draw.text);
        if (sub != null) ctx.drawTextWithShadow(tr, sub, x + tx, y + 14, Draw.MUTED);
    }
}
