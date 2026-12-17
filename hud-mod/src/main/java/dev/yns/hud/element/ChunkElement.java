package dev.yns.hud.element;

import net.minecraft.client.MinecraftClient;

public class ChunkElement extends TextElement {
    public ChunkElement() { super("chunk", "Chunk", 4, 314, false); }

    @Override
    protected String[][] rows(MinecraftClient mc, boolean editing) {
        if (mc.player == null) return new String[][]{{"CHUNK", "-"}};
        var p = mc.player.getBlockPos();
        return new String[][]{{"CHUNK", (p.getX() >> 4) + ", " + (p.getZ() >> 4) + " §7(" + (p.getX() & 15) + ", " + (p.getZ() & 15) + ")"}};
    }
}
