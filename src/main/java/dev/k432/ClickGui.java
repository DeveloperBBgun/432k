package dev.k432;

import static org.lwjgl.nanovg.NanoVG.*;
import static org.lwjgl.nanovg.NanoVGGL3.*;
import static org.lwjgl.opengl.GL33C.*;

import java.nio.ByteBuffer;
import java.util.*;
import java.util.function.*;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.*;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.nanovg.*;
import org.lwjgl.system.MemoryUtil;

public class ClickGui extends Screen {
    private record Pal(int bg, int side, int card, int hover, int line, int text, int dim) {}
    private static final Pal[] THEMES = {
        new Pal(0xFF000000, 0xFF000000, 0xFF0A0A0A, 0xFF121212, 0xFF1C1C1C, 0xFFF5F5F5, 0xFF7A7A7A),
        new Pal(0xFF111214, 0xFF16171A, 0xFF1A1C1F, 0xFF222428, 0xFF2A2C31, 0xFFEDEEF0, 0xFF868A93),
        new Pal(0x8C101216, 0x28FFFFFF, 0x16FFFFFF, 0x28FFFFFF, 0x30FFFFFF, 0xFFFFFFFF, 0xFFB8BDC7),
        new Pal(0xFFF7F7F8, 0xFFEFEFF1, 0xFFFFFFFF, 0xFFF3F4F6, 0xFFE3E4E8, 0xFF111113, 0xFF74767E)};
    private static final String[] NAMES = {"True Black", "Graphite", "Glass", "Light"},
            TABS = {"Combat", "Mace", "Misc", "Movement", "Spear", "Visual", "Appearance", "Configs"};
    // Polylines on a 24 x 24 grid: x,y pairs, ';' starts a new line. Same order as TABS.
    private static final String[] ICONS = {
        "5,19,19,5;14,5,19,5,19,10;5,5,19,19", "13,3,21,11,17,15,9,7,13,3;12,11,4,20",
        "4,4,10,4,10,10,4,10,4,4;14,4,20,4,20,10,14,10,14,4;4,14,10,14,10,20,4,20,4,14;14,14,20,14,20,20,14,20,14,14",
        "5,5,12,12,5,19;12,5,19,12,12,19", "4,20,17,7;14,4,21,3,20,10,14,4",
        "2,12,6,7,12,5,18,7,22,12,18,17,12,19,6,17,2,12;10,12,12,10,14,12,12,14,10,12",
        "4,7,20,7;4,17,20,17;9,4,9,10;15,14,15,20", "3,6,9,6,11,8,21,8,21,19,3,19,3,6"};
    private record Hit(float x, float y, float w, float h, IntConsumer click, DoubleConsumer drag) {}

    private static long vg;
    private static ByteBuffer font;
    private static NVGColor color;
    private static NVGPaint paint;

    private final List<Hit> hits = new ArrayList<>();
    private final Map<Object, Float> anims = new HashMap<>();
    private String tab = "Combat", search = "";
    private Module open, shownInspector, binding;
    private DoubleConsumer dragging;
    private boolean closing;
    private float scale = 1, ox, oy, mx, my, scroll, maxScroll, inspectorScroll, inspectorMaxScroll, dt;
    private int mouseX, mouseY;
    private long last = System.nanoTime();
    private Pal p = THEMES[3];

    ClickGui() { super(Text.literal("432k")); }
    @Override public boolean shouldPause() { return false; }
    @Override public void close() { closing = true; }
    @Override public void render(DrawContext c, int x, int y, float delta) { mouseX = x; mouseY = y; }
    @Override public void renderBackground(DrawContext c, int x, int y, float delta) {
        if (Client.theme == 2) applyBlur(c);
        c.fill(0, 0, width, height, 0x50000000);
    }

    // ---- drawing helpers ----
    private float anim(Object key, float target) {
        float v = anims.getOrDefault(key, key.equals("open") || key.equals("side") ? 0 : target);
        v += (target - v) * (1 - (float) Math.exp(-dt * (6 + Client.anim * .14f)));
        anims.put(key, v);
        return v;
    }
    private static NVGColor rgba(int c) { return nvgRGBA((byte) (c >> 16), (byte) (c >> 8), (byte) c, (byte) (c >>> 24), color); }
    private void box(float x, float y, float w, float h, float r, int fill) {
        nvgBeginPath(vg); nvgRoundedRect(vg, x, y, w, h, r); nvgFillColor(vg, rgba(fill)); nvgFill(vg);
    }
    private void outline(float x, float y, float w, float h, float r, int line) {
        nvgBeginPath(vg); nvgRoundedRect(vg, x + .5f, y + .5f, w - 1, h - 1, r);
        nvgStrokeWidth(vg, 1); nvgStrokeColor(vg, rgba(line)); nvgStroke(vg);
    }
    private void text(String s, float x, float y, float size, int c) {
        nvgFontFace(vg, "ui"); nvgFontSize(vg, size); nvgTextAlign(vg, NVG_ALIGN_LEFT | NVG_ALIGN_MIDDLE);
        nvgFillColor(vg, rgba(c)); nvgText(vg, x, y, s);
    }
    private boolean over(float x, float y, float w, float h) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    private void hit(float x, float y, float w, float h, IntConsumer click) { hits.add(new Hit(x, y, w, h, click, null)); }
    private int accent() { return 0xFF000000 | Client.accent; }

    private void button(String label, float x, float y, float w, boolean on, Runnable action) {
        box(x, y, w, 32, 8, on ? accent() : over(x, y, w, 32) ? p.hover : p.card);
        if (!on) outline(x, y, w, 32, 8, p.line);
        text(label, x + 12, y + 16, 13, on ? 0xFFFFFFFF : p.text);
        hit(x, y, w, 32, b -> { action.run(); Client.save(); });
    }
    private void toggle(Object key, boolean on, float x, float y) {
        float t = anim(key, on ? 1 : 0), stretch = t * (1 - t) * 14;
        box(x, y, 36, 20, 10, p.line);
        nvgGlobalAlpha(vg, anim("open", closing ? 0 : 1) * Math.max(0, Math.min(1, t)));
        box(x, y, 36, 20, 10, accent());
        nvgGlobalAlpha(vg, anim("open", closing ? 0 : 1));
        box(x + 3 + t * (16 - stretch), y + 3, 14 + stretch, 14, 7, 0xFFFFFFFF);
    }
    private void slider(String label, int value, int min, int max, float x, float y, float w, IntConsumer set) {
        text(label, x, y, 13, p.text);
        text("" + value, x + w - 26, y, 13, p.dim);
        float t = anim("s" + label, (value - min) / (float) (max - min));
        box(x, y + 18, w, 4, 2, p.line);
        box(x, y + 18, w * t, 4, 2, accent());
        box(x + w * t - 7, y + 13, 14, 14, 7, 0xFFFFFFFF);
        DoubleConsumer drag = at -> set.accept((int) Math.round(min + Math.max(0, Math.min(1, (at - x) / w)) * (max - min)));
        hits.add(new Hit(x - 7, y + 10, w + 14, 20, null, drag));
    }

    private void icon(String data, float x, float y, int c) {
        nvgBeginPath(vg);
        for (String part : data.split(";")) {
            String[] n = part.split(",");
            for (int i = 0; i + 1 < n.length; i += 2) {
                float px = x + Integer.parseInt(n[i]) * .7f, py = y + Integer.parseInt(n[i + 1]) * .7f;
                if (i == 0) nvgMoveTo(vg, px, py); else nvgLineTo(vg, px, py);
            }
        }
        nvgLineCap(vg, NVG_ROUND); nvgLineJoin(vg, NVG_ROUND);
        nvgStrokeWidth(vg, 1.5f); nvgStrokeColor(vg, rgba(c)); nvgStroke(vg);
    }
    private static float tabY(int i) { return i < 6 ? 90 + i * 40 : 484 + (i - 6) * 40; }

    // ---- layout on a 920 x 580 canvas ----
    private void layout() {
        p = THEMES[Client.theme];
        int bg = Client.theme == 2 ? (Client.opacity * 180 / 100) << 24 | 0x101216 : p.bg;
        nvgBeginPath(vg);
        nvgRect(vg, -40, -30, 1000, 660);
        nvgRoundedRect(vg, 0, 0, 920, 580, 18);
        nvgPathWinding(vg, NVG_HOLE);
        NVGColor inner = NVGColor.calloc(), outer = NVGColor.calloc();
        nvgRGBA((byte) 0, (byte) 0, (byte) 0, (byte) 120, inner);
        nvgRGBA((byte) 0, (byte) 0, (byte) 0, (byte) 0, outer);
        nvgFillPaint(vg, nvgBoxGradient(vg, 0, 8, 920, 580, 22, 36, inner, outer, paint));
        nvgFill(vg);
        inner.free(); outer.free();
        box(0, 0, 920, 580, 18, bg);
        box(10, 10, 180, 560, 12, p.side);
        outline(0, 0, 920, 580, 18, p.line);

        text("432K", 28, 40, 24, p.text);
        text("BETA RELEASE", 28, 61, 9, p.dim);
        int index = Arrays.asList(TABS).indexOf(tab);
        float pill = anim("side", tabY(index));
        box(20, pill, 160, 34, 8, p.hover);
        box(20, pill + 9, 3, 16, 1.5f, accent());
        for (int i = 0; i < TABS.length; i++) {
            String name = TABS[i];
            float y = tabY(i);
            icon(ICONS[i], 34, y + 9, name.equals(tab) ? accent() : p.dim);
            text(name, 60, y + 17, 14, name.equals(tab) ? p.text : p.dim);
            if (i < 6) text("" + Modules.ALL.stream().filter(m -> m.category.equals(name)).count(), 154, y + 17, 11, p.dim);
            hit(20, y, 160, 34, b -> { tab = name; open = null; binding = null; search = ""; scroll = 0; });
        }

        text(search.isEmpty() ? tab : "Search", 214, 40, 22, p.text);
        if (tab.equals("Appearance")) appearance();
        else if (tab.equals("Configs")) configs();
        else modules();
        inspector();
    }

    private void modules() {
        box(668, 24, 236, 32, 8, p.card);
        outline(668, 24, 236, 32, 8, p.line);
        text(search.isEmpty() ? "Type to search" : search, 680, 40, 13, search.isEmpty() ? p.dim : p.text);
        var list = Modules.ALL.stream().filter(m -> search.isEmpty() ? m.category.equals(tab)
                : m.name.toLowerCase().contains(search.toLowerCase())).toList();
        maxScroll = Math.max(0, (list.size() + 1) / 2 * 68 - 492);
        float smooth = anim("scroll", scroll);
        nvgSave(vg);
        nvgIntersectScissor(vg, 200, 76, 720, 494);
        for (int i = 0; i < list.size(); i++) {
            Module m = list.get(i);
            float x = 208 + i % 2 * 354, y = 78 + i / 2 * 68 - smooth;
            if (y > 570 || y < 16) continue;
            boolean inside = my >= 76 && my < 570, hover = open == null && inside && over(x, y, 342, 60);
            float h = anim(m.name, hover ? 1 : 0);
            box(x, y - h * 2, 342, 60, 10, hover ? p.hover : p.card);
            outline(x, y - h * 2, 342, 60, 10, p.line);
            text(m.name, x + 16, y + 21 - h * 2, 15, p.text);
            text(m.real ? m.description : "Menu only for now", x + 16, y + 41 - h * 2, 11, p.dim);
            toggle(m, m.enabled, x + 290, y + 20 - h * 2);
            if (y > 40 && y < 550) {
                hit(x, Math.max(76, y), 342, 60, b -> { open = m; inspectorScroll = 0; });
                hit(x + 280, Math.max(76, y + 12), 56, 36, b -> { m.toggle(); Client.announce(m); Client.save(); });
            }
        }
        nvgRestore(vg);
    }

    private void appearance() {
        maxScroll = 0;
        text("Theme", 214, 90, 13, p.dim);
        for (int i = 0; i < 4; i++) { int n = i; button(NAMES[i], 214 + i * 172, 104, 160, Client.theme == i, () -> Client.theme = n); }
        text("Accent", 214, 164, 13, p.dim);
        int[] accents = {0x8E939C, 0x5B8CFF, 0x3DC98F, 0xF0A35E, 0xEF6A7A};
        for (int i = 0; i < accents.length; i++) {
            int c = accents[i];
            float x = 214 + i * 38;
            box(x, 178, 26, 26, 13, 0xFF000000 | c);
            if (Client.accent == c) outline(x - 4, 174, 34, 34, 17, p.text);
            hit(x, 178, 26, 26, b -> { Client.accent = c; Client.save(); });
        }
        slider("Menu size %", Client.guiScale, 60, 100, 214, 244, 320, v -> Client.guiScale = v);
        slider("Glass opacity %", Client.opacity, 40, 100, 570, 244, 320, v -> Client.opacity = v);
        slider("Animation speed", Client.anim, 25, 100, 214, 308, 320, v -> Client.anim = v);
        button("Notifications: " + (Client.notify ? "on" : "off"), 214, 368, 332, false, () -> Client.notify = !Client.notify);
        button("Restore modules on start: " + (Client.restore ? "on" : "off"), 558, 368, 332, false, () -> Client.restore = !Client.restore);
    }

    private void configs() {
        maxScroll = 0;
        for (int i = 1; i <= 3; i++) {
            int n = i;
            float y = 24 + i * 60;
            text("Slot " + i + (Client.hasSlot(i) ? "" : " (empty)"), 214, y + 16, 14, p.text);
            button("Save", 460, y, 100, false, () -> Client.saveSlot(n));
            button("Load", 572, y, 100, false, () -> Client.loadSlot(n));
            button("Delete", 684, y, 100, false, () -> Client.deleteSlot(n));
        }
        button("Copy config", 214, 280, 160, false, () -> client.keyboard.setClipboard(Client.snapshot().toString()));
        button("Paste config", 386, 280, 160, false, () -> Client.importText(client.keyboard.getClipboard()));
    }

    private void inspector() {
        if (open != null) shownInspector = open;
        float t = anim("panel", open != null ? 1 : 0);
        Module m = shownInspector;
        if (m == null || t < .01f) return;
        float x = 920 - 320 * t;
        if (open != null) {
            hit(200, 0, 720, 580, b -> { open = null; binding = null; });
            hit(x, 0, 320, 580, b -> {});
        }
        box(x, 0, 320, 580, 18, Client.theme == 2 ? 0xF0171A20 : p.side);
        outline(x, 0, 320, 580, 18, p.line);
        text(m.name, x + 24, 40, 20, p.text);
        text(m.real ? "Works in game" : "Settings preview — module not implemented", x + 24, 66, 11, p.dim);

        float contentHeight = m.sliders.size() * 52f + 54f;
        inspectorMaxScroll = Math.max(0, contentHeight - 430f);
        inspectorScroll = Math.max(0, Math.min(inspectorMaxScroll, inspectorScroll));
        nvgSave(vg);
        nvgIntersectScissor(vg, x + 12, 88, 296, 420);
        float y = 108 - inspectorScroll;
        for (var setting : m.sliders) {
            if (y > 70 && y < 520) {
                if (setting.labels != null) {
                    button(setting.name + ": " + setting.labels[setting.value], x + 24, y - 10, 272, false,
                            () -> { setting.set((setting.value + 1) % setting.labels.length); Client.save(); });
                } else {
                    slider(setting.name, setting.value, setting.min, setting.max, x + 24, y, 272, setting::set);
                }
            }
            y += setting.labels != null ? 44 : 52;
        }
        String key = binding == m ? "Press a key (Esc clears)" : m.key < 0 ? "Keybind: none"
                : "Keybind: " + InputUtil.Type.KEYSYM.createFromCode(m.key).getLocalizedText().getString();
        if (y > 70 && y < 520) button(key, x + 24, y, 272, false, () -> binding = m);
        nvgRestore(vg);
        if (inspectorMaxScroll > 0) text("Scroll for more settings", x + 24, 548, 10, p.dim);
    }

    // ---- NanoVG frame, leaving Minecraft's GL state as it was ----
    public void draw() {
        long now = System.nanoTime();
        dt = Math.min(.05f, (now - last) / 1e9f);
        last = now;
        int w = client.getWindow().getFramebufferWidth(), h = client.getWindow().getFramebufferHeight();

        int fbo = glGetInteger(GL_DRAW_FRAMEBUFFER_BINDING), read = glGetInteger(GL_READ_FRAMEBUFFER_BINDING);
        int program = glGetInteger(GL_CURRENT_PROGRAM), vao = glGetInteger(GL_VERTEX_ARRAY_BINDING), vbo = glGetInteger(GL_ARRAY_BUFFER_BINDING);
        int ubo = glGetInteger(GL_UNIFORM_BUFFER_BINDING), ubo0 = glGetIntegeri(GL_UNIFORM_BUFFER_BINDING, 0);
        long start = glGetInteger64i(GL_UNIFORM_BUFFER_START, 0), size = glGetInteger64i(GL_UNIFORM_BUFFER_SIZE, 0);
        int unit = glGetInteger(GL_ACTIVE_TEXTURE);
        glActiveTexture(GL_TEXTURE0);
        int tex = glGetInteger(GL_TEXTURE_BINDING_2D), sampler = glGetInteger(GL_SAMPLER_BINDING), pbo = glGetInteger(GL_PIXEL_UNPACK_BUFFER_BINDING);
        int[] unpack = {GL_UNPACK_ALIGNMENT, GL_UNPACK_ROW_LENGTH, GL_UNPACK_SKIP_PIXELS, GL_UNPACK_SKIP_ROWS};
        int[] unpacked = Arrays.stream(unpack).map(n -> glGetInteger(n)).toArray();
        int[] caps = {GL_BLEND, GL_CULL_FACE, GL_DEPTH_TEST, GL_SCISSOR_TEST, GL_STENCIL_TEST};
        boolean[] was = new boolean[caps.length];
        for (int i = 0; i < caps.length; i++) was[i] = glIsEnabled(caps[i]);
        int srgb = glGetInteger(GL_BLEND_SRC_RGB), drgb = glGetInteger(GL_BLEND_DST_RGB), sa = glGetInteger(GL_BLEND_SRC_ALPHA), da = glGetInteger(GL_BLEND_DST_ALPHA);
        int[] view = new int[4], mask = new int[4];
        glGetIntegerv(GL_VIEWPORT, view);
        glGetIntegerv(GL_COLOR_WRITEMASK, mask);

        glBindFramebuffer(GL_FRAMEBUFFER, 0);
        glViewport(0, 0, w, h);
        glBindSampler(0, 0);
        glBindBuffer(GL_PIXEL_UNPACK_BUFFER, 0);
        for (int i = 1; i < 4; i++) glPixelStorei(unpack[i], 0);
        glClear(GL_STENCIL_BUFFER_BIT);

        if (vg == 0) create();
        float open01 = anim("open", closing ? 0 : 1);
        scale = Math.min(w / 980f, h / 640f) * Client.guiScale / 100f * (.96f + .04f * open01);
        ox = (w - 920 * scale) / 2; oy = (h - 580 * scale) / 2 + (1 - open01) * 14;
        mx = (mouseX * (float) w / width - ox) / scale; my = (mouseY * (float) h / height - oy) / scale;
        nvgBeginFrame(vg, w, h, 1);
        nvgTranslate(vg, ox, oy);
        nvgScale(vg, scale, scale);
        nvgGlobalAlpha(vg, open01);
        hits.clear();
        layout();
        nvgEndFrame(vg);

        for (int i = 0; i < 4; i++) glPixelStorei(unpack[i], unpacked[i]);
        glBindBuffer(GL_PIXEL_UNPACK_BUFFER, pbo);
        glBindTexture(GL_TEXTURE_2D, tex);
        glBindSampler(0, sampler);
        glActiveTexture(unit);
        glUseProgram(program);
        glBindVertexArray(vao);
        glBindBuffer(GL_ARRAY_BUFFER, vbo);
        if (size > 0) glBindBufferRange(GL_UNIFORM_BUFFER, 0, ubo0, start, size); else glBindBufferBase(GL_UNIFORM_BUFFER, 0, ubo0);
        glBindBuffer(GL_UNIFORM_BUFFER, ubo);
        for (int i = 0; i < caps.length; i++) if (was[i]) glEnable(caps[i]); else glDisable(caps[i]);
        glBlendFuncSeparate(srgb, drgb, sa, da);
        glColorMask(mask[0] != 0, mask[1] != 0, mask[2] != 0, mask[3] != 0);
        glViewport(view[0], view[1], view[2], view[3]);
        glBindFramebuffer(GL_DRAW_FRAMEBUFFER, fbo);
        glBindFramebuffer(GL_READ_FRAMEBUFFER, read);
        if (closing && open01 < .03f) client.setScreen(null);
    }

    private static void create() {
        vg = nvgCreate(NVG_ANTIALIAS | NVG_STENCIL_STROKES);
        color = NVGColor.calloc();
        paint = NVGPaint.calloc();
        try (var in = ClickGui.class.getResourceAsStream("/assets/k432/font/inter.ttf")) {
            byte[] bytes = in.readAllBytes();
            font = MemoryUtil.memAlloc(bytes.length).put(bytes).flip();
        } catch (Exception e) { throw new IllegalStateException("Could not load the menu font", e); }
        if (vg == 0 || nvgCreateFontMem(vg, "ui", font, false) < 0) throw new IllegalStateException("NanoVG did not start");
    }

    // ---- input ----
    private double canvasX(double guiX) { return (guiX * client.getWindow().getFramebufferWidth() / width - ox) / scale; }
    @Override public boolean mouseClicked(Click click, boolean doubled) {
        double x = canvasX(click.x()), y = (click.y() * client.getWindow().getFramebufferHeight() / height - oy) / scale;
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit h = hits.get(i);
            if (x < h.x() || x >= h.x() + h.w() || y < h.y() || y >= h.y() + h.h()) continue;
            if (h.drag() != null) { dragging = h.drag(); dragging.accept(x); }
            else h.click().accept(click.button());
            break;
        }
        return true;
    }
    @Override public boolean mouseDragged(Click click, double dx, double dy) { if (dragging != null) dragging.accept(canvasX(click.x())); return true; }
    @Override public boolean mouseReleased(Click click) { if (dragging != null) Client.save(); dragging = null; return true; }
    @Override public boolean mouseScrolled(double x, double y, double h, double v) {
        if (open != null && mx >= 600) {
            inspectorScroll = Math.max(0, Math.min(inspectorMaxScroll, inspectorScroll - (float) v * 42));
        } else {
            scroll = Math.max(0, Math.min(maxScroll, scroll - (float) v * 48));
        }
        return true;
    }
    @Override public boolean keyPressed(KeyInput in) {
        int k = in.key();
        if (binding != null) { binding.key = k == 256 || k == 344 ? -1 : k; binding = null; Client.save(); return true; }
        if (k == 256 && open != null) { open = null; return true; }
        if (k == 259 && !search.isEmpty()) { search = search.substring(0, search.length() - 1); return true; }
        return super.keyPressed(in);
    }
    @Override public boolean charTyped(CharInput in) {
        if (open == null && search.length() < 24) { search += in.asString(); scroll = 0; if (tab.equals("Appearance") || tab.equals("Configs")) tab = "Combat"; }
        return true;
    }
}
