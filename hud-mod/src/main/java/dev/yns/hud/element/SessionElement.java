package dev.yns.hud.element;

import net.minecraft.client.MinecraftClient;

public class SessionElement extends TextElement {
    private Object world;
    private long start = System.currentTimeMillis();

    public SessionElement() { super("session", "Session Time", -5, 238, false); }

    @Override
    protected String[][] rows(MinecraftClient mc, boolean editing) {
        if (mc.world != world) { world = mc.world; start = System.currentTimeMillis(); }
        long s = (System.currentTimeMillis() - start) / 1000;
        String v = s >= 3600 ? String.format("%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60) : String.format("%d:%02d", s / 60, s % 60);
        return new String[][]{{"SESSION", v}};
    }
}
