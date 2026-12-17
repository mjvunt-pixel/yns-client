package dev.yns.hud.feature;

import dev.yns.hud.Draw;
import dev.yns.hud.HudConfig;
import dev.yns.hud.element.FeatureModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

/** Saved places with labels that float on screen. Press B to add one where you stand. */
public class Waypoints extends FeatureModule {
    public static Waypoints INSTANCE;
    private static final int[] COLORS = {0xFF4FD8FF, 0xFFA77BFF, 0xFF3DDC84, 0xFFFFD166, 0xFFFF6B6B, 0xFFFF7AC6};

    public Waypoints() { super("waypoints", "Waypoints", "Press B to mark a place", true); INSTANCE = this; }

    @Override public int defaultKey() { return GLFW.GLFW_KEY_B; }

    public void addHere(MinecraftClient mc) {
        if (mc.player == null || mc.world == null) return;
        HudConfig cfg = HudConfig.get();
        HudConfig.Waypoint w = new HudConfig.Waypoint();
        w.name = "Waypoint " + (cfg.waypoints.size() + 1);
        w.x = mc.player.getBlockX(); w.y = mc.player.getBlockY(); w.z = mc.player.getBlockZ();
        w.dim = mc.world.getRegistryKey().getValue().toString();
        w.color = COLORS[cfg.waypoints.size() % COLORS.length];
        cfg.waypoints.add(w);
        cfg.save();
        mc.player.sendMessage(net.minecraft.text.Text.literal("§d[YNS]§r Saved " + w.name + " at " + w.x + " " + w.y + " " + w.z + ". Manage it in the Right Shift menu."), false);
    }

    /** Floating labels: name and distance at each waypoint's position on screen. */
    public void render(DrawContext ctx, MinecraftClient mc) {
        if (!on() || mc.player == null || mc.world == null) return;
        String dim = mc.world.getRegistryKey().getValue().toString();
        int sw = ctx.getScaledWindowWidth(), sh = ctx.getScaledWindowHeight();
        for (HudConfig.Waypoint w : HudConfig.get().waypoints) {
            if (!w.visible || !dim.equals(w.dim)) continue;
            Vec3d at = new Vec3d(w.x + 0.5, w.y + 1.2, w.z + 0.5);
            Vec3d ndc = mc.gameRenderer.project(at);
            if (ndc.z <= -1 || ndc.z >= 1) continue;                // behind you
            int sx = (int) ((ndc.x + 1) / 2 * sw), sy = (int) ((1 - ndc.y) / 2 * sh);
            if (sx < -50 || sx > sw + 50 || sy < -20 || sy > sh + 20) continue;
            int dist = (int) Math.round(mc.player.getEntityPos().distanceTo(at));
            String label = w.name + " §7" + dist + "m";
            int tw = mc.textRenderer.getWidth(label);
            ctx.fill(sx - tw / 2 - 4, sy - 12, sx + tw / 2 + 4, sy, 0xAA090912);
            ctx.fill(sx - tw / 2 - 4, sy, sx + tw / 2 + 4, sy + 1, w.color);
            ctx.drawTextWithShadow(mc.textRenderer, label, sx - tw / 2, sy - 10, Draw.WHITE);
            ctx.fill(sx - 1, sy + 3, sx + 2, sy + 6, w.color);
        }
    }
}
