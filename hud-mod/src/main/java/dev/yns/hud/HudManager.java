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
        new TeamElement()
    );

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
        if (mc.options.hudHidden || mc.getDebugHud().shouldShowDebugHud()) return;
        if (mc.currentScreen instanceof HudEditScreen || mc.currentScreen instanceof YnsMenuScreen) return; // they draw them itself
        renderAll(ctx, mc, false);
    }

    public static void renderAll(DrawContext ctx, MinecraftClient mc, boolean editing) {
        HudConfig cfg = HudConfig.get();
        int sw = ctx.getScaledWindowWidth(), sh = ctx.getScaledWindowHeight();
        for (HudElement e : ELEMENTS) {
            HudConfig.Slot slot = cfg.slot(e);
            if (!slot.enabled) continue;
            draw(ctx, mc, e, slot, resolveX(slot, e, sw), resolveY(slot, e, sh), editing);
        }
    }

    public static boolean onKey(int key, int action) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (action == 1 && key == HudConfig.get().menuKey && mc.currentScreen == null && mc.player != null) {
            mc.setScreen(new YnsMenuScreen());
            return true;
        }
        return false;
    }
}
