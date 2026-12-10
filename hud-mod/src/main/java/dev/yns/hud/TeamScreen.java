package dev.yns.hud;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

public class TeamScreen extends Screen {
    private final Screen parent;
    private TextFieldWidget server, code;
    private ButtonWidget toggle;
    private int px, py;
    private static final int W = 240, H = 160;

    public TeamScreen(Screen parent) {
        super(Text.literal("Team settings"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        HudConfig cfg = HudConfig.get();
        px = (width - W) / 2;
        py = (height - H) / 2;

        server = new TextFieldWidget(textRenderer, px + 10, py + 38, W - 20, 18, Text.literal("Server"));
        server.setMaxLength(200);
        server.setText(cfg.teamServer);
        server.setPlaceholder(Text.literal("e.g. yns-team-server.onrender.com"));
        addDrawableChild(server);

        code = new TextFieldWidget(textRenderer, px + 10, py + 74, W - 20, 18, Text.literal("Team code"));
        code.setMaxLength(64);
        code.setText(cfg.teamCode);
        code.setPlaceholder(Text.literal("Same secret code for the whole team"));
        addDrawableChild(code);

        toggle = addDrawableChild(ButtonWidget.builder(toggleLabel(), b -> {
            cfg.teamEnabled = !cfg.teamEnabled;
            b.setMessage(toggleLabel());
            apply();
        }).dimensions(px + 10, py + 100, (W - 24) / 2, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Save"), b -> close())
            .dimensions(px + 14 + (W - 24) / 2, py + 100, (W - 24) / 2, 20).build());
    }

    private Text toggleLabel() {
        return Text.literal(HudConfig.get().teamEnabled ? "§aSharing: ON" : "§7Sharing: OFF");
    }

    private void apply() {
        HudConfig cfg = HudConfig.get();
        cfg.teamServer = server.getText().trim();
        cfg.teamCode = code.getText().trim();
        cfg.save();
        TeamClient.reconnect();
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0x88000000);
        Draw.panel(ctx, px, py, W, H);
        ctx.drawCenteredTextWithShadow(textRenderer, "§lTeam§r settings", width / 2, py + 8, Draw.WHITE);
        ctx.drawTextWithShadow(textRenderer, "Team server", px + 10, py + 27, Draw.PURPLE);
        ctx.drawTextWithShadow(textRenderer, "Team code", px + 10, py + 63, Draw.PURPLE);
        ctx.drawTextWithShadow(textRenderer, "Status: " + TeamClient.status(), px + 10, py + 128, Draw.MUTED);
        ctx.drawTextWithShadow(textRenderer, "Teammates need YNS Client + the same code.", px + 10, py + 142, Draw.MUTED);
    }

    @Override
    public void close() {
        apply();
        client.setScreen(parent);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
