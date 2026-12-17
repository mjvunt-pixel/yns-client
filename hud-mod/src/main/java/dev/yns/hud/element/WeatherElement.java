package dev.yns.hud.element;

import net.minecraft.client.MinecraftClient;

public class WeatherElement extends TextElement {
    public WeatherElement() { super("weather", "Weather", -5, 254, false); }

    @Override
    protected String[][] rows(MinecraftClient mc, boolean editing) {
        String w = "Clear";
        if (mc.world != null) w = mc.world.isThundering() ? "§eThunder" : mc.world.isRaining() ? "§bRain" : "Clear";
        return new String[][]{{"WEATHER", w}};
    }
}
