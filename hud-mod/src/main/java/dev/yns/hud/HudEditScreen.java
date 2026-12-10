package dev.yns.hud;

import dev.yns.hud.element.HudElement;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class HudEditScreen extends Screen {
    private static final int BTN_W = 104, BTN_H = 20, GAP = 4, COLS = 2;

    private HudElement dragging;
    private int dragOffX, dragOffY;
    private boolean listeningForKey;
    private ButtonWidget keyButton;
    private int panelX, panelY, panelW, panelH;

    public HudEditScreen() {
        super(Text.literal("YNS HUD"));
    }

    @Override
    protected void init() {
        HudConfig cfg = HudConfig.get();
        int rows = (HudManager.ELEMENTS.size() + COLS - 1) / COLS;
        panelW = COLS * BTN_W + (COLS - 1) * GAP + 16;
        panelH = 30 + rows * (BTN_H + GAP) + 3 * (BTN_H + GAP) + 8;
        panelX = (width - panelW) / 2;
        panelY = (height - panelH) / 2;

        int y0 = panelY + 26;
        for (int i = 0; i < HudManager.ELEMENTS.size(); i++) {
            HudElement e = HudManager.ELEMENTS.get(i);
            int bx = panelX + 8 + (i % COLS) * (BTN_W + GAP);
            int by = y0 + (i / COLS) * (BTN_H + GAP);
            addDrawableChild(ButtonWidget.builder(label(e), b -> {
                HudConfig.Slot s = cfg.slot(e);
                s.enabled = !s.enabled;
                b.setMessage(label(e));
                cfg.save();
            }).dimensions(bx, by, BTN_W, BTN_H).build());
        }

        int by = y0 + rows * (BTN_H + GAP) + 4;
        keyButton = addDrawableChild(ButtonWidget.builder(keyLabel(), b -> {
            listeningForKey = true;
            b.setMessage(Text.literal("Press a key..."));
        }).dimensions(panelX + 8, by, BTN_W, BTN_H).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Reset layout"), b -> cfg.resetPositions())
            .dimensions(panelX + 8 + BTN_W + GAP, by, BTN_W, BTN_H).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Team settings..."), b -> client.setScreen(new TeamScreen(this)))
            .dimensions(panelX + 8, by + BTN_H + GAP, panelW - 16, BTN_H).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Done"), b -> close())
            .dimensions(panelX + 8, by + 2 * (BTN_H + GAP), panelW - 16, BTN_H).build());
    }

    private Text label(HudElement e) {
        boolean on = HudConfig.get().slot(e).enabled;
        return Text.literal((on ? "§a● " : "§8○ ") + "§f" + e.name);
    }

    private Text keyLabel() {
        return Text.literal("Menu: ").append(InputUtil.fromKeyCode(new KeyInput(HudConfig.get().menuKey, 0, 0)).getLocalizedText());
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0x55000000);
        Draw.panel(ctx, panelX, panelY, panelW, panelH);
        ctx.drawCenteredTextWithShadow(textRenderer, "§lYNS§r HUD", width / 2, panelY + 8, Draw.WHITE);
        ctx.drawCenteredTextWithShadow(textRenderer, "Click to toggle · drag HUDs to move them", width / 2, panelY + panelH + 6, Draw.MUTED);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        HudManager.renderAll(ctx, client, true);
        HudConfig cfg = HudConfig.get();
        for (HudElement e : HudManager.ELEMENTS) {
            HudConfig.Slot s = cfg.slot(e);
            if (!s.enabled) continue;
            int x = HudManager.resolveX(s, e, width), y = HudManager.resolveY(s, e, height);
            boolean hover = e == dragging || inside(e, s, mouseX, mouseY);
            ctx.drawStrokedRectangle(x - 1, y - 1, e.width + 2, e.height + 2, hover ? Draw.CYAN : 0x66FFFFFF);
        }
    }

    private boolean inside(HudElement e, HudConfig.Slot s, double mx, double my) {
        int x = HudManager.resolveX(s, e, width), y = HudManager.resolveY(s, e, height);
        return mx >= x && mx < x + e.width && my >= y && my < y + e.height;
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        if (click.button() == 0) {
            HudConfig cfg = HudConfig.get();
            for (int i = HudManager.ELEMENTS.size() - 1; i >= 0; i--) {
                HudElement e = HudManager.ELEMENTS.get(i);
                HudConfig.Slot s = cfg.slot(e);
                if (s.enabled && inside(e, s, mx, my)) {
                    dragging = e;
                    dragOffX = (int) mx - HudManager.resolveX(s, e, width);
                    dragOffY = (int) my - HudManager.resolveY(s, e, height);
                    return true;
                }
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double dx, double dy) {
        double mx = click.x(), my = click.y();
        if (dragging != null) {
            HudConfig.Slot s = HudConfig.get().slot(dragging);
            int x = Math.max(0, Math.min((int) mx - dragOffX, width - dragging.width));
            int y = Math.max(0, Math.min((int) my - dragOffY, height - dragging.height));
            // Keep elements in the right half anchored to the right edge so they survive window resizes.
            s.x = x + dragging.width / 2 > width / 2 ? x + dragging.width - width - 1 : x;
            s.y = y;
            return true;
        }
        return super.mouseDragged(click, dx, dy);
    }

    @Override
    public boolean mouseReleased(Click click) {
        if (dragging != null) {
            dragging = null;
            HudConfig.get().save();
            return true;
        }
        return super.mouseReleased(click);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        int keyCode = input.key();
        HudConfig cfg = HudConfig.get();
        if (listeningForKey) {
            listeningForKey = false;
            if (keyCode != GLFW.GLFW_KEY_ESCAPE) {
                cfg.menuKey = keyCode;
                cfg.save();
            }
            keyButton.setMessage(keyLabel());
            return true;
        }
        if (keyCode == cfg.menuKey) {
            close();
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public void close() {
        HudConfig.get().save();
        super.close();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
