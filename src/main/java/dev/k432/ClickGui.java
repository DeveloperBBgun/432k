package dev.k432;

import java.util.*;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.*;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.*;
import net.minecraft.util.Identifier;

/** Laid out on a 1100 x 704 canvas, then scaled to fit the window. */
public class ClickGui extends Screen {
        private static final String[] CATS = {"Combat", "Mace", "Misc", "Movement", "Spear", "Visual"};
    // Each icon is a set of polylines on a 24 x 24 grid: x,y pairs, ';' starts a new line.
    private static final String[] ICONS = {
        "4,20,20,4;14,4,20,4,20,10;4,4,20,20", "13,3,21,11,17,15,9,7,13,3;12,11,3,20",
        "4,20,13,11,11,6,15,3,15,8,20,8,18,13,13,11", "13,4,14,4;7,21,11,15,9,10,13,8,16,12,19,12;13,15,16,21",
        "4,20,18,6;15,4,21,3,20,9,15,4", "2,12,6,7,12,5,18,7,22,12,18,17,12,19,6,17,2,12;10,12,12,10,14,12,12,14,10,12"};
    private String category = "Combat", search = "";
    private Module open;
    private Module.Slider dragging;
    private boolean list, hexing;
    private Module binding;
    private int mode, status;
    private String hex = "";
    private static final String[] MODES = {"All", "Crystal", "Mace", "Cart", "Spear"}, STATUS = {"All", "Enabled", "Disabled"},
            PAGES = {"Settings", "Theme", "Configs", "Socials", "Keybinds"};
    private record Row(String label, String button, Runnable action) {}
    private float scale = 1, ox, oy;
    private int scroll;
    private final Map<Module, Float> anim = new HashMap<>();

    private static float fade = 1;
    private float shownAt, scrollNow, pill = -1, slideIn;
    private boolean closing;
    private Module lastOpen;
    private final Map<Module, Float> lift = new HashMap<>();

    private static int col(int argb) { return (Math.round((argb >>> 24) * fade) << 24) | (argb & 0xFFFFFF); }
    private static float ease(float from, float to, float speed) { return from + (to - from) * Math.min(1, speed); }
    private static void shadow(DrawContext c, int x, int y, int w, int h, int r) {
        for (int i = 5; i > 0; i--) round(c, x - i, y - i + 3, w + i * 2, h + i * 2, r + i, 0x05202838);
    }

    @Override public void renderBackground(DrawContext c, int mouseX, int mouseY, float delta) {
        applyBlur(c);
        c.fill(0, 0, width, height, (Math.round(70 * shownAt) << 24) | 0xFFFFFF);
    }
    @Override public void close() { closing = true; }

    ClickGui() { super(Text.literal("432k")); }
    @Override public boolean shouldPause() { return false; }

    private int accent() { return 0xFF000000 | Client.accent; }
    private static Text styled(String s, String font) {
        return Text.literal(s).setStyle(Style.EMPTY.withFont(new StyleSpriteSource.Font(Identifier.of("k432", font))));
    }
    private int text(DrawContext c, String s, String font, int x, int y, int color) {
        Text t = styled(s, font);
        int drop = switch (font) { case "title", "accent" -> 11; case "head" -> 4; case "ui" -> 3; default -> 2; };
        c.drawText(textRenderer, t, x, y + drop, col(color | 0), false);
        return textRenderer.getWidth(t);
    }
    private List<Module> shown() {
        return Modules.ALL.stream().filter(m -> (search.isEmpty() ? m.category.equals(category) : m.name.toLowerCase().contains(search.toLowerCase()))
                && (mode == 0 || m.name.matches(mode == 1 ? ".*(Crystal|Anchor|Totem).*" : ".*" + MODES[mode] + ".*"))
                && (status == 0 || m.enabled == (status == 1))).toList();
    }
    private boolean modules() { return !Arrays.asList(PAGES).contains(category); }
    private int cols() { return list ? 1 : 3; }
    private int rowH() { return list ? 75 : 131; }
    private String keyName(Module m) {
        return binding == m ? "Press a key" : m.key < 0 ? "Set key" : InputUtil.Type.KEYSYM.createFromCode(m.key).getLocalizedText().getString();
    }
    private static int next(int v, int min, int max, int step) { return v + step > max ? min : v + step; }
    private Row done(String label, String button, Runnable r) { return new Row(label, button, () -> { r.run(); Client.save(); }); }
    private List<Row> rows() {
        var out = new ArrayList<Row>();
        switch (category) {
            case "Settings" -> {
                out.add(done("GUI scale", Client.guiScale + "%", () -> Client.guiScale = next(Client.guiScale, 60, 100, 10)));
                out.add(done("Animation speed", Client.anim + "%", () -> Client.anim = next(Client.anim, 25, 100, 25)));
                out.add(done("Notifications", Client.notify ? "On" : "Off", () -> Client.notify = !Client.notify));
                out.add(done("Restore modules on startup", Client.restore ? "On" : "Off", () -> Client.restore = !Client.restore));
            }
            case "Theme" -> {
                int[] colors = {0x8E939C, 0x3C3F46, 0xB9C0CA};
                String[] names = {"Silver", "Graphite", "Pearl"};
                for (int i = 0; i < 3; i++) { int col = colors[i]; out.add(done(names[i] + " theme", "Use", () -> Client.accent = col)); }
                out.add(new Row("Custom colour (type 6 hex digits, then Enter)", hexing ? "#" + hex + "_" : "Type", () -> { hexing = true; hex = ""; }));
                out.add(done("Background opacity", Client.opacity + "%", () -> Client.opacity = next(Client.opacity, 40, 100, 10)));
            }
            case "Configs" -> {
                for (int i = 1; i <= 3; i++) {
                    int n = i;
                    out.add(new Row("Slot " + i, "Save", () -> Client.saveSlot(n)));
                    if (Client.hasSlot(n)) {
                        out.add(new Row("Slot " + i, "Load", () -> Client.loadSlot(n)));
                        out.add(new Row("Slot " + i, "Delete", () -> Client.deleteSlot(n)));
                    }
                }
                out.add(new Row("Export to clipboard", "Copy", () -> client.keyboard.setClipboard(Client.snapshot().toString())));
                out.add(new Row("Import from clipboard", "Paste", () -> Client.importText(client.keyboard.getClipboard())));
            }
            case "Socials" -> { out.add(new Row("Discord", "Coming soon", () -> {})); out.add(new Row("Website", "Coming soon", () -> {})); }
            default -> { for (Module m : Modules.ALL) out.add(new Row(m.name, keyName(m), () -> binding = m)); }
        }
        return out;
    }

    private static void round(DrawContext c, int x, int y, int w, int h, int r, int color) {
        c.fill(x, y + r, x + w, y + h - r, col(color));
        for (int i = 0; i < r; i++) {
            int in = r - (int) Math.round(Math.sqrt(r * r - (r - i - .5) * (r - i - .5)));
            c.fill(x + in, y + i, x + w - in, y + i + 1, col(color));
            c.fill(x + in, y + h - i - 1, x + w - in, y + h - i, col(color));
        }
    }
    private static void panel(DrawContext c, int x, int y, int w, int h, int r, int fill, int edge) {
        round(c, x, y, w, h, r, edge);
        round(c, x + 1, y + 1, w - 2, h - 2, r - 1, fill);
    }
    private static void line(DrawContext c, float x1, float y1, float x2, float y2, int color) {
        int steps = (int) Math.max(Math.abs(x2 - x1), Math.abs(y2 - y1)) + 1;
        for (int i = 0; i <= steps; i++) {
            int x = Math.round(x1 + (x2 - x1) * i / steps), y = Math.round(y1 + (y2 - y1) * i / steps);
            c.fill(x, y, x + 2, y + 2, col(color));
        }
    }
    private static void icon(DrawContext c, String data, int x, int y, int color) {
        for (String part : data.split(";")) {
            String[] p = part.split(",");
            for (int i = 0; i + 3 < p.length; i += 2)
                line(c, x + Integer.parseInt(p[i]) * .7f, y + Integer.parseInt(p[i + 1]) * .7f,
                        x + Integer.parseInt(p[i + 2]) * .7f, y + Integer.parseInt(p[i + 3]) * .7f, color);
        }
    }

    @Override public void render(DrawContext c, int mouseX, int mouseY, float delta) {
        float frame = Math.min(3, delta) * Client.anim / 100f;
        shownAt = ease(shownAt, closing ? 0 : 1, .45f * Math.max(.5f, frame));
        if (closing && shownAt < .04f) { super.close(); return; }
        fade = Math.max(.02f, shownAt);
        scrollNow = ease(scrollNow, scroll, .8f * frame);
        if (open != lastOpen) { lastOpen = open; slideIn = 40; }
        slideIn = ease(slideIn, 0, .6f * frame);
        scale = Math.min((width - 8) / 1100f, (height - 8) / 704f) * Client.guiScale / 100f * (.94f + .06f * shownAt);
        ox = (width - 1100 * scale) / 2; oy = (height - 704 * scale) / 2 + (1 - shownAt) * 10;
        int mx = (int) ((mouseX - ox) / scale), my = (int) ((mouseY - oy) / scale);
        c.getMatrices().pushMatrix();
        c.getMatrices().translate(ox, oy);
        c.getMatrices().scale(scale, scale);
        shadow(c, 0, 0, 1100, 704, 24);
        panel(c, 0, 0, 1100, 704, 24, (Client.opacity * 255 / 100) << 24 | 0xF4F5F7, 0xFFFFFFFF);
        c.fill(24, 1, 1076, 2, col(0xFFFFFFFF));
        shadow(c, 14, 14, 230, 676, 16);
        panel(c, 14, 14, 230, 676, 16, 0xB0FFFFFF, 0xFFE0E3E8);
        icon(c, "3,8,8,12,12,5,16,12,21,8,19,19,5,19,3,8", 31, 32, accent());
        text(c, "432K", "title", 60, 28, 0xFF111114);
        text(c, "B E T A   R E L E A S E", "small", 60, 58, 0xFF8A8E97);
        text(c, "MODULES", "small", 38, 106, 0xFF8A8E97);
        int slot = Arrays.asList(CATS).indexOf(category);
        float target = slot >= 0 ? 130 + slot * 48 : 452 + Arrays.asList(PAGES).indexOf(category) * 46;
        pill = pill < 0 ? target : ease(pill, target, .5f * Math.min(3, delta));
        shadow(c, 25, Math.round(pill), 208, 42, 9);
        panel(c, 25, Math.round(pill), 208, 42, 9, 0xFFFFFFFF, 0xFFD5D8DE);
        for (int i = 0; i < CATS.length; i++) {
            String cat = CATS[i];
            int y = 130 + i * 48;
            boolean on = cat.equals(category);
            if (!on && mx >= 25 && mx < 233 && my >= y && my < y + 42) round(c, 25, y, 208, 42, 9, 0x90FFFFFF);
            icon(c, ICONS[i], 40, y + 12, on ? accent() : 0xFF4A4D55);
            text(c, cat, "ui", 68, y + 15, on ? 0xFF111114 : 0xFF4A4D55);
            text(c, "" + Modules.ALL.stream().filter(m -> m.category.equals(cat)).count(), "small", 212, y + 16, 0xFF8A8E97);
        }
        c.fill(42, 420, 216, 421, 0xFFE1E3E7);
        text(c, "GENERAL", "small", 38, 432, 0xFF8A8E97);
        for (int i = 0; i < PAGES.length; i++) {
            int y = 452 + i * 46;
            boolean on = PAGES[i].equals(category);
                        icon(c, "4,6,20,6;4,12,20,12;4,18,20,18", 40, y + 12, on ? accent() : 0xFF4A4D55);
            text(c, PAGES[i], "ui", 68, y + 15, 0xFF4A4D55);
        }
        c.getMatrices().pushMatrix();
        c.getMatrices().translate(slideIn, 0);
        if (open != null) {
            text(c, open.name, "title", 262, 28, accent());
            text(c, open.real ? open.description : "Menu only for now: these settings do not change the game yet", "ui", 262, 66, 0xFF6E727B);
            button(c, 984, 34, 100, "< Back");
            int y = 120;
            for (var s : open.sliders) {
                text(c, s.name + ": " + s.value, "ui", 262, y, 0xFF111114);
                round(c, 262, y + 24, 400, 8, 4, 0xFFE1E3E7);
                round(c, 262, y + 24, Math.max(8, 400 * (s.value - s.min) / (s.max - s.min)), 8, 4, accent());
                y += 56;
            }
            button(c, 262, y, 220, "Keybind: " + keyName(open));
        } else if (!modules()) {
            text(c, category, "title", 262, 28, accent());
            var rows = rows();
            c.enableScissor(260, 90, 1088, 690);
            for (int i = 0; i < rows.size(); i++) {
                int y = 96 + i * 52 - Math.round(scrollNow);
                panel(c, 261, y, 823, 46, 9, 0xD0FFFFFF, 0xFFE2E4E8);
                text(c, rows.get(i).label(), "ui", 280, y + 17, 0xFF111114);
                button(c, 934, y + 5, 140, rows.get(i).button());
            }
            c.disableScissor();
        } else {
            int used = text(c, category, "accent", 262, 28, accent());
            text(c, "Modules", "title", 262 + used + 8, 28, 0xFF111114);
            var mods = shown();
            text(c, mods.size() + " modules · " + mods.stream().filter(m -> m.enabled).count() + " enabled", "ui", 262, 66, 0xFF6E727B);
            button(c, 774, 34, 310, search.isEmpty() ? "Search modules" : search + "_");
            button(c, 265, 100, 190, "Gamemodes: " + MODES[mode]);
            button(c, 465, 100, 130, "Show: " + STATUS[status]);
            button(c, 1004, 100, 80, list ? "Grid" : "List");
            c.enableScissor(260, 148, 1088, 690);
            for (int i = 0; i < mods.size(); i++) {
                Module m = mods.get(i);
                int w = list ? 823 : 264, h = rowH() - 11, x = 261 + i % cols() * 275, y = 150 + i / cols() * rowH() - Math.round(scrollNow);
                if (y > 700 || y + h < 140) continue;
                boolean hover = mx >= x && mx < x + w && my >= y && my < y + h;
                float up = ease(lift.getOrDefault(m, 0f), hover ? 1 : 0, .4f * Math.min(3, delta));
                lift.put(m, up);
                y -= Math.round(up * 3);
                shadow(c, x, y, w, h, 14);
                panel(c, x, y, w, h, 14, hover ? 0xF8FFFFFF : 0xD0FFFFFF, m.enabled || hover ? accent() : 0xFFE2E4E8);
                text(c, m.name, "head", x + 19, y + (list ? 10 : 18), 0xFF111114);
                float t = anim.getOrDefault(m, m.enabled ? 1f : 0f);
                t += ((m.enabled ? 1 : 0) - t) * Client.anim / 100f;
                anim.put(m, t);
                round(c, x + w - 57, y + 14, 42, 22, 11, m.enabled ? accent() : 0xFFD9DCE1);
                int stretch = Math.round(t * (1 - t) * 24), knob = x + w - 54 + Math.round(t * (20 - stretch));
                shadow(c, knob, y + 17, 16 + stretch, 16, 8);
                round(c, knob, y + 17, 16 + stretch, 16, 8, 0xFFFFFFFF);
                var lines = textRenderer.wrapLines(styled(m.description, "small"), w - 44);
                for (int l = 0; l < Math.min(list ? 1 : 2, lines.size()); l++)
                    c.drawText(textRenderer, lines.get(l), x + 19, y + (list ? 37 : 49) + l * 15, col(0xFF7C808A), false);
                if (!list) {
                    if (!m.real) text(c, "soon", "small", x + 19, y + 93, 0xFF9AA0AA);
                    icon(c, "9,5,16,12,9,19", x + w - 34, y + 89, 0xFF6E727B);
                } else icon(c, "9,5,16,12,9,19", x + w - 90, y + 16, 0xFF6E727B);
            }
            c.disableScissor();
        }
        c.getMatrices().popMatrix();
        c.getMatrices().popMatrix();
    }

    private void button(DrawContext c, int x, int y, int w, String label) {
        panel(c, x, y, w, 36, 9, 0xC8FFFFFF, 0xFFDDDFE4);
        text(c, label, "ui", x + 14, y + 12, 0xFF26282E);
    }
    private double localX(double x) { return (x - ox) / scale; }
    private void slide(double x) {
        double t = Math.max(0, Math.min(1, (localX(x) - 262) / 400));
        dragging.set((int) Math.round(dragging.min + t * (dragging.max - dragging.min)));
    }
    private void go(String page) { category = page; open = null; search = ""; scroll = 0; binding = null; hexing = false; }
    private static boolean in(double mx, double my, int x, int y, int w, int h) { return mx >= x && mx < x + w && my >= y && my < y + h; }

    @Override public boolean mouseClicked(Click click, boolean doubled) {
        double mx = localX(click.x()), my = (click.y() - oy) / scale;
        if (mx < 244) {
            for (int i = 0; i < CATS.length; i++) if (in(mx, my, 25, 130 + i * 48, 208, 42)) go(CATS[i]);
            for (int i = 0; i < PAGES.length; i++) if (in(mx, my, 25, 452 + i * 46, 208, 42)) go(PAGES[i]);
        } else if (open != null) {
            if (in(mx, my, 984, 34, 100, 36)) { open = null; binding = null; return true; }
            int y = 120;
            for (var s : open.sliders) {
                if (in(mx, my, 262, y + 18, 401, 22)) { dragging = s; slide(click.x()); }
                y += 56;
            }
            if (in(mx, my, 262, y, 220, 36)) binding = open;
        } else if (!modules()) {
            var rows = rows();
            for (int i = 0; i < rows.size(); i++)
                if (my >= 90 && my < 690 && in(mx, my, 934, 101 + i * 52 - scroll, 140, 36)) {
                    rows.get(i).action().run();
                    if (click.button() == 1 && category.equals("Keybinds")) { binding.key = -1; binding = null; Client.save(); }
                    break;
                }
        } else if (in(mx, my, 265, 100, 190, 36)) { mode = (mode + 1) % MODES.length; scroll = 0; }
        else if (in(mx, my, 465, 100, 130, 36)) { status = (status + 1) % 3; scroll = 0; }
        else if (in(mx, my, 1004, 100, 80, 36)) { list = !list; scroll = 0; }
        else if (my >= 148 && my < 690) {
            var mods = shown();
            for (int i = 0; i < mods.size(); i++) {
                int w = list ? 823 : 264, x = 261 + i % cols() * 275, y = 150 + i / cols() * rowH() - scroll;
                if (!in(mx, my, x, y, w, rowH() - 11)) continue;
                Module m = mods.get(i);
                boolean arrow = list ? mx > x + w - 100 && mx < x + w - 65 : my > y + 80;
                if (arrow || click.button() == 1) open = m;
                else { m.toggle(); Client.announce(m); Client.save(); }
                break;
            }
        }
        return true;
    }
    @Override public boolean mouseDragged(Click click, double dx, double dy) { if (dragging != null) slide(click.x()); return true; }
    @Override public boolean mouseReleased(Click click) { if (dragging != null) Client.save(); dragging = null; return true; }
    @Override public boolean mouseScrolled(double x, double y, double h, double v) {
        int max = Math.max(0, modules() ? (shown().size() + cols() - 1) / cols() * rowH() - 540 : rows().size() * 52 - 590);
        scroll = Math.max(0, Math.min(max, scroll - (int) (v * 40)));
        return true;
    }
    @Override public boolean keyPressed(KeyInput in) {
        int k = in.key();
        if (binding != null) { binding.key = k == 256 || k == 344 ? -1 : k; binding = null; Client.save(); return true; }
        if (hexing && k == 257) {
            if (hex.matches("[0-9a-fA-F]{6}")) { Client.accent = Integer.parseInt(hex, 16); Client.save(); }
            hexing = false; return true;
        }
        if (k == 259 && !search.isEmpty()) { search = search.substring(0, search.length() - 1); return true; }
        return super.keyPressed(in);
    }
    @Override public boolean charTyped(CharInput in) {
        if (hexing) { if (hex.length() < 6) hex += in.asString(); }
        else if (open == null && modules() && search.length() < 24) { search += in.asString(); scroll = 0; }
        return true;
    }
}
