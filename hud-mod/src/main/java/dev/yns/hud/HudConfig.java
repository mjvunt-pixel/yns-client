package dev.yns.hud;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.yns.hud.element.HudElement;
import net.fabricmc.loader.api.FabricLoader;
import org.lwjgl.glfw.GLFW;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

public class HudConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("yns-hud.json");
    private static HudConfig instance;

    public int menuKey = GLFW.GLFW_KEY_RIGHT_SHIFT;
    public int configVersion = 2;
    public Map<String, Slot> elements = new LinkedHashMap<>();
    public boolean teamEnabled = false;
    public String teamServer = "";
    public String teamCode = "";
    public java.util.List<Waypoint> waypoints = new java.util.ArrayList<>();

    public static class Waypoint {
        public String name;
        public int x, y, z;
        public String dim;
        public int color;
        public boolean visible = true;
    }

    public static class Slot {
        public boolean enabled;
        public int x, y;      // x < 0 means "anchored to the right edge"
        public float scale = 1f;
        public boolean background = true;
        public int textColor = 0xFFFFFFFF;
        public int accent = 0xFFA77BFF;
        public int mode = 0;          // element-specific style choice
        public int key = -1;          // feature keybind, -1 = default
    }

    public static HudConfig get() {
        if (instance == null) {
            try {
                instance = Files.exists(FILE) ? GSON.fromJson(Files.readString(FILE), HudConfig.class) : null;
            } catch (Exception e) {
                instance = null;
            }
            if (instance == null) instance = new HudConfig();
            if (instance.elements == null) instance.elements = new LinkedHashMap<>();
            if (instance.teamServer == null) instance.teamServer = "";
            if (instance.teamCode == null) instance.teamCode = "";
            if (instance.waypoints == null) instance.waypoints = new java.util.ArrayList<>();
            if (instance.configVersion < 2) {          // menu key moved from Left Shift to Right Shift
                if (instance.menuKey == GLFW.GLFW_KEY_LEFT_SHIFT) instance.menuKey = GLFW.GLFW_KEY_RIGHT_SHIFT;
                instance.configVersion = 2;
                instance.save();
            }
        }
        return instance;
    }

    public Slot slot(HudElement e) {
        return elements.computeIfAbsent(e.id, id -> {
            Slot s = new Slot();
            s.enabled = e.enabledByDefault;
            s.x = e.defaultX;
            s.y = e.defaultY;
            return s;
        });
    }

    public void resetSlot(HudElement e) {
        boolean on = slot(e).enabled;
        elements.remove(e.id);
        slot(e).enabled = on;
        save();
    }

    public void resetPositions() {
        elements.clear();
        save();
    }

    public void save() {
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, GSON.toJson(this));
        } catch (Exception ignored) {}
    }
}
