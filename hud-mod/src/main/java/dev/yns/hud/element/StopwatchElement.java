package dev.yns.hud.element;

import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;

/** Press the stopwatch key (Y) to start, again to stop. Starting again resets it. */
public class StopwatchElement extends TextElement {
    public static StopwatchElement INSTANCE;
    private long start, stoppedAt;
    private boolean running;

    public StopwatchElement() { super("stopwatch", "Stopwatch", -5, 318, false); INSTANCE = this; }

    @Override public int defaultKey() { return GLFW.GLFW_KEY_Y; }
    @Override public String description() { return "Press Y to start / stop"; }

    public void press() {
        if (running) { running = false; stoppedAt = System.currentTimeMillis(); }
        else { running = true; start = System.currentTimeMillis(); }
    }

    @Override
    protected String[][] rows(MinecraftClient mc, boolean editing) {
        long ms = running ? System.currentTimeMillis() - start : stoppedAt - start;
        if (start == 0) ms = 0;
        String v = String.format("%d:%02d.%02d", ms / 60000, ms / 1000 % 60, ms / 10 % 100);
        return new String[][]{{running ? "TIMER" : "TIMER §7(Y)", v}};
    }
}
