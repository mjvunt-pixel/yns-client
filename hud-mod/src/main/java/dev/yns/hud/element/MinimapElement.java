package dev.yns.hud.element;

import dev.yns.hud.Draw;
import dev.yns.hud.HudConfig;
import net.minecraft.block.MapColor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;

/** A top-down map of the blocks around you, north up, with players and waypoints. */
public class MinimapElement extends HudElement {
    private static final int R = 32;                  // blocks each side of you
    private static final int N = R * 2;
    private final int[] colors = new int[N * N];
    private long lastScan;
    private int scanX = Integer.MIN_VALUE, scanZ;

    public MinimapElement() { super("minimap", "Minimap", -5, 4, false); }

    @Override public String description() { return "Map of the area around you"; }

    private void scan(MinecraftClient mc, int px, int pz) {
        var world = mc.world;
        BlockPos.Mutable pos = new BlockPos.Mutable();
        int[] heights = new int[N * N];
        for (int dz = 0; dz < N; dz++) {
            for (int dx = 0; dx < N; dx++) {
                int x = px - R + dx, z = pz - R + dz, i = dz * N + dx;
                if (!world.getChunkManager().isChunkLoaded(x >> 4, z >> 4)) { colors[i] = 0xFF101018; heights[i] = Integer.MIN_VALUE; continue; }
                int y = world.getTopY(Heightmap.Type.WORLD_SURFACE, x, z) - 1;
                MapColor c = MapColor.CLEAR;
                for (int k = 0; k < 6 && y > world.getBottomY(); k++, y--) {
                    pos.set(x, y, z);
                    c = world.getBlockState(pos).getMapColor(world, pos);
                    if (c != MapColor.CLEAR) break;
                }
                heights[i] = y;
                MapColor.Brightness b = MapColor.Brightness.NORMAL;
                if (dz > 0 && heights[i - N] != Integer.MIN_VALUE) {
                    if (y > heights[i - N]) b = MapColor.Brightness.HIGH;
                    else if (y < heights[i - N]) b = MapColor.Brightness.LOW;
                }
                colors[i] = c == MapColor.CLEAR ? 0xFF101018 : 0xFF000000 | (c.getRenderColor(b) & 0xFFFFFF);
            }
        }
        scanX = px; scanZ = pz; lastScan = System.currentTimeMillis();
    }

    @Override
    public void render(DrawContext ctx, MinecraftClient mc, int x, int y, boolean editing) {
        width = N + 6;
        height = N + 6;
        Draw.panel(ctx, x, y, width, height);
        Draw.outline(ctx, x + 2, y + 2, N + 2, N + 2, 0x55FFFFFF);
        if (mc.player == null || mc.world == null) return;
        int px = mc.player.getBlockX(), pz = mc.player.getBlockZ();
        if (System.currentTimeMillis() - lastScan > 500 || Math.abs(px - scanX) + Math.abs(pz - scanZ) > 2) scan(mc, px, pz);
        int ox = x + 3, oy = y + 3;
        for (int dz = 0; dz < N; dz++) {
            int row = dz * N, runStart = 0;
            for (int dx = 1; dx <= N; dx++) {      // draw runs of the same colour as one rectangle
                if (dx == N || colors[row + dx] != colors[row + runStart]) {
                    ctx.fill(ox + runStart, oy + dz, ox + dx, oy + dz + 1, colors[row + runStart]);
                    runStart = dx;
                }
            }
        }
        // waypoints and other players
        String dim = mc.world.getRegistryKey().getValue().toString();
        for (HudConfig.Waypoint w : HudConfig.get().waypoints) {
            if (!w.visible || !dim.equals(w.dim)) continue;
            int wx = clamp(w.x - px + R), wz = clamp(w.z - pz + R);
            ctx.fill(ox + wx - 1, oy + wz - 1, ox + wx + 2, oy + wz + 2, 0xFF000000);
            ctx.fill(ox + wx, oy + wz, ox + wx + 1, oy + wz + 1, w.color);
        }
        for (PlayerEntity p : mc.world.getPlayers()) {
            if (p == mc.player) continue;
            int dx = p.getBlockX() - px + R, dz = p.getBlockZ() - pz + R;
            if (dx < 0 || dz < 0 || dx >= N || dz >= N) continue;
            ctx.fill(ox + dx - 1, oy + dz - 1, ox + dx + 1, oy + dz + 1, 0xFFFFFFFF);
        }
        // you: an arrow pointing where you look
        var m = ctx.getMatrices();
        m.pushMatrix();
        m.translate(ox + R + 0.5f, oy + R + 0.5f);
        m.rotate((float) Math.toRadians(mc.player.getYaw() + 180));
        ctx.fill(-1, -3, 1, 3, 0xFF000000);
        ctx.fill(-2, 0, 2, 2, 0xFF000000);
        ctx.fill(0, -3, 1, 2, Draw.accent);
        ctx.fill(-1, -2, 0, 1, Draw.accent);
        ctx.fill(-2, 0, -1, 2, Draw.accent);
        ctx.fill(1, -2, 2, 1, Draw.accent);
        m.popMatrix();
        ctx.drawTextWithShadow(mc.textRenderer, "N", ox + R - 2, oy + 1, Draw.text);
    }

    private static int clamp(int v) { return Math.max(1, Math.min(N - 2, v)); }
}
