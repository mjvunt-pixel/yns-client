package dev.yns.hud.element;

import net.minecraft.client.MinecraftClient;

public class SprintElement extends TextElement {
    public SprintElement() { super("sprint", "Sprint Status", 4, 282, false); }

    @Override
    protected String[][] rows(MinecraftClient mc, boolean editing) {
        String s = "Walking";
        if (mc.player != null) {
            if (mc.player.isSneaking()) s = "Sneaking";
            else if (mc.player.isSprinting()) s = "Sprinting";
            else if (mc.player.getAbilities().flying) s = "Flying";
        }
        return new String[][]{{"MOVE", s}};
    }
}
