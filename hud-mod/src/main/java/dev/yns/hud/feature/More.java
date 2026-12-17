package dev.yns.hud.feature;

import dev.yns.hud.HudConfig;
import dev.yns.hud.element.FeatureModule;
import dev.yns.hud.mixin.OverlayTextureAccessor;
import net.minecraft.client.MinecraftClient;

/** The rest of the YNS mods. Each is read by a small mixin. */
public final class More {
    private More() {}

    public static class TimeChanger extends FeatureModule {
        public static TimeChanger INSTANCE;
        private static final String[] MODES = {"Day", "Noon", "Sunset", "Night", "Midnight", "Sunrise"};
        private static final long[] TIMES = {1000, 6000, 12500, 14000, 18000, 23200};
        public TimeChanger() { super("timechanger", "Time Changer", "Pick the time of day you see", false); INSTANCE = this; }
        @Override public String[] modes() { return MODES; }
        public long time() { return TIMES[Math.floorMod(HudConfig.get().slot(this).mode, TIMES.length)]; }
    }

    public static class WeatherChanger extends FeatureModule {
        public static WeatherChanger INSTANCE;
        public WeatherChanger() { super("weatherchanger", "Clear Weather", "Never see rain or storms", false); INSTANCE = this; }
    }

    public static class NickHider extends FeatureModule {
        public static NickHider INSTANCE;
        private static final String[] MODES = {"You", "Player", "*****"};
        public NickHider() { super("nickhider", "Nick Hider", "Hide your name on screen", false); INSTANCE = this; }
        @Override public String[] modes() { return MODES; }

        public String apply(String text) {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (!on() || text == null || mc.getSession() == null) return text;
            String name = mc.getSession().getUsername();
            if (name == null || name.length() < 3 || !text.contains(name)) return text;
            return text.replace(name, MODES[Math.floorMod(HudConfig.get().slot(this).mode, MODES.length)]);
        }
    }

    /** Recolours the red flash when an entity is hit. */
    public static class HitColor extends FeatureModule {
        public static final int VANILLA = 0xB2FF0000;
        private int applied = VANILLA;
        public HitColor() { super("hitcolor", "Hit Colour", "Change the red hit flash", false); }
        @Override public boolean usesColor() { return true; }

        @Override
        public void tick(MinecraftClient mc) {
            int want = on() ? (0xB2000000 | (HudConfig.get().slot(this).textColor & 0xFFFFFF)) : VANILLA;
            if (want == applied) return;
            var tex = ((OverlayTextureAccessor) mc.gameRenderer.getOverlayTexture()).yns$texture();
            var img = tex.getImage();
            if (img == null) return;
            for (int y = 0; y < 8; y++) for (int x = 0; x < 16; x++) img.setColorArgb(x, y, want);
            tex.upload();
            applied = want;
        }
    }

    public static class BlockOutline extends FeatureModule {
        public static BlockOutline INSTANCE;
        public BlockOutline() { super("blockoutline", "Block Outline", "Colour & thickness of the box", false); INSTANCE = this; }
        @Override public boolean usesColor() { return true; }
        @Override public boolean usesSize() { return true; }
        public int color() { return 0xFF000000 | (HudConfig.get().slot(this).textColor & 0xFFFFFF); }
        public float width(float vanilla) { return Math.max(1f, vanilla * 2.5f * HudConfig.get().slot(this).scale); }
    }

    public static class Scoreboard extends FeatureModule {
        public static Scoreboard INSTANCE;
        private static final String[] MODES = {"Shown", "Hidden"};
        public Scoreboard() { super("scoreboard", "Scoreboard", "Resize or hide the sidebar", false); INSTANCE = this; }
        @Override public String[] modes() { return MODES; }
        @Override public boolean usesSize() { return true; }
        public boolean hidden() { return on() && HudConfig.get().slot(this).mode == 1; }
        public float scale() { return on() ? HudConfig.get().slot(this).scale : 1f; }
    }

    public static class BossBar extends FeatureModule {
        public static BossBar INSTANCE;
        private static final String[] MODES = {"Shown", "Hidden"};
        public BossBar() { super("bossbar", "Boss Bar", "Resize or hide boss bars", false); INSTANCE = this; }
        @Override public String[] modes() { return MODES; }
        @Override public boolean usesSize() { return true; }
        public boolean hidden() { return on() && HudConfig.get().slot(this).mode == 1; }
        public float scale() { return on() ? HudConfig.get().slot(this).scale : 1f; }
    }

    public static class HeldItem extends FeatureModule {
        public static HeldItem INSTANCE;
        public HeldItem() { super("helditem", "Held Item", "Make your held item smaller", false); INSTANCE = this; }
        @Override public boolean usesSize() { return true; }
        public float scale() { return on() ? Math.min(1f, HudConfig.get().slot(this).scale) : 1f; }
    }
}
