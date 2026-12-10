package dev.yns.hud.element;

import net.minecraft.client.MinecraftClient;

public class ServerElement extends TextElement {
    public ServerElement() { super("server", "Server", -5, 40, false); }

    @Override
    protected String[][] rows(MinecraftClient mc, boolean editing) {
        String ip = mc.isInSingleplayer() ? "Singleplayer"
            : mc.getCurrentServerEntry() != null ? mc.getCurrentServerEntry().address : "-";
        return new String[][]{{"SERVER", ip}};
    }
}
