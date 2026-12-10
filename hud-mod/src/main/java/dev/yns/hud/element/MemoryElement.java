package dev.yns.hud.element;

import net.minecraft.client.MinecraftClient;

public class MemoryElement extends TextElement {
    public MemoryElement() { super("memory", "Memory", -5, 22, false); }

    @Override
    protected String[][] rows(MinecraftClient mc, boolean editing) {
        Runtime rt = Runtime.getRuntime();
        long used = (rt.totalMemory() - rt.freeMemory()) / 1048576L;
        long max = rt.maxMemory() / 1048576L;
        return new String[][]{{"RAM", used + " / " + max + " MB"}};
    }
}
