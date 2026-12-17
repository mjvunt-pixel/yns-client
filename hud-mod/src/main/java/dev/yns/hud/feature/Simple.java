package dev.yns.hud.feature;

import dev.yns.hud.element.FeatureModule;
import net.minecraft.client.MinecraftClient;

/** Small on/off mods. */
public final class Simple {
    private Simple() {}

    public static class Fullbright extends FeatureModule {
        public static Fullbright INSTANCE;
        public Fullbright() { super("fullbright", "Fullbright", "See clearly in the dark", false); INSTANCE = this; }
    }

    public static class NoHurtCam extends FeatureModule {
        public static NoHurtCam INSTANCE;
        public NoHurtCam() { super("nohurtcam", "No Hurt Cam", "No screen shake when hit", false); INSTANCE = this; }
    }

    /** Uses the game's own toggle option so it behaves exactly like vanilla toggle sprint. */
    public static class ToggleSprint extends FeatureModule {
        private Boolean last;
        public ToggleSprint() { super("togglesprint", "Toggle Sprint", "Press sprint once, keep sprinting", false); }
        @Override public void tick(MinecraftClient mc) {
            boolean on = on();
            if (last == null || last != on) { mc.options.getSprintToggled().setValue(on); last = on; }
        }
    }

    public static class ToggleSneak extends FeatureModule {
        private Boolean last;
        public ToggleSneak() { super("togglesneak", "Toggle Sneak", "Press sneak once, keep sneaking", false); }
        @Override public void tick(MinecraftClient mc) {
            boolean on = on();
            if (last == null || last != on) { mc.options.getSneakToggled().setValue(on); last = on; }
        }
    }
}
