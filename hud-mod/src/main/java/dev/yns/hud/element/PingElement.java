package dev.yns.hud.element;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.PlayerListEntry;

public class PingElement extends TextElement {
    public PingElement() { super("ping", "Ping", 4, 40, true); }

    @Override
    protected String[][] rows(MinecraftClient mc, boolean editing) {
        String ping = "-";
        if (mc.isInSingleplayer()) ping = "0 ms";
        else if (mc.getNetworkHandler() != null && mc.player != null) {
            PlayerListEntry entry = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
            if (entry != null) ping = entry.getLatency() + " ms";
        }
        return new String[][]{{"PING", ping}};
    }
}
