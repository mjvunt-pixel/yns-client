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
            // ---- batch 3: minimap, waypoints, time, nick hider, outline, scoreboard, boss bar, held item ----
            var srv = world.getServer();
            srv.runCommand("fill ~3 ~ ~-6 ~9 ~4 ~-2 minecraft:stone_bricks");
            srv.runCommand("fill ~-8 ~-1 ~2 ~-2 ~-1 ~8 minecraft:water");
            srv.runCommand("setblock ~ ~ ~4 minecraft:oak_log");
            srv.runCommand("give @a minecraft:diamond_sword");
            srv.runCommand("scoreboard objectives add yns dummy \"YNS Test\"");
            srv.runCommand("scoreboard objectives setdisplay sidebar yns");
            srv.runCommand("scoreboard players set Kills yns 12");
            srv.runCommand("bossbar add yns:test \"Ender Dragon\"");
            srv.runCommand("bossbar set yns:test players @a");
            srv.runCommand("time set noon");
            context.runOnClient(mc -> {
                for (var e : dev.yns.hud.HudManager.ELEMENTS) HudConfig.get().slot(e).enabled = false;
                HudConfig.get().slot(mod("minimap")).enabled = true;
                HudConfig.get().slot(mod("minimap")).scale = 1.5f;
                HudConfig.get().slot(mod("team")).enabled = true;
                HudConfig.get().slot(mod("waypoints")).enabled = true;
                mc.player.setPitch(35);
                mc.player.setYaw(0);
                dev.yns.hud.feature.Waypoints.INSTANCE.addHere(mc);
                var w = HudConfig.get().waypoints.get(HudConfig.get().waypoints.size() - 1);
                w.name = "Base"; w.z += 20; w.x += 3;
            });
            context.waitTicks(40);
            context.takeScreenshot("4a-minimap-waypoint-vanilla");
            context.runOnClient(mc -> {
                HudConfig.get().slot(mod("nickhider")).enabled = true;
                var t = HudConfig.get().slot(mod("timechanger")); t.enabled = true; t.mode = 2;
                var o = HudConfig.get().slot(mod("blockoutline")); o.enabled = true; o.textColor = 0xFF4FD8FF; o.scale = 2f;
                var b = HudConfig.get().slot(mod("bossbar")); b.enabled = true; b.scale = 0.6f;
                var sc = HudConfig.get().slot(mod("scoreboard")); sc.enabled = true; sc.scale = 0.7f;
                var h = HudConfig.get().slot(mod("helditem")); h.enabled = true; h.scale = 0.6f;
            });
            context.waitTicks(20);
            context.takeScreenshot("4b-mods-on");
            context.runOnClient(mc -> {
                String name = mc.getSession().getUsername();
                var t = net.minecraft.text.Text.literal("<" + name + "> hello");
                int on = mc.textRenderer.getWidth(t);
                HudConfig.get().slot(mod("nickhider")).enabled = false;
                int off = mc.textRenderer.getWidth(t);
                HudConfig.get().slot(mod("nickhider")).enabled = true;
                System.out.println("[YNS-TEST] nickhider name=" + name + " widthOff=" + off + " widthOn=" + on + (on != off ? " CHANGED" : " SAME"));
            });
            context.runOnClient(mc -> mc.setScreen(new dev.yns.hud.WaypointsScreen(null)));
            context.waitTicks(5);
            context.takeScreenshot("4c-waypoints-screen");
            srv.runCommand("bossbar remove yns:test");
            srv.runCommand("scoreboard objectives remove yns");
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
