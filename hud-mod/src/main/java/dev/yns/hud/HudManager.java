package dev.yns.hud;

import dev.yns.hud.element.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

import java.util.List;

public final class HudManager {
    public static final List<HudElement> ELEMENTS = List.of(
        new FpsElement(),
        new CpsElement(),
        new PingElement(),
        new CoordsElement(),
        new SpeedElement(),
        new ClockElement(),
        new MemoryElement(),
        new ServerElement(),
        new KeystrokesElement(),
        new ArmorElement(),
        new PotionsElement(),
        new TeamElement(),
        new CompassElement(),
        new ReachElement(),
        new ComboElement(),
        new TargetElement(),
        new HealthElement(),
        new SaturationElement(),
        new ItemCounterElement(),
        new SprintElement(),
        new DayElement(),
        new SessionElement(),
        new WeatherElement(),
        new LightElement(),
        new ChunkElement(),
        new EntitiesElement(),
        new PackElement(),
        new DateElement(),
        new BlockInfoElement(),
        new StopwatchElement(),
        new CooldownsElement(),
        new dev.yns.hud.feature.Zoom(),
        new dev.yns.hud.feature.Freelook(),
        new dev.yns.hud.feature.Crosshair(),
        new dev.yns.hud.feature.Simple.Fullbright(),
        new dev.yns.hud.feature.Simple.ToggleSprint(),
        new dev.yns.hud.feature.Simple.ToggleSneak(),
        new dev.yns.hud.feature.Simple.NoHurtCam(),
        new MinimapElement(),
        new TntTimerElement(),
        new PotCounterElement(),
        new dev.yns.hud.feature.Waypoints(),
        new dev.yns.hud.feature.More.TimeChanger(),
        new dev.yns.hud.feature.More.WeatherChanger(),
        new dev.yns.hud.feature.More.NickHider(),
        new dev.yns.hud.feature.More.HitColor(),
        new dev.yns.hud.feature.More.BlockOutline(),
        new dev.yns.hud.feature.More.Scoreboard(),
        new dev.yns.hud.feature.More.BossBar(),
        new dev.yns.hud.feature.More.HeldItem()
    );

    /** Elements just switched on: moved to a free spot after their first draw (when their size is known). */
    public static final java.util.Set<HudElement> PENDING_PLACE = new java.util.HashSet<>();
    /** Test/showcase: draw HUDs with sample data, as in the editor. */
    public static boolean showcase;

    private HudManager() {}

    /** On-screen size of an element after its scale. */
    public static int w(HudConfig.Slot slot, HudElement e) { return Math.round(e.width * slot.scale); }
    public static int h(HudConfig.Slot slot, HudElement e) { return Math.round(e.height * slot.scale); }

    /** Screen-space x of an element, resolving right-edge anchoring. */
    public static int resolveX(HudConfig.Slot slot, HudElement e, int screenWidth) {
        int x = slot.x < 0 ? screenWidth + slot.x + 1 - w(slot, e) : slot.x;
        return Math.max(0, Math.min(x, screenWidth - w(slot, e)));
    }

    public static int resolveY(HudConfig.Slot slot, HudElement e, int screenHeight) {
        return Math.max(0, Math.min(slot.y, screenHeight - h(slot, e)));
    }

    /** Move a just-enabled element to the nearest free spot so it doesn't cover another HUD. */
    public static void placeFree(HudElement e, int sw, int sh) {
        HudConfig cfg = HudConfig.get();
        HudConfig.Slot s = cfg.slot(e);
        int w = w(s, e), h = h(s, e), x = resolveX(s, e, sw), y0 = resolveY(s, e, sh);
        if (!overlaps(e, x, y0, w, h, sw, sh)) return;
        for (int d = 2; d < sh; d += 2) {
            for (int y : new int[]{y0 + d, y0 - d}) {
                if (y < 0 || y + h > sh) continue;
                if (!overlaps(e, x, y, w, h, sw, sh)) { s.y = y; return; }
            }
        }
    }

    private static boolean overlaps(HudElement e, int x, int y, int w, int h, int sw, int sh) {
        HudConfig cfg = HudConfig.get();
        for (HudElement o : ELEMENTS) {
            HudConfig.Slot os = cfg.slot(o);
            if (o == e || !os.enabled || !o.isHud()) continue;
            int ox = resolveX(os, o, sw), oy = resolveY(os, o, sh);
            if (x < ox + w(os, o) + 2 && ox < x + w + 2 && y < oy + h(os, o) + 2 && oy < y + h + 2) return true;
        }
        return false;
    }

    /** Draw one element with its own scale and style. */
    public static void draw(DrawContext ctx, MinecraftClient mc, HudElement e, HudConfig.Slot slot, int x, int y, boolean editing) {
        Draw.style(slot);
        var m = ctx.getMatrices();
        m.pushMatrix();
        m.translate(x, y);
        m.scale(slot.scale, slot.scale);
        e.render(ctx, mc, 0, 0, editing);
        m.popMatrix();
        Draw.resetStyle();
    }

    public static void renderInGame(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        TeamClient.tick(mc);
        CombatTracker.tick(mc);
        for (HudElement e : ELEMENTS) if (e instanceof FeatureModule f) f.tick(mc);
        if (mc.options.hudHidden || mc.getDebugHud().shouldShowDebugHud()) return;
        if (mc.currentScreen instanceof HudEditScreen || mc.currentScreen instanceof YnsMenuScreen) return; // they draw them itself
        if (dev.yns.hud.feature.Waypoints.INSTANCE != null) dev.yns.hud.feature.Waypoints.INSTANCE.render(ctx, mc);
        renderAll(ctx, mc, showcase);
    }

    public static void renderAll(DrawContext ctx, MinecraftClient mc, boolean editing) {
        HudConfig cfg = HudConfig.get();
        int sw = ctx.getScaledWindowWidth(), sh = ctx.getScaledWindowHeight();
        for (HudElement e : ELEMENTS) {
            HudConfig.Slot slot = cfg.slot(e);
            if (!slot.enabled || !e.isHud()) continue;
            draw(ctx, mc, e, slot, resolveX(slot, e, sw), resolveY(slot, e, sh), editing);
            if (PENDING_PLACE.remove(e)) { placeFree(e, sw, sh); cfg.save(); }
        }
    }

    public static boolean onKey(int key, int action) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (action == 1 && key == HudConfig.get().menuKey && mc.currentScreen == null && mc.player != null) {
            mc.setScreen(new YnsMenuScreen());
            return true;
        }
        var sw = StopwatchElement.INSTANCE;
        if (action == 1 && sw != null && sw.on() && mc.currentScreen == null && key == sw.key()) sw.press();
        var wp = dev.yns.hud.feature.Waypoints.INSTANCE;
        if (action == 1 && wp != null && wp.on() && mc.currentScreen == null && key == wp.key()) wp.addHere(mc);
        return false;
    }
}
