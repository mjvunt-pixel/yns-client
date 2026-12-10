package dev.yns.hud.element;

import dev.yns.hud.Draw;
import dev.yns.hud.HudConfig;
import dev.yns.hud.TeamClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.util.math.MathHelper;

import java.util.ArrayList;
import java.util.List;

/** Team list: name, coords, direction + distance (or dimension), health and totem warning. */
public class TeamElement extends HudElement {
    private static final String[] ARROWS = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};
    private static final int[] NAME_COLORS = {0xFFFF7AC6, 0xFF7CFFA0, 0xFF6FD3FF, 0xFFFFD166, 0xFFB48CFF, 0xFFFF8A65, 0xFF4FE3C1, 0xFFFF6B6B};

    public TeamElement() { super("team", "Team", -5, 60, true); }

    private record Row(String name, int nameColor, String coords, String where, int whereColor, String hp, int hpColor, String totem) {}

    @Override
    public void render(DrawContext ctx, MinecraftClient mc, int x, int y, boolean editing) {
        ClientPlayerEntity me = mc.player;
        if (me == null || mc.world == null) return;
        boolean active = HudConfig.get().teamEnabled;
        if (!active && !editing) { width = 0; height = 0; return; }

        String myDim = mc.world.getRegistryKey().getValue().getPath();
        List<Row> rows = new ArrayList<>();
        float myHp = me.getHealth() + me.getAbsorptionAmount();
        rows.add(new Row(mc.getSession().getUsername(), Draw.WHITE, coords(me.getBlockX(), me.getBlockY(), me.getBlockZ()),
            "you", Draw.MUTED, hp(myHp), hpColor(myHp), me.getInventory().count(Items.TOTEM_OF_UNDYING) == 0 ? "no totem" : ""));

        List<TeamClient.Member> members = TeamClient.members();
        if (members.isEmpty() && editing) {
            TeamClient.Member a = new TeamClient.Member();
            a.name = "Teammate"; a.x = me.getBlockX() + 60; a.y = 70; a.z = me.getBlockZ() - 40; a.dim = myDim; a.hp = 20; a.totems = 1;
            TeamClient.Member b = new TeamClient.Member();
            b.name = "Friend"; b.x = 120; b.y = 40; b.z = -300; b.dim = "the_nether"; b.hp = 9; b.totems = 0;
            members = List.of(a, b);
        }
        for (TeamClient.Member m : members) {
            String where;
            int whereColor = Draw.WHITE;
            if (myDim.equals(m.dim)) {
                double dx = m.x + 0.5 - me.getX(), dz = m.z + 0.5 - me.getZ();
                float targetYaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
                int idx = Math.floorMod(Math.round(MathHelper.wrapDegrees(targetYaw - me.getYaw()) / 45f), 8);
                where = ARROWS[idx] + " " + Math.round(Math.sqrt(dx * dx + dz * dz)) + "m";
            } else {
                where = "[" + dimName(m.dim) + "]";
                whereColor = Draw.CYAN;
            }
            rows.add(new Row(m.name, colorFor(m.name), coords(m.x, m.y, m.z), where, whereColor,
                hp(m.hp), hpColor(m.hp), m.totems == 0 ? "no totem" : ""));
        }

        TextRenderer tr = mc.textRenderer;
        int wName = 0, wCoords = 0, wWhere = 0, wHp = 0, wTotem = 0;
        for (Row r : rows) {
            wName = Math.max(wName, tr.getWidth(r.name));
            wCoords = Math.max(wCoords, tr.getWidth(r.coords));
            wWhere = Math.max(wWhere, tr.getWidth(r.where));
            wHp = Math.max(wHp, tr.getWidth(r.hp));
            wTotem = Math.max(wTotem, tr.getWidth(r.totem));
        }
        String title = "Team (" + rows.size() + ")" + (active || !editing ? "" : "  §7sharing off");
        int gap = 8;
        width = Math.max(tr.getWidth(title) + 12, 6 + wName + gap + wCoords + gap + wWhere + gap + wHp + (wTotem > 0 ? gap + wTotem : 0) + 6);
        height = 16 + rows.size() * 11 + 2;

        Draw.panel(ctx, x, y, width, height);
        ctx.drawTextWithShadow(tr, title, x + 6, y + 4, Draw.PURPLE);
        if (active && !TeamClient.status().equals("Connected")) {
            String st = TeamClient.status();
            ctx.drawTextWithShadow(tr, st, x + width - tr.getWidth(st) - 6, y + 4, 0xFFFFD166);
        }
        for (int i = 0; i < rows.size(); i++) {
            Row r = rows.get(i);
            int ry = y + 16 + i * 11;
            int cx = x + 6;
            ctx.drawTextWithShadow(tr, r.name, cx, ry, r.nameColor); cx += wName + gap;
            ctx.drawTextWithShadow(tr, r.coords, cx, ry, Draw.MUTED); cx += wCoords + gap;
            ctx.drawTextWithShadow(tr, r.where, cx, ry, r.whereColor); cx += wWhere + gap;
            ctx.drawTextWithShadow(tr, r.hp, cx, ry, r.hpColor); cx += wHp + gap;
            if (!r.totem.isEmpty()) ctx.drawTextWithShadow(tr, r.totem, cx, ry, 0xFFFF6B6B);
        }
    }

    private static String coords(int x, int y, int z) { return x + " " + y + " " + z; }

    private static String hp(float hp) { return Math.round(hp) + "hp"; }

    private static int hpColor(float hp) { return hp >= 14 ? 0xFF7CFFA0 : hp >= 7 ? 0xFFFFD166 : 0xFFFF6B6B; }

    private static int colorFor(String name) { return NAME_COLORS[Math.floorMod(name.hashCode(), NAME_COLORS.length)]; }

    private static String dimName(String dim) {
        return switch (dim) {
            case "overworld" -> "Overworld";
            case "the_nether" -> "Nether";
            case "the_end" -> "End";
            default -> dim;
        };
    }
}
