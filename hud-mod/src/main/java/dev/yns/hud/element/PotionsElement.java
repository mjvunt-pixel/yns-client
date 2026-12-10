package dev.yns.hud.element;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.effect.StatusEffectInstance;

import java.util.ArrayList;
import java.util.List;

public class PotionsElement extends TextElement {
    private static final String[] ROMAN = {"", "", " II", " III", " IV", " V", " VI", " VII", " VIII", " IX", " X"};

    public PotionsElement() { super("potions", "Potions", -5, 220, true); }

    @Override
    protected String[][] rows(MinecraftClient mc, boolean editing) {
        List<String[]> rows = new ArrayList<>();
        if (mc.player != null) {
            for (StatusEffectInstance e : mc.player.getStatusEffects()) {
                int level = e.getAmplifier() + 1;
                String name = e.getEffectType().value().getName().getString()
                    + (level < ROMAN.length ? ROMAN[level] : " " + level);
                rows.add(new String[]{name, time(e)});
            }
        }
        if (rows.isEmpty()) rows.add(editing ? new String[]{"Speed II", "1:30"} : new String[]{"", ""});
        return rows.toArray(new String[0][]);
    }

    @Override
    public void render(net.minecraft.client.gui.DrawContext ctx, MinecraftClient mc, int x, int y, boolean editing) {
        if (!editing && (mc.player == null || mc.player.getStatusEffects().isEmpty())) return;
        super.render(ctx, mc, x, y, editing);
    }

    private static String time(StatusEffectInstance e) {
        if (e.isInfinite()) return "∞";
        int secs = e.getDuration() / 20;
        return (secs / 60) + ":" + String.format("%02d", secs % 60);
    }
}
