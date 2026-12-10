package dev.yns.hud.element;

import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.BlockPos;

public class CoordsElement extends TextElement {
    public CoordsElement() { super("coords", "Coordinates", 4, 58, true); }

    @Override
    protected String[][] rows(MinecraftClient mc, boolean editing) {
        if (mc.player == null || mc.world == null) return new String[][]{{"XYZ", "-"}};
        BlockPos p = mc.player.getBlockPos();
        String facing = mc.player.getHorizontalFacing().asString();
        String biome = mc.world.getBiome(p).getKey()
            .map(k -> k.getValue().getPath().replace('_', ' '))
            .orElse("unknown");
        return new String[][]{
            {"X", String.valueOf(p.getX())},
            {"Y", String.valueOf(p.getY())},
            {"Z", String.valueOf(p.getZ())},
            {"DIR", Character.toUpperCase(facing.charAt(0)) + facing.substring(1)},
            {"BIOME", biome}
        };
    }
}
