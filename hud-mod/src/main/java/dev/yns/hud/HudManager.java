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

    /** Screen-space x of an element, resolving right-edge anchoring. */
    public static int resolveX(HudConfig.Slot slot, HudElement e, int screenWidth) {
        int x = slot.x < 0 ? screenWidth + slot.x + 1 - e.width : slot.x;
        return Math.max(0, Math.min(x, screenWidth - e.width));
    }

    public static int resolveY(HudConfig.Slot slot, HudElement e, int screenHeight) {
        return Math.max(0, Math.min(slot.y, screenHeight - e.height));
    }

    public static void renderInGame(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        TeamClient.tick(mc);
        if (mc.options.hudHidden || mc.getDebugHud().shouldShowDebugHud()) return;
        if (mc.currentScreen instanceof HudEditScreen) return; // the editor draws them itself
        renderAll(ctx, mc, false);
    }

    public static void renderAll(DrawContext ctx, MinecraftClient mc, boolean editing) {
        HudConfig cfg = HudConfig.get();
        int sw = ctx.getScaledWindowWidth(), sh = ctx.getScaledWindowHeight();
        for (HudElement e : ELEMENTS) {
            HudConfig.Slot slot = cfg.slot(e);
            if (!slot.enabled) continue;
            e.render(ctx, mc, resolveX(slot, e, sw), resolveY(slot, e, sh), editing);
        }
    }

    public static void onKey(int key, int action) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (action == 1 && key == HudConfig.get().menuKey && mc.currentScreen == null && mc.player != null) {
            mc.setScreen(new HudEditScreen());
        }
    }
}
