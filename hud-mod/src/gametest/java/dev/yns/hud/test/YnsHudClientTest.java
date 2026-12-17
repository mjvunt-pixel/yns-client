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

            if (HudConfig.get().menuKey != GLFW.GLFW_KEY_RIGHT_SHIFT) throw new AssertionError("menu key is not Right Shift");
            context.getInput().pressKey(GLFW.GLFW_KEY_RIGHT_SHIFT);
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
            // ---- mods ----
            context.runOnClient(mc -> {
                ((YnsMenuScreen) mc.currentScreen).openForTest(null);
                ((YnsMenuScreen) mc.currentScreen).tabForTest(2);
            });
            context.waitTicks(3);
            context.takeScreenshot("2i-mods-tab");
            context.runOnClient(mc -> {
                ((YnsMenuScreen) mc.currentScreen).openForTest(mod("zoom"));
            });
            context.waitTicks(3);
            context.takeScreenshot("2j-zoom-settings");
            context.runOnClient(mc -> {
                for (var e : dev.yns.hud.HudManager.ELEMENTS) HudConfig.get().slot(e).enabled = false;
                mc.setScreen(null);
            });
            world.getServer().runCommand("time set midnight");
            world.getServer().runCommand("weather clear");
            context.waitTicks(20);
            context.takeScreenshot("3a-night-normal");
            context.runOnClient(mc -> HudConfig.get().slot(mod("fullbright")).enabled = true);
            context.waitTicks(10);
            context.takeScreenshot("3b-night-fullbright");
            world.getServer().runCommand("time set noon");
            context.runOnClient(mc -> {
                var s = HudConfig.get().slot(mod("crosshair"));
                s.enabled = true; s.mode = 4; s.scale = 1.5f; s.textColor = 0xFF4FD8FF;
                HudConfig.get().slot(mod("zoom")).enabled = true;
            });
            context.waitTicks(10);
            context.takeScreenshot("3c-crosshair");
            context.getInput().holdKey(GLFW.GLFW_KEY_C);
            context.waitTicks(20);
            context.takeScreenshot("3d-zoom");
            context.getInput().releaseKey(GLFW.GLFW_KEY_C);
            context.waitTicks(20);
            context.runOnClient(mc -> HudConfig.get().slot(mod("freelook")).enabled = true);
            context.getInput().holdKey(GLFW.GLFW_KEY_LEFT_ALT);
            context.waitTicks(5);
            context.getInput().moveCursor(600, 0);
            context.waitTicks(10);
            context.takeScreenshot("3e-freelook");
            float yawDuring = context.computeOnClient(mc -> mc.player.getYaw());
            context.getInput().releaseKey(GLFW.GLFW_KEY_LEFT_ALT);
            context.waitTicks(5);
            boolean firstPerson = context.computeOnClient(mc -> mc.options.getPerspective().isFirstPerson());
            System.out.println("[YNS-TEST] freelook: player yaw during=" + yawDuring + " firstPersonAfter=" + firstPerson);
            context.runOnClient(mc -> {
                for (var e : dev.yns.hud.HudManager.ELEMENTS) HudConfig.get().slot(e).enabled = e.enabledByDefault;
                mc.setScreen(new net.minecraft.client.gui.screen.GameMenuScreen(true));
            });
            context.waitTicks(5);
            context.takeScreenshot("2h-pause-menu");
            context.runOnClient(mc -> mc.setScreen(new YnsMenuScreen()));
            context.waitTicks(2);

            context.getInput().pressKey(GLFW.GLFW_KEY_RIGHT_SHIFT); // same key closes it
            context.waitForScreen(null);
            context.takeScreenshot("3-hud-menu-closed");
        }
    }

    private static dev.yns.hud.element.HudElement mod(String id) {
        return dev.yns.hud.HudManager.ELEMENTS.stream().filter(e -> e.id.equals(id)).findFirst().orElseThrow();
    }
}
