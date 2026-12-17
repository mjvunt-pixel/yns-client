package dev.yns.hud.test;

import dev.yns.hud.HudConfig;
import dev.yns.hud.HudEditScreen;
import dev.yns.hud.YnsMenuScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import org.lwjgl.glfw.GLFW;

/** Starts real Minecraft, joins a world, presses Left Shift and checks the YNS HUD menu opens. */
public class YnsHudClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getClientWorld().waitForChunksRender();
            context.waitTicks(20);
            context.takeScreenshot("1-ingame-hud");

            if (HudConfig.get().menuKey != GLFW.GLFW_KEY_LEFT_SHIFT) throw new AssertionError("menu key is not Left Shift");
            context.getInput().pressKey(GLFW.GLFW_KEY_LEFT_SHIFT);
            context.waitForScreen(YnsMenuScreen.class);
            context.waitTicks(5);
            context.takeScreenshot("2-hud-menu-open");

            // open a module's settings with right-click on the first tile
            context.runOnClient(mc -> {
                YnsMenuScreen s = (YnsMenuScreen) mc.currentScreen;
                s.openFirstForTest();
            });
            context.waitTicks(3);
            context.takeScreenshot("2b-module-settings");
            context.runOnClient(mc -> ((YnsMenuScreen) mc.currentScreen).openFirstForTest());

            // layout editor
            context.runOnClient(mc -> mc.setScreen(new HudEditScreen(mc.currentScreen)));
            context.waitTicks(3);
            context.takeScreenshot("2c-layout-editor");
            // every HUD on at once, laid out in columns, with sample data
            context.runOnClient(mc -> {
                mc.getWindow().setWindowedSize(1600, 900);
                for (var e : dev.yns.hud.HudManager.ELEMENTS) HudConfig.get().slot(e).enabled = true;
                dev.yns.hud.HudManager.showcase = true;
                mc.setScreen(null);
            });
            context.waitTicks(10);
            context.runOnClient(mc -> {
                int sh = mc.getWindow().getScaledHeight();
                int x = 4, y = 4, colW = 0;
                for (var e : dev.yns.hud.HudManager.ELEMENTS) {
                    var sl = HudConfig.get().slot(e);
                    int w = dev.yns.hud.HudManager.w(sl, e), h = dev.yns.hud.HudManager.h(sl, e);
                    if (y + h > sh - 4) { x += colW + 6; y = 4; colW = 0; }
                    sl.x = x; sl.y = y;
                    y += h + 4;
                    colW = Math.max(colW, w);
                }
            });
            context.waitTicks(5);
            context.takeScreenshot("2d-all-huds");
            context.runOnClient(mc -> dev.yns.hud.HudManager.showcase = false);
            context.runOnClient(mc -> mc.setScreen(new YnsMenuScreen()));
            context.waitTicks(2);
            context.takeScreenshot("2e-menu-all-on");
            // armour settings, then each armour style
            context.runOnClient(mc -> {
                var armor = dev.yns.hud.HudManager.ELEMENTS.stream().filter(e -> e.id.equals("armor")).findFirst().get();
                ((YnsMenuScreen) mc.currentScreen).openForTest(armor);
            });
            context.waitTicks(3);
            context.takeScreenshot("2f-armor-settings");
            for (int m = 0; m < 5; m++) {
                final int mode = m;
                context.runOnClient(mc -> {
                    var armor = dev.yns.hud.HudManager.ELEMENTS.stream().filter(e -> e.id.equals("armor")).findFirst().get();
                    HudConfig.get().slot(armor).mode = mode;
                });
                context.waitTicks(2);
                context.takeScreenshot("2g-armor-style-" + m);
            }
            context.runOnClient(mc -> mc.setScreen(new net.minecraft.client.gui.screen.GameMenuScreen(true)));
            context.waitTicks(5);
            context.takeScreenshot("2h-pause-menu");
            context.runOnClient(mc -> mc.setScreen(new YnsMenuScreen()));
            context.waitTicks(2);

            context.getInput().pressKey(GLFW.GLFW_KEY_LEFT_SHIFT); // same key closes it
            context.waitForScreen(null);
            context.takeScreenshot("3-hud-menu-closed");
        }
    }
}
