package dev.yns.hud.element;

import net.minecraft.client.MinecraftClient;

public class EntitiesElement extends TextElement {
    public EntitiesElement() { super("entities", "Entity Count", -5, 270, false); }

    @Override
    protected String[][] rows(MinecraftClient mc, boolean editing) {
        int n = mc.world == null ? 0 : mc.world.getRegularEntityCount();
        int players = mc.world == null ? 0 : mc.world.getPlayers().size();
        return new String[][]{{"ENTITIES", String.valueOf(n)}, {"PLAYERS", String.valueOf(players)}};
    }
}
