package dev.yns.hud.element;

import net.minecraft.client.MinecraftClient;

public class DayElement extends TextElement {
    public DayElement() { super("day", "Day Counter", -5, 222, false); }

    @Override
    protected String[][] rows(MinecraftClient mc, boolean editing) {
        long t = mc.world == null ? 0 : mc.world.getTimeOfDay();
        long tod = t % 24000;
        String phase = tod < 12000 ? "day" : tod < 13800 ? "sunset" : tod < 22200 ? "night" : "sunrise";
        return new String[][]{{"DAY", (t / 24000 + 1) + " §7(" + phase + ")"}};
    }
}
