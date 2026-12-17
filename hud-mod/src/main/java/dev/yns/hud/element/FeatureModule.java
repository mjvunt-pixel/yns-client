package dev.yns.hud.element;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

/** A mod that changes the game instead of drawing a HUD box (zoom, freelook, fullbright...). */
public abstract class FeatureModule extends HudElement {
    private final String desc;

    protected FeatureModule(String id, String name, String desc, boolean on) {
        super(id, name, 0, 0, on);
        this.desc = desc;
    }

    @Override public boolean isHud() { return false; }
    @Override public String description() { return desc; }

    /** Called every frame while in a world. */
    public void tick(MinecraftClient mc) {}

    @Override
    public void render(DrawContext ctx, MinecraftClient mc, int x, int y, boolean editing) {}
}
