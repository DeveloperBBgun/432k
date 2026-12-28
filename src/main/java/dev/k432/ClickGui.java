package dev.k432;

import java.util.List;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.*;
import net.minecraft.text.Text;

public class ClickGui extends Screen {
    static final int[] ACCENTS = {0xA88CFF, 0x5CC8FF, 0xFF6F91, 0x63E6A8};
    private static final String[] CATS = {"Combat", "ESP", "Movement", "Visuals"};
    private String category = "Combat", search = "";
    private Module open;
    private Module.Slider dragging;
    private boolean binding;
    private int px, py, pw, ph, scroll;

    ClickGui() { super(Text.literal("432k")); }
    @Override public boolean shouldPause() { return false; }

    private int accent() { return 0xFF000000 | ACCENTS[Client.accent]; }
    private List<Module> shown() {
        return Modules.ALL.stream().filter(m -> search.isEmpty() ? m.category.equals(category)
                : m.name.toLowerCase().contains(search.toLowerCase())).toList();
    }
    private int cardW() { return (pw - 140) / 3; }
    private void text(DrawContext c, String s, int x, int y, int color) { c.drawTextWithShadow(textRenderer, s, x, y, color); }

    private static void round(DrawContext c, int x, int y, int w, int h, int r, int color) {
        c.fill(x, y + r, x + w, y + h - r, color);
        for (int i = 0; i < r; i++) {
            int in = r - (int) Math.sqrt(r * r - (r - i - .5) * (r - i - .5));
            c.fill(x + in, y + i, x + w - in, y + i + 1, color);
            c.fill(x + in, y + h - i - 1, x + w - in, y + h - i, color);
        }
    }

    @Override public void render(DrawContext c, int mx, int my, float delta) {
        pw = Math.min(550, width - 10); ph = Math.min(340, height - 10);
        px = (width - pw) / 2; py = (height - ph) / 2;
        round(c, px, py, pw, ph, 12, 0xF2070818);
        round(c, px + 6, py + 6, 110, ph - 12, 9, 0xFF0E1024);
        text(c, "432k", px + 18, py + 16, -1);
        text(c, "client", px + 46, py + 16, accent());
        for (int i = 0; i < CATS.length; i++) {
            String cat = CATS[i];
            int y = py + 42 + i * 22;
            if (cat.equals(category)) round(c, px + 12, y, 98, 19, 5, 0xFF252452);
            text(c, cat, px + 20, y + 6, -1);
            text(c, "" + Modules.ALL.stream().filter(m -> m.category.equals(cat)).count(), px + 98, y + 6, 0xFF8588B0);
        }
        text(c, "Theme colour", px + 20, py + ph - 24, accent());

        int left = px + 126;
        text(c, open != null ? open.name : category + " Modules", left, py + 16, accent());
        if (open == null) {
            round(c, px + pw - 140, py + 10, 130, 20, 5, 0xFF12142C);
            text(c, search.isEmpty() ? "Search modules" : search + "_", px + pw - 132, py + 16, search.isEmpty() ? 0xFF6C6F96 : -1);
            c.enableScissor(left, py + 40, px + pw - 6, py + ph - 8);
            var list = shown();
            for (int i = 0; i < list.size(); i++) {
                Module m = list.get(i);
                int w = cardW(), x = left + i % 3 * (w + 4), y = py + 42 + i / 3 * 66 - scroll;
                round(c, x, y, w, 62, 7, 0xFF23254A);
                round(c, x + 1, y + 1, w - 2, 60, 6, 0xFF0F1126);
                text(c, m.name, x + 8, y + 9, -1);
                round(c, x + w - 30, y + 7, 22, 11, 5, m.enabled ? accent() : 0xFF05060F);
                round(c, x + w - (m.enabled ? 18 : 28), y + 8, 9, 9, 4, 0xFFF4F4FF);
                var lines = textRenderer.wrapLines(Text.literal(m.description), w - 16);
                for (int l = 0; l < Math.min(3, lines.size()); l++) c.drawTextWithShadow(textRenderer, lines.get(l), x + 8, y + 23 + l * 10, 0xFF6C6F96);
                text(c, ">", x + w - 14, y + 49, 0xFFB9BCE0);
            }
            c.disableScissor();
        } else {
            text(c, "< Back", px + pw - 50, py + 16, -1);
            int y = py + 48;
            for (var s : open.sliders) {
                text(c, s.name + ": " + s.value, left, y, -1);
                round(c, left, y + 12, 200, 5, 2, 0xFF1D1F40);
                round(c, left, y + 12, Math.max(5, 200 * (s.value - s.min) / (s.max - s.min)), 5, 2, accent());
                y += 28;
            }
            text(c, binding ? "Press a key (Esc clears)" : "Keybind: " + (open.key < 0 ? "none"
                    : net.minecraft.client.util.InputUtil.Type.KEYSYM.createFromCode(open.key).getLocalizedText().getString()), left, y, accent());
        }
    }

    private void slide(double mx) {
        double t = Math.max(0, Math.min(1, (mx - px - 126) / 200.0));
        dragging.set((int) Math.round(dragging.min + t * (dragging.max - dragging.min)));
    }

    @Override public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        if (mx < px + 116) {
            for (int i = 0; i < CATS.length; i++)
                if (my >= py + 42 + i * 22 && my < py + 61 + i * 22) { category = CATS[i]; open = null; search = ""; scroll = 0; binding = false; }
            if (my > py + ph - 30) { Client.accent = (Client.accent + 1) % ACCENTS.length; Client.save(); }
        } else if (open != null) {
            if (my < py + 30 && mx > px + pw - 55) { open = null; binding = false; return true; }
            int y = py + 48;
            for (var s : open.sliders) {
                if (mx >= px + 126 && mx <= px + 326 && my >= y + 8 && my <= y + 21) { dragging = s; slide(mx); }
                y += 28;
            }
            if (my >= y - 3 && my <= y + 11) binding = true;
        } else if (my >= py + 40 && my < py + ph - 8) {
            var list = shown();
            for (int i = 0; i < list.size(); i++) {
                int w = cardW(), x = px + 126 + i % 3 * (w + 4), y = py + 42 + i / 3 * 66 - scroll;
                if (mx < x || mx >= x + w || my < y || my >= y + 62) continue;
                if (my > y + 42 || click.button() == 1) open = list.get(i);
                else { list.get(i).toggle(); Client.save(); }
            }
        }
        return true;
    }
    @Override public boolean mouseDragged(Click click, double dx, double dy) { if (dragging != null) slide(click.x()); return true; }
    @Override public boolean mouseReleased(Click click) { if (dragging != null) Client.save(); dragging = null; return true; }
    @Override public boolean mouseScrolled(double x, double y, double h, double v) {
        int max = Math.max(0, (shown().size() + 2) / 3 * 66 - (ph - 50));
        scroll = Math.max(0, Math.min(max, scroll - (int) (v * 20)));
        return true;
    }
    @Override public boolean keyPressed(KeyInput in) {
        if (binding) { open.key = in.key() == 256 || in.key() == 344 ? -1 : in.key(); binding = false; Client.save(); return true; }
        if (in.key() == 259 && !search.isEmpty()) { search = search.substring(0, search.length() - 1); return true; }
        return super.keyPressed(in);
    }
    @Override public boolean charTyped(CharInput in) {
        if (open == null && search.length() < 18) { search += in.asString(); scroll = 0; }
        return true;
    }
}
