package dev.yns.hud.feature;

import dev.yns.hud.element.FeatureModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

/** Hold the freelook key (Left Alt) to look around your player without turning. */
public class Freelook extends FeatureModule {
    public static boolean active;
    public static float yaw, pitch;
    private Perspective before;

    public Freelook() { super("freelook", "Freelook", "Hold Left Alt to look around", false); }

    @Override public int defaultKey() { return GLFW.GLFW_KEY_LEFT_ALT; }

    @Override
    public void tick(MinecraftClient mc) {
        boolean down = on() && mc.player != null && mc.currentScreen == null && key() != -1
            && InputUtil.isKeyPressed(mc.getWindow(), key());
        if (down && !active) {
            active = true;
            yaw = mc.player.getYaw();
            pitch = mc.player.getPitch();
            before = mc.options.getPerspective();
            if (before.isFirstPerson()) mc.options.setPerspective(Perspective.THIRD_PERSON_BACK);
        } else if (!down && active) {
            active = false;
            if (before != null) mc.options.setPerspective(before);
        }
    }

    /** Mouse movement while freelooking turns the camera only. */
    public static void turn(double dx, double dy) {
        yaw += (float) dx * 0.15f;
        pitch = MathHelper.clamp(pitch + (float) dy * 0.15f, -90f, 90f);
    }
}
