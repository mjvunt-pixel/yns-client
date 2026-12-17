package dev.yns.hud.feature;

import dev.yns.hud.element.FeatureModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

/** Hold the zoom key (C) to zoom in smoothly. Scroll while zooming to zoom further. */
public class Zoom extends FeatureModule {
    private static final String[] MODES = {"4x", "2x", "8x"};
    private static final float[] FACTORS = {4f, 2f, 8f};
    public static Zoom INSTANCE;
    private float current = 1f, extra = 1f;
    public boolean held;

    public Zoom() { super("zoom", "Zoom", "Hold a key to zoom in", true); INSTANCE = this; }

    @Override public int defaultKey() { return GLFW.GLFW_KEY_C; }
    @Override public String[] modes() { return MODES; }

    @Override
    public void tick(MinecraftClient mc) {
        boolean was = held;
        held = on() && mc.currentScreen == null && key() != -1 && InputUtil.isKeyPressed(mc.getWindow(), key());
        if (!held) extra = 1f;
        if (held != was && mc.options.smoothCameraEnabled != held) mc.options.smoothCameraEnabled = held;
    }

    /** Scroll while zooming: returns true if the scroll was used. */
    public boolean scroll(double amount) {
        if (!held) return false;
        extra = Math.max(0.5f, Math.min(4f, extra * (amount > 0 ? 1.25f : 0.8f)));
        return true;
    }

    public float apply(float fov) {
        float target = held ? FACTORS[Math.floorMod(dev.yns.hud.HudConfig.get().slot(this).mode, 3)] * extra : 1f;
        current += (target - current) * 0.25f;
        if (Math.abs(current - target) < 0.01f) current = target;
        return fov / current;
    }
}
