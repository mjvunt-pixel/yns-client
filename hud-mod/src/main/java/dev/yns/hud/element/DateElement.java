package dev.yns.hud.element;

import net.minecraft.client.MinecraftClient;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public class DateElement extends TextElement {
    private static final DateTimeFormatter F = DateTimeFormatter.ofPattern("EEE d MMM yyyy");

    public DateElement() { super("date", "Date", -5, 286, false); }

    @Override
    protected String[][] rows(MinecraftClient mc, boolean editing) {
        return new String[][]{{"DATE", LocalDate.now().format(F)}};
    }
}
