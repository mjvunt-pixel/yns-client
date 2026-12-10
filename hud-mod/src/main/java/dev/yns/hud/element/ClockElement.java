package dev.yns.hud.element;

import net.minecraft.client.MinecraftClient;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public class ClockElement extends TextElement {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("h:mm a");

    public ClockElement() { super("clock", "Clock", -5, 4, false); }

    @Override
    protected String[][] rows(MinecraftClient mc, boolean editing) {
        return new String[][]{{"TIME", LocalTime.now().format(FMT)}};
    }
}
