package dev.yns.hud;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

/** List of waypoints: rename, show/hide, delete, or add one where you stand. */
public class WaypointsScreen extends Screen {
    private final Screen parent;
    private int page;
    private static final int PER_PAGE = 6;

    public WaypointsScreen(Screen parent) {
        super(Text.literal("Waypoints"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        HudConfig cfg = HudConfig.get();
        var list = cfg.waypoints;
        int x = width / 2 - 160, y = 40;
        int pages = Math.max(1, (list.size() + PER_PAGE - 1) / PER_PAGE);
        page = Math.min(page, pages - 1);
        for (int i = page * PER_PAGE; i < Math.min(list.size(), (page + 1) * PER_PAGE); i++) {
            HudConfig.Waypoint w = list.get(i);
            TextFieldWidget name = new TextFieldWidget(textRenderer, x, y, 110, 18, Text.literal("Name"));
            name.setText(w.name);
            name.setChangedListener(s -> { w.name = s; cfg.save(); });
            addDrawableChild(name);
            addDrawableChild(ButtonWidget.builder(Text.literal(w.x + " " + w.y + " " + w.z), b -> {})
                .dimensions(x + 114, y - 1, 100, 20).build()).active = false;
            addDrawableChild(ButtonWidget.builder(Text.literal(w.visible ? "Shown" : "Hidden"), b -> {
                w.visible = !w.visible; cfg.save(); b.setMessage(Text.literal(w.visible ? "Shown" : "Hidden"));
            }).dimensions(x + 218, y - 1, 50, 20).build());
            addDrawableChild(ButtonWidget.builder(Text.literal("Delete"), b -> {
                list.remove(w); cfg.save(); clearAndInit();
            }).dimensions(x + 272, y - 1, 48, 20).build());
            y += 24;
        }
        int by = 40 + PER_PAGE * 24 + 8;
        addDrawableChild(ButtonWidget.builder(Text.literal("+ Add where I'm standing"), b -> {
            if (dev.yns.hud.feature.Waypoints.INSTANCE != null) dev.yns.hud.feature.Waypoints.INSTANCE.addHere(client);
            page = Math.max(0, (cfg.waypoints.size() - 1) / PER_PAGE);
            clearAndInit();
        }).dimensions(x, by, 160, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("<"), b -> { page = Math.max(0, page - 1); clearAndInit(); })
            .dimensions(x + 164, by, 20, 20).build()).active = page > 0;
        addDrawableChild(ButtonWidget.builder(Text.literal(">"), b -> { page++; clearAndInit(); })
            .dimensions(x + 188, by, 20, 20).build()).active = page < pages - 1;
        addDrawableChild(ButtonWidget.builder(Text.literal("Done"), b -> close()).dimensions(x + 220, by, 100, 20).build());
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        super.render(ctx, mx, my, delta);
        ctx.drawCenteredTextWithShadow(textRenderer, "§lWaypoints", width / 2, 16, Draw.WHITE);
        if (HudConfig.get().waypoints.isEmpty()) {
            ctx.drawCenteredTextWithShadow(textRenderer, "No waypoints yet. Press B in game, or use the button below.", width / 2, 70, Draw.MUTED);
        }
    }

    @Override
    public void close() { client.setScreen(parent); }
}
