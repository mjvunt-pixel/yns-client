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
            context.runOnClient(mc -> mc.setScreen(new YnsMenuScreen()));
            context.waitTicks(2);

            context.getInput().pressKey(GLFW.GLFW_KEY_LEFT_SHIFT); // same key closes it
            context.waitForScreen(null);
            context.takeScreenshot("3-hud-menu-closed");
        }
    }
}
