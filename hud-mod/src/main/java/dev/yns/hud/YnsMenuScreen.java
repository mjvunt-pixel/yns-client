package dev.yns.hud;

import dev.yns.hud.element.HudElement;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** The YNS mod menu: a grid of module tiles, per-module settings, and a link to the layout editor. */
public class YnsMenuScreen extends Screen {
    private static final int TILE_W = 112, TILE_H = 52, GAP = 6, HEADER = 30, FOOTER = 24;
    private static final int TILE = 0xE0161622, TILE_HOVER = 0xF0222232, LINE = 0x33FFFFFF;
    private static final int GREEN = 0xFF3DDC84, OFF = 0xFF4A4A5A;
    private static final int[] SWATCHES = {
        0xFFFFFFFF, 0xFFA77BFF, 0xFF4FD8FF, 0xFF3DDC84, 0xFFFFD166, 0xFFFF6B6B, 0xFFFF7AC6, 0xFF9AA0B4
    };
    private static final Map<String, String> DESC = Map.ofEntries(
        Map.entry("fps", "Frames per second"),
        Map.entry("cps", "Clicks per second"),
        Map.entry("ping", "Server latency"),
        Map.entry("coords", "XYZ, facing & biome"),
        Map.entry("speed", "Movement speed"),
        Map.entry("clock", "Real-world time"),
        Map.entry("memory", "RAM usage"),
        Map.entry("server", "Server address"),
        Map.entry("keystrokes", "WASD, mouse & jump"),
        Map.entry("armor", "Armour, 5 styles"),
        Map.entry("potions", "Effects & time left"),
        Map.entry("team", "Teammates' positions"),
        Map.entry("compass", "Heading strip & angle"),
        Map.entry("reach", "Distance of your last hit"),
        Map.entry("combo", "Hits in a row"),
        Map.entry("target", "Who you're fighting"),
        Map.entry("health", "HP & absorption"),
        Map.entry("saturation", "Food & saturation"),
        Map.entry("items", "Totems, gapples, pearls"),
        Map.entry("sprint", "Sprinting / sneaking"),
        Map.entry("day", "In-game day & phase"),
        Map.entry("session", "Time on this world"),
        Map.entry("weather", "Clear, rain, thunder"),
        Map.entry("light", "Block light level"),
        Map.entry("chunk", "Chunk you're in"),
        Map.entry("entities", "Entities & players near"),
        Map.entry("pack", "Your resource pack"),
        Map.entry("date", "Today's date")
    );

    private HudElement selected;          // non-null = settings page for this module
    private boolean draggingScale, listeningForKey, listeningForModuleKey;
    private int tab;   // 0 all, 1 HUD, 2 mods
    private double scroll;
    private String query = "";
    private TextFieldWidget search;
    private int px, py, pw, ph;

    public YnsMenuScreen() { super(Text.literal("YNS Client")); }

    public YnsMenuScreen(HudElement open) {
        this();
        selected = open;
    }

    @Override
    protected void init() {
        pw = Math.min(400, width - 20);
        ph = Math.min(250, height - 20);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        search = new TextFieldWidget(textRenderer, px + pw - 172, py + 10, 78, 12, Text.literal("Search"));
        search.setDrawsBackground(false);
        search.setPlaceholder(Text.literal("§8Search..."));
        search.setText(query);
        search.setChangedListener(s -> { query = s; scroll = 0; });
        search.visible = selected == null;
        addDrawableChild(search);
    }

    // ---------- drawing ----------

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        HudManager.renderAll(ctx, client, true);
        ctx.fill(0, 0, width, height, 0x99000008);
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        // panel
        ctx.fill(px, py, px + pw, py + ph, 0xF00B0B12);
        ctx.fillGradient(px, py, px + pw, py + 1, Draw.PURPLE, Draw.CYAN);
        Draw.outline(ctx, px, py, pw, ph, LINE);

        // header
        ctx.drawTextWithShadow(textRenderer, "§lYNS", px + 10, py + 11, Draw.PURPLE);
        ctx.drawTextWithShadow(textRenderer, "CLIENT", px + 10 + textRenderer.getWidth("§lYNS") + 4, py + 11, Draw.CYAN);
        pill(ctx, mx, my, "Team", px + 92, py + 8);
        pill(ctx, mx, my, "Waypoints", px + 92 + textRenderer.getWidth("Team") + 16, py + 8);
        if (selected == null) {
            Draw.rect(ctx, px + pw - 176, py + 7, 86, 16, 0xFF15151F);
            Draw.outline(ctx, px + pw - 176, py + 7, 86, 16, search.isFocused() ? Draw.CYAN : LINE);
        }
        pill(ctx, mx, my, "Edit Layout", px + pw - 86, py + 8);
        boolean xh = Draw.in(mx, my, px + pw - 18, py + 8, 12, 14);
        ctx.drawTextWithShadow(textRenderer, "✕", px + pw - 15, py + 11, xh ? 0xFFFF6B6B : Draw.MUTED);
        ctx.drawHorizontalLine(px + 1, px + pw - 2, py + HEADER, LINE);

        if (selected == null) renderGrid(ctx, mx, my);
        else renderSettings(ctx, mx, my);

        // footer
        int fy = py + ph - FOOTER;
        ctx.drawHorizontalLine(px + 1, px + pw - 2, fy, LINE);
        String key = listeningForKey ? "§bPress a key..." : "Menu key: §f" + keyName();
        boolean kh = Draw.in(mx, my, px + 10, fy + 6, textRenderer.getWidth(key) + 8, 14);
        ctx.drawTextWithShadow(textRenderer, key, px + 10, fy + 8, kh ? Draw.CYAN : Draw.MUTED);
        if (selected == null) {
            String[] tabs = {"All", "HUD", "Mods"};
            int tx = px + pw / 2 - 52;
            for (int i = 0; i < 3; i++) {
                int w = textRenderer.getWidth(tabs[i]) + 12;
                boolean th = Draw.in(mx, my, tx, fy + 5, w, 14);
                Draw.rect(ctx, tx, fy + 5, w, 14, tab == i ? 0xFF3A2C66 : th ? 0xFF2A2340 : 0xFF1A1726);
                Draw.outline(ctx, tx, fy + 5, w, 14, tab == i ? Draw.PURPLE : LINE);
                ctx.drawTextWithShadow(textRenderer, tabs[i], tx + 6, fy + 8, Draw.WHITE);
                tx += w + 4;
            }
        }
        long on = HudManager.ELEMENTS.stream().filter(e -> HudConfig.get().slot(e).enabled).count();
        String count = on + "/" + HudManager.ELEMENTS.size() + " enabled";
        ctx.drawTextWithShadow(textRenderer, count, px + pw - 10 - textRenderer.getWidth(count), fy + 8, Draw.MUTED);

        super.render(ctx, mx, my, delta);
    }

    private void pill(DrawContext ctx, int mx, int my, String label, int x, int y) {
        int w = textRenderer.getWidth(label) + 12;
        boolean hover = Draw.in(mx, my, x, y, w, 14);
        Draw.rect(ctx, x, y, w, 14, hover ? 0xFF2A2340 : 0xFF1A1726);
        Draw.outline(ctx, x, y, w, 14, hover ? Draw.PURPLE : LINE);
        ctx.drawTextWithShadow(textRenderer, label, x + 6, y + 3, Draw.WHITE);
    }

    private List<HudElement> visible() {
        String q = query.trim().toLowerCase();
        List<HudElement> list = new ArrayList<>();
        for (HudElement e : HudManager.ELEMENTS) {
            if (tab == 1 && !e.isHud() || tab == 2 && e.isHud()) continue;
            if (q.isEmpty() || e.name.toLowerCase().contains(q) || desc(e).toLowerCase().contains(q)) list.add(e);
        }
        return list;
    }

    private static String desc(HudElement e) { return DESC.getOrDefault(e.id, e.description()); }

    private int cols() { return Math.max(1, (pw - 20 + GAP) / (TILE_W + GAP)); }

    private int gridX() { return px + (pw - (cols() * (TILE_W + GAP) - GAP)) / 2; }

    private int bodyTop() { return py + HEADER + 8; }

    private int bodyBottom() { return py + ph - FOOTER - 4; }

    private int maxScroll() {
        int rows = (visible().size() + cols() - 1) / cols();
        return Math.max(0, rows * (TILE_H + GAP) - GAP - (bodyBottom() - bodyTop()));
    }

    private void renderGrid(DrawContext ctx, int mx, int my) {
        List<HudElement> list = visible();
        int cols = cols(), gx = gridX(), top = bodyTop();
        ctx.enableScissor(px + 1, top - 2, px + pw - 1, bodyBottom());
        for (int i = 0; i < list.size(); i++) {
            HudElement e = list.get(i);
            int x = gx + (i % cols) * (TILE_W + GAP);
            int y = top + (i / cols) * (TILE_H + GAP) - (int) scroll;
            boolean on = HudConfig.get().slot(e).enabled;
            boolean hover = Draw.in(mx, my, x, y, TILE_W, TILE_H) && my < bodyBottom();
            Draw.rect(ctx, x, y, TILE_W, TILE_H, hover ? TILE_HOVER : TILE);
            if (on) ctx.fillGradient(x, y, x + 2, y + TILE_H, Draw.PURPLE, Draw.CYAN);
            else Draw.rect(ctx, x, y, 2, TILE_H, OFF);
            Draw.outline(ctx, x, y, TILE_W, TILE_H, hover ? 0x66A77BFF : LINE);
            ctx.drawTextWithShadow(textRenderer, "§l" + e.name, x + 8, y + 7, Draw.WHITE);
            ctx.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(desc(e), TILE_W - 14), x + 8, y + 19, Draw.MUTED);
            toggle(ctx, x + 8, y + TILE_H - 15, on);
            ctx.drawTextWithShadow(textRenderer, on ? "ON" : "OFF", x + 34, y + TILE_H - 14, on ? GREEN : Draw.MUTED);
            boolean gh = Draw.in(mx, my, x + TILE_W - 20, y + TILE_H - 18, 16, 16);
            ctx.drawTextWithShadow(textRenderer, "⚙", x + TILE_W - 16, y + TILE_H - 14, gh ? Draw.CYAN : Draw.MUTED);
        }
        if (list.isEmpty()) {
            ctx.drawCenteredTextWithShadow(textRenderer, "No mods match \"" + query + "\"", px + pw / 2, top + 30, Draw.MUTED);
        }
        ctx.disableScissor();
    }

    private void toggle(DrawContext ctx, int x, int y, boolean on) {
        Draw.rect(ctx, x, y, 22, 10, on ? GREEN : OFF);
        Draw.rect(ctx, on ? x + 13 : x + 1, y + 1, 8, 8, 0xFFFFFFFF);
    }

    // settings page layout
    private enum Row { ENABLED, KEY, SIZE, BACKGROUND, TEXT, ACCENT, STYLE, RESET }

    private List<Row> rows(HudElement e) {
        List<Row> r = new ArrayList<>();
        r.add(Row.ENABLED);
        if (e.defaultKey() != -1) r.add(Row.KEY);
        if (e.usesSize()) r.add(Row.SIZE);
        if (e.isHud()) r.add(Row.BACKGROUND);
        if (e.usesColor()) r.add(Row.TEXT);
        if (e.isHud()) r.add(Row.ACCENT);
        if (e.modes() != null) r.add(Row.STYLE);
        r.add(Row.RESET);
        return r;
    }

    private int sx() { return px + 16; }
    private int rowY(int row) { return bodyTop() + 20 + row * 20; }
    private static final int TRACK_W = 120;

    private void renderSettings(DrawContext ctx, int mx, int my) {
        HudConfig.Slot s = HudConfig.get().slot(selected);
        boolean bh = Draw.in(mx, my, sx() - 4, bodyTop() - 2, 50, 14);
        ctx.drawTextWithShadow(textRenderer, "‹ Back", sx(), bodyTop() + 1, bh ? Draw.CYAN : Draw.MUTED);
        ctx.drawTextWithShadow(textRenderer, "§l" + selected.name, sx() + 50, bodyTop() + 1, Draw.WHITE);
        ctx.drawTextWithShadow(textRenderer, desc(selected), sx() + 56 + textRenderer.getWidth("§l" + selected.name), bodyTop() + 1, Draw.MUTED);

        int lx = sx(), cx = sx() + 90;
        List<Row> rows = rows(selected);
        for (int i = 0; i < rows.size(); i++) {
            int y = rowY(i);
            switch (rows.get(i)) {
                case ENABLED -> { label(ctx, "Enabled", lx, y); toggle(ctx, cx, y, s.enabled); }
                case KEY -> {
                    label(ctx, "Key", lx, y);
                    String k = listeningForModuleKey ? "Press a key..." : keyName(selected.key());
                    button(ctx, mx, my, cx, y - 2, 90, k);
                }
                case SIZE -> {
                    label(ctx, "Size", lx, y);
                    Draw.rect(ctx, cx, y + 4, TRACK_W, 2, OFF);
                    float t = (s.scale - 0.5f) / 1.5f;
                    ctx.fillGradient(cx, y + 4, cx + (int) (TRACK_W * t), y + 6, Draw.PURPLE, Draw.CYAN);
                    Draw.rect(ctx, cx + (int) (TRACK_W * t) - 3, y, 6, 10, 0xFFFFFFFF);
                    ctx.drawTextWithShadow(textRenderer, Math.round(s.scale * 100) + "%", cx + TRACK_W + 8, y + 1, Draw.MUTED);
                }
                case BACKGROUND -> { label(ctx, "Background", lx, y); toggle(ctx, cx, y, s.background); }
                case TEXT -> { label(ctx, selected.isHud() ? "Text colour" : "Colour", lx, y); swatches(ctx, cx, y, s.textColor); }
                case ACCENT -> { label(ctx, "Accent", lx, y); swatches(ctx, cx, y, s.accent); }
                case STYLE -> {
                    label(ctx, "Style", lx, y);
                    button(ctx, mx, my, cx, y - 2, 90, "‹  " + selected.modes()[Math.floorMod(s.mode, selected.modes().length)] + "  ›");
                }
                case RESET -> {
                    String reset = selected.isHud() ? "Reset position & style" : "Reset settings";
                    int w = textRenderer.getWidth(reset) + 12;
                    boolean rh = Draw.in(mx, my, lx, y, w, 14);
                    Draw.rect(ctx, lx, y, w, 14, rh ? 0xFF3A1A22 : 0xFF1A1726);
                    Draw.outline(ctx, lx, y, w, 14, rh ? 0xFFFF6B6B : LINE);
                    ctx.drawTextWithShadow(textRenderer, reset, lx + 6, y + 3, Draw.WHITE);
                }
            }
        }

        // live preview (HUDs) or a short explanation (mods)
        int pvx = px + pw - 130, pvy = rowY(0);
        ctx.drawTextWithShadow(textRenderer, selected.isHud() ? "Preview" : "About", pvx, pvy - 12, Draw.MUTED);
        Draw.outline(ctx, pvx - 4, pvy - 2, 120, bodyBottom() - pvy - 2, LINE);
        if (selected.isHud()) {
            ctx.enableScissor(pvx - 3, pvy - 1, pvx + 115, bodyBottom() - 5);
            HudManager.draw(ctx, client, selected, s, pvx, pvy + 2, true);
            ctx.disableScissor();
        } else {
            String about = desc(selected) + (selected.defaultKey() != -1 ? ". Key: " + keyName(selected.key()) + "." : ".");
            int ty = pvy + 2;
            for (var line : textRenderer.wrapLines(Text.literal(about), 110)) {
                ctx.drawTextWithShadow(textRenderer, line, pvx, ty, Draw.WHITE);
                ty += 11;
            }
        }
    }

    private void label(DrawContext ctx, String text, int x, int y) {
        ctx.drawTextWithShadow(textRenderer, text, x, y + 1, Draw.WHITE);
    }

    private void button(DrawContext ctx, int mx, int my, int x, int y, int w, String text) {
        boolean h = Draw.in(mx, my, x, y, w, 14);
        Draw.rect(ctx, x, y, w, 14, h ? 0xFF2A2340 : 0xFF1A1726);
        Draw.outline(ctx, x, y, w, 14, h ? Draw.PURPLE : LINE);
        ctx.drawCenteredTextWithShadow(textRenderer, text, x + w / 2, y + 3, Draw.WHITE);
    }

    private void swatches(DrawContext ctx, int x, int y, int current) {
        for (int i = 0; i < SWATCHES.length; i++) {
            int sx = x + i * 15;
            if (SWATCHES[i] == current) Draw.rect(ctx, sx - 1, y - 1, 12, 12, 0xFFFFFFFF);
            Draw.rect(ctx, sx, y, 10, 10, SWATCHES[i]);
        }
    }

    private int swatchAt(double mx, double my, int x, int y) {
        for (int i = 0; i < SWATCHES.length; i++) {
            if (Draw.in(mx, my, x + i * 15 - 1, y - 1, 12, 12)) return SWATCHES[i];
        }
        return 0;
    }

    // ---------- input ----------

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        HudConfig cfg = HudConfig.get();
        if (click.button() == 0) {
            if (Draw.in(mx, my, px + pw - 18, py + 8, 12, 14)) { close(); return true; }
            if (Draw.in(mx, my, px + 92, py + 8, textRenderer.getWidth("Team") + 12, 14)) {
                client.setScreen(new TeamScreen(this));
                return true;
            }
            int wpx = px + 92 + textRenderer.getWidth("Team") + 16;
            if (Draw.in(mx, my, wpx, py + 8, textRenderer.getWidth("Waypoints") + 12, 14)) {
                client.setScreen(new WaypointsScreen(this));
                return true;
            }
            if (Draw.in(mx, my, px + pw - 86, py + 8, textRenderer.getWidth("Edit Layout") + 12, 14)) {
                client.setScreen(new HudEditScreen(this));
                return true;
            }
            int fy = py + ph - FOOTER;
            if (selected == null) {
                String[] tabs = {"All", "HUD", "Mods"};
                int tx = px + pw / 2 - 52;
                for (int i = 0; i < 3; i++) {
                    int w = textRenderer.getWidth(tabs[i]) + 12;
                    if (Draw.in(mx, my, tx, fy + 5, w, 14)) { tab = i; scroll = 0; return true; }
                    tx += w + 4;
                }
            }
            if (Draw.in(mx, my, px + 10, fy + 6, 120, 14)) { listeningForKey = true; return true; }

            if (selected == null) {
                if (my >= bodyTop() && my < bodyBottom()) {
                    List<HudElement> list = visible();
                    int cols = cols(), gx = gridX();
                    for (int i = 0; i < list.size(); i++) {
                        HudElement e = list.get(i);
                        int x = gx + (i % cols) * (TILE_W + GAP);
                        int y = bodyTop() + (i / cols) * (TILE_H + GAP) - (int) scroll;
                        if (!Draw.in(mx, my, x, y, TILE_W, TILE_H)) continue;
                        if (Draw.in(mx, my, x + TILE_W - 20, y + TILE_H - 18, 16, 16)) open(e);
                        else { toggleModule(e); }
                        return true;
                    }
                }
            } else {
                HudConfig.Slot s = cfg.slot(selected);
                int cx = sx() + 90;
                if (Draw.in(mx, my, sx() - 4, bodyTop() - 2, 50, 14)) { open(null); return true; }
                List<Row> rows = rows(selected);
                for (int i = 0; i < rows.size(); i++) {
                    int y = rowY(i);
                    switch (rows.get(i)) {
                        case ENABLED -> { if (Draw.in(mx, my, cx, y - 2, 24, 14)) { toggleModule(selected); return true; } }
                        case KEY -> { if (Draw.in(mx, my, cx, y - 2, 90, 14)) { listeningForModuleKey = true; return true; } }
                        case SIZE -> { if (Draw.in(mx, my, cx - 4, y - 3, TRACK_W + 8, 16)) { draggingScale = true; setScale(mx); return true; } }
                        case BACKGROUND -> { if (Draw.in(mx, my, cx, y - 2, 24, 14)) { s.background = !s.background; cfg.save(); return true; } }
                        case TEXT -> { int c = swatchAt(mx, my, cx, y); if (c != 0) { s.textColor = c; cfg.save(); return true; } }
                        case ACCENT -> { int c = swatchAt(mx, my, cx, y); if (c != 0) { s.accent = c; cfg.save(); return true; } }
                        case STYLE -> {
                            if (Draw.in(mx, my, cx, y - 2, 90, 14)) {
                                s.mode = Math.floorMod(s.mode + (mx < cx + 45 ? -1 : 1), selected.modes().length);
                                cfg.save();
                                return true;
                            }
                        }
                        case RESET -> {
                            if (Draw.in(mx, my, sx(), y, 130, 14)) { cfg.resetSlot(selected); return true; }
                        }
                    }
                }
            }
        }
        if (click.button() == 1 && selected == null) {
            // right-click a tile = open its settings
            List<HudElement> list = visible();
            for (int i = 0; i < list.size(); i++) {
                int x = gridX() + (i % cols()) * (TILE_W + GAP);
                int y = bodyTop() + (i / cols()) * (TILE_H + GAP) - (int) scroll;
                if (Draw.in(mx, my, x, y, TILE_W, TILE_H)) { open(list.get(i)); return true; }
            }
        }
        return super.mouseClicked(click, doubled);
    }

    private void toggleModule(HudElement e) {
        HudConfig cfg = HudConfig.get();
        HudConfig.Slot s = cfg.slot(e);
        s.enabled = !s.enabled;
        if (s.enabled) HudManager.PENDING_PLACE.add(e);
        cfg.save();
    }

    /** Used by the in-game test: toggles the settings page of the first module. */
    public void openFirstForTest() { open(selected == null ? HudManager.ELEMENTS.get(3) : null); }

    /** Used by the in-game test: open a module's settings page. */
    public void openForTest(HudElement e) { open(e); }

    /** Used by the in-game test: switch the All / HUD / Mods tab. */
    public void tabForTest(int t) { tab = t; scroll = 0; }

    private void open(HudElement e) {
        selected = e;
        draggingScale = false;
        listeningForModuleKey = false;
        search.visible = e == null;
        search.setFocused(false);
        setFocused(null);
    }

    private void setScale(double mx) {
        float t = (float) Math.max(0, Math.min(1, (mx - (sx() + 90)) / TRACK_W));
        float v = Math.round((0.5f + t * 1.5f) * 20) / 20f;   // steps of 5%
        HudConfig.get().slot(selected).scale = v;
    }

    @Override
    public boolean mouseDragged(Click click, double dx, double dy) {
        if (draggingScale && selected != null) { setScale(click.x()); return true; }
        return super.mouseDragged(click, dx, dy);
    }

    @Override
    public boolean mouseReleased(Click click) {
        if (draggingScale) { draggingScale = false; HudConfig.get().save(); return true; }
        return super.mouseReleased(click);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double h, double v) {
        if (selected == null) {
            scroll = Math.max(0, Math.min(maxScroll(), scroll - v * 20));
            return true;
        }
        return super.mouseScrolled(mx, my, h, v);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        int key = input.key();
        HudConfig cfg = HudConfig.get();
        if (listeningForModuleKey && selected != null) {
            listeningForModuleKey = false;
            HudConfig.Slot s = cfg.slot(selected);
            s.key = key == GLFW.GLFW_KEY_ESCAPE ? -1 : key;
            cfg.save();
            return true;
        }
        if (listeningForKey) {
            listeningForKey = false;
            if (key != GLFW.GLFW_KEY_ESCAPE) { cfg.menuKey = key; cfg.save(); }
            return true;
        }
        if (key == cfg.menuKey && !search.isFocused()) { close(); return true; }
        if (key == GLFW.GLFW_KEY_ESCAPE && selected != null) { open(null); return true; }
        return super.keyPressed(input);
    }

    private String keyName() { return keyName(HudConfig.get().menuKey); }

    private static String keyName(int key) {
        if (key == -1) return "None";
        return InputUtil.fromKeyCode(new KeyInput(key, 0, 0)).getLocalizedText().getString();
    }

    @Override
    public void close() {
        HudConfig.get().save();
        super.close();
    }

    @Override
    public boolean shouldPause() { return false; }
}
