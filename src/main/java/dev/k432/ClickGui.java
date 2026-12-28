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
    static final int[] ACCENTS = {0xA78BFA, 0x5AA9FF, 0xFF6478, 0x63E6A8};
    private static final String[] CATS = {"Combat", "Mace", "Misc", "Movement", "Spear", "Visual"};
    // Each icon is a set of polylines on a 24 x 24 grid: x,y pairs, ';' starts a new line.
    private static final String[] ICONS = {
        "4,20,20,4;14,4,20,4,20,10;4,4,20,20", "13,3,21,11,17,15,9,7,13,3;12,11,3,20",
        "4,20,13,11,11,6,15,3,15,8,20,8,18,13,13,11", "13,4,14,4;7,21,11,15,9,10,13,8,16,12,19,12;13,15,16,21",
        "4,20,18,6;15,4,21,3,20,9,15,4", "2,12,6,7,12,5,18,7,22,12,18,17,12,19,6,17,2,12;10,12,12,10,14,12,12,14,10,12"};
    private String category = "Combat", search = "";
    private Module open;
    private Module.Slider dragging;
    private boolean binding;
    private float scale = 1, ox, oy;
    private int scroll;
    private final Map<Module, Float> anim = new HashMap<>();

    ClickGui() { super(Text.literal("432k")); }
    @Override public boolean shouldPause() { return false; }

    private int accent() { return 0xFF000000 | ACCENTS[Client.accent]; }
    private static Text styled(String s, String font) {
        return Text.literal(s).setStyle(Style.EMPTY.withFont(new StyleSpriteSource.Font(Identifier.of("k432", font))));
    }
    private int text(DrawContext c, String s, String font, int x, int y, int color) {
        Text t = styled(s, font);
        c.drawText(textRenderer, t, x, y, color, false);
        return textRenderer.getWidth(t);
    }
    private List<Module> shown() {
        return Modules.ALL.stream().filter(m -> search.isEmpty() ? m.category.equals(category)
                : m.name.toLowerCase().contains(search.toLowerCase())).toList();
    }

    private static void round(DrawContext c, int x, int y, int w, int h, int r, int color) {
        c.fill(x, y + r, x + w, y + h - r, color);
        for (int i = 0; i < r; i++) {
            int in = r - (int) Math.round(Math.sqrt(r * r - (r - i - .5) * (r - i - .5)));
            c.fill(x + in, y + i, x + w - in, y + i + 1, color);
            c.fill(x + in, y + h - i - 1, x + w - in, y + h - i, color);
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
            c.fill(x, y, x + 2, y + 2, color);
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
        scale = Math.min((width - 8) / 1100f, (height - 8) / 704f);
        ox = (width - 1100 * scale) / 2; oy = (height - 704 * scale) / 2;
        int mx = (int) ((mouseX - ox) / scale), my = (int) ((mouseY - oy) / scale);
        c.getMatrices().pushMatrix();
        c.getMatrices().translate(ox, oy);
        c.getMatrices().scale(scale, scale);

        panel(c, 0, 0, 1100, 704, 24, 0xF7070818, 0xFF1B1C3A);
        panel(c, 14, 14, 230, 676, 16, 0xFF0E1024, 0xFF2B2754);
        icon(c, "3,8,8,12,12,5,16,12,21,8,19,19,5,19,3,8", 31, 32, accent());
        text(c, "432K", "title", 60, 28, 0xFFF4F4FF);
        text(c, "B E T A   R E L E A S E", "small", 60, 58, 0xFF666A94);
        text(c, "MODULES", "small", 38, 106, 0xFF565A82);
        for (int i = 0; i < CATS.length; i++) {
            String cat = CATS[i];
            int y = 130 + i * 48;
            boolean on = cat.equals(category);
            if (on) panel(c, 25, y, 208, 42, 9, 0xFF252452, 0xFF4A3F85);
            else if (mx >= 25 && mx < 233 && my >= y && my < y + 42) round(c, 25, y, 208, 42, 9, 0xFF171A36);
            icon(c, ICONS[i], 40, y + 12, on ? accent() : 0xFFB9BBD8);
            text(c, cat, "ui", 68, y + 15, on ? 0xFFFFFFFF : 0xFFB9BBD8);
            text(c, "" + Modules.ALL.stream().filter(m -> m.category.equals(cat)).count(), "small", 212, y + 16, 0xFF77799E);
        }
        c.fill(42, 426, 216, 427, 0xFF1D1F40);
        text(c, "GENERAL", "small", 38, 444, 0xFF565A82);
        icon(c, "12,3,19,6,21,12,16,13,13,17,12,21,5,18,3,12,5,6,12,3", 40, 479, accent());
        text(c, "Theme colour", "ui", 68, 482, 0xFFB9BBD8);

        if (open == null) {
            int used = text(c, category, "accent", 262, 28, accent());
            text(c, "Modules", "title", 262 + used + 8, 28, 0xFFF4F4FF);
            var list = shown();
            text(c, list.size() + " modules · " + list.stream().filter(m -> m.enabled).count() + " enabled", "ui", 262, 66, 0xFFA6A8C6);
            panel(c, 774, 34, 310, 38, 9, 0xFF0B0D20, 0xFF232650);
            text(c, search.isEmpty() ? "Search modules" : search + "_", "ui", 790, 47, search.isEmpty() ? 0xFF6C6F96 : 0xFFF4F4FF);
            c.enableScissor(260, 108, 1088, 690);
            for (int i = 0; i < list.size(); i++) {
                Module m = list.get(i);
                int x = 261 + i % 3 * 275, y = 110 + i / 3 * 131 - scroll;
                boolean hover = mx >= x && mx < x + 264 && my >= y && my < y + 120;
                panel(c, x, y, 264, 120, 10, hover ? 0xFF151833 : 0xFF0F1126, m.enabled || hover ? accent() : 0xFF1E2040);
                text(c, m.name, "head", x + 19, y + 18, 0xFFF4F4FF);
                float t = anim.getOrDefault(m, m.enabled ? 1f : 0f);
                t += ((m.enabled ? 1 : 0) - t) * .25f;
                anim.put(m, t);
                round(c, x + 207, y + 14, 42, 22, 11, m.enabled ? accent() : 0xFF05060F);
                round(c, x + 210 + Math.round(t * 20), y + 17, 16, 16, 8, 0xFFF3F2FF);
                var lines = textRenderer.wrapLines(styled(m.description, "small"), 220);
                for (int l = 0; l < Math.min(3, lines.size()); l++)
                    c.drawText(textRenderer, lines.get(l), x + 19, y + 47 + l * 15, 0xFF62658C, false);
                icon(c, "9,5,16,12,9,19", x + 230, y + 89, 0xFFAAACC8);
            }
            if (list.isEmpty()) text(c, "No modules here yet", "ui", 262, 130, 0xFF6C6F96);
            c.disableScissor();
        } else {
            text(c, open.name, "title", 262, 28, accent());
            text(c, open.description, "ui", 262, 66, 0xFFA6A8C6);
            panel(c, 1000, 34, 84, 34, 9, 0xFF0B0D20, 0xFF232650);
            text(c, "< Back", "ui", 1022, 45, 0xFFF4F4FF);
            int y = 120;
            for (var s : open.sliders) {
                text(c, s.name + ": " + s.value, "ui", 262, y, 0xFFF4F4FF);
                round(c, 262, y + 24, 400, 8, 4, 0xFF1D1F40);
                round(c, 262, y + 24, Math.max(8, 400 * (s.value - s.min) / (s.max - s.min)), 8, 4, accent());
                y += 56;
            }
            panel(c, 262, y, 220, 36, 9, 0xFF171A36, 0xFF2B2E5C);
            text(c, binding ? "Press a key (Esc clears)" : "Keybind: " + (open.key < 0 ? "none"
                    : InputUtil.Type.KEYSYM.createFromCode(open.key).getLocalizedText().getString()), "ui", 276, y + 13, accent());
        }
        c.getMatrices().popMatrix();
    }

    private double localX(double x) { return (x - ox) / scale; }
    private void slide(double x) {
        double t = Math.max(0, Math.min(1, (localX(x) - 262) / 400));
        dragging.set((int) Math.round(dragging.min + t * (dragging.max - dragging.min)));
    }

    @Override public boolean mouseClicked(Click click, boolean doubled) {
        double mx = localX(click.x()), my = (click.y() - oy) / scale;
        if (mx < 244) {
            for (int i = 0; i < CATS.length; i++)
                if (my >= 130 + i * 48 && my < 172 + i * 48) { category = CATS[i]; open = null; search = ""; scroll = 0; binding = false; }
            if (my >= 470 && my < 510) { Client.accent = (Client.accent + 1) % ACCENTS.length; Client.save(); }
        } else if (open != null) {
            if (mx >= 1000 && my >= 34 && my < 68) { open = null; binding = false; return true; }
            int y = 120;
            for (var s : open.sliders) {
                if (mx >= 262 && mx <= 662 && my >= y + 18 && my <= y + 40) { dragging = s; slide(click.x()); }
                y += 56;
            }
            if (mx >= 262 && mx <= 482 && my >= y && my <= y + 36) binding = true;
        } else if (my >= 108 && my < 690) {
            var list = shown();
            for (int i = 0; i < list.size(); i++) {
                int x = 261 + i % 3 * 275, y = 110 + i / 3 * 131 - scroll;
                if (mx < x || mx >= x + 264 || my < y || my >= y + 120) continue;
                if (my > y + 80 || click.button() == 1) open = list.get(i);
                else { list.get(i).toggle(); Client.save(); }
            }
        }
        return true;
    }
    @Override public boolean mouseDragged(Click click, double dx, double dy) { if (dragging != null) slide(click.x()); return true; }
    @Override public boolean mouseReleased(Click click) { if (dragging != null) Client.save(); dragging = null; return true; }
    @Override public boolean mouseScrolled(double x, double y, double h, double v) {
        int max = Math.max(0, (shown().size() + 2) / 3 * 131 - 580);
        scroll = Math.max(0, Math.min(max, scroll - (int) (v * 40)));
        return true;
    }
    @Override public boolean keyPressed(KeyInput in) {
        if (binding) { open.key = in.key() == 256 || in.key() == 344 ? -1 : in.key(); binding = false; Client.save(); return true; }
        if (in.key() == 259 && !search.isEmpty()) { search = search.substring(0, search.length() - 1); return true; }
        return super.keyPressed(in);
    }
    @Override public boolean charTyped(CharInput in) {
        if (open == null && search.length() < 24) { search += in.asString(); scroll = 0; }
        return true;
    }
}
