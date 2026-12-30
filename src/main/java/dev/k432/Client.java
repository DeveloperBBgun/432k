package dev.k432;

import com.google.gson.*;
import java.nio.file.*;
import java.util.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.slf4j.LoggerFactory;

public class Client implements ClientModInitializer {
    static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("432k.json");
    static int accent = 0x8E939C, guiScale = 100, anim = 25, opacity = 80, theme = 0;
    static boolean notify = true, restore = true;
    private final Set<Integer> held = new HashSet<>();
    private Set<Integer> keys = new HashSet<>();

    @Override public void onInitializeClient() {
        load();
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.player == null) return;
            if (pressed(344) && mc.currentScreen == null) mc.setScreen(new ClickGui()); // Right Shift
            var down = new HashSet<Integer>();
            for (Module m : Modules.ALL) {
                if (m.key >= 0 && InputUtil.isKeyPressed(mc.getWindow(), m.key)) {
                    down.add(m.key);
                    if (!keys.contains(m.key) && mc.currentScreen == null) { m.toggle(); announce(m); save(); }
                }
                if (m.enabled) m.tick();
            }
            keys = down;
        });
        HudElementRegistry.addLast(Identifier.of("k432", "hud"), (ctx, counter) -> {
            var mc = Module.mc;
            var h = Modules.HUD;
            if (mc.player == null) return;
            int line = 4;
            for (Module m : Modules.ALL) {
                if (!m.enabled || !(m instanceof Extras.Info info)) continue;
                String s = info.line.get();
                if (s.isEmpty()) continue;
                ctx.drawTextWithShadow(mc.textRenderer, s, ctx.getScaledWindowWidth() - mc.textRenderer.getWidth(s) - 4, line, -1);
                line += 11;
            }
            if (!h.enabled) return;
            int x = h.x.value, y = h.y.value, c = 0xFF000000 | accent;
            ctx.drawTextWithShadow(mc.textRenderer, "432k  " + mc.getCurrentFps() + " fps", x, y, c);
            ctx.drawTextWithShadow(mc.textRenderer, String.format("XYZ %.1f %.1f %.1f", mc.player.getX(), mc.player.getY(), mc.player.getZ()), x, y += 11, -1);
            for (Module m : Modules.ALL) if (m.enabled && m.real) ctx.drawTextWithShadow(mc.textRenderer, m.name, x, y += 11, c);
        });
    }

    /** True only on the tick a key goes down. */
    private boolean pressed(int key) {
        if (!InputUtil.isKeyPressed(Module.mc.getWindow(), key)) { held.remove(key); return false; }
        return held.add(key);
    }

    static void announce(Module m) {
        if (notify && Module.mc.player != null) Module.mc.player.sendMessage(
                net.minecraft.text.Text.literal(m.name + (m.enabled ? " enabled" : " disabled") + (m.real ? "" : " (menu only)")), true);
    }

    static JsonObject snapshot() {
        JsonObject root = new JsonObject();
        root.addProperty("glass", accent);
        root.addProperty("guiScale", guiScale);
        root.addProperty("anim", anim);
        root.addProperty("theme", theme);
        root.addProperty("opacity", opacity);
        root.addProperty("notify", notify);
        root.addProperty("restore", restore);
        for (Module m : Modules.ALL) {
            JsonObject o = new JsonObject();
            o.addProperty("enabled", m.enabled);
            o.addProperty("key", m.key);
            for (var s : m.sliders) o.addProperty(s.name, s.value);
            root.add(m.name, o);
        }
        return root;
    }

    static void importText(String text) {
        try {
            JsonObject root = JsonParser.parseString(text).getAsJsonObject();
            if (root.has("glass")) accent = root.get("glass").getAsInt() & 0xFFFFFF;
            if (root.has("guiScale")) guiScale = Math.max(60, Math.min(100, root.get("guiScale").getAsInt()));
            if (root.has("anim")) anim = Math.max(25, Math.min(100, root.get("anim").getAsInt()));
            if (root.has("opacity")) opacity = Math.max(40, Math.min(100, root.get("opacity").getAsInt()));
            if (root.has("theme")) theme = Math.floorMod(root.get("theme").getAsInt(), 4);
            if (root.has("notify")) notify = root.get("notify").getAsBoolean();
            if (root.has("restore")) restore = root.get("restore").getAsBoolean();
            for (Module m : Modules.ALL) {
                JsonObject o = root.getAsJsonObject(m.name);
                if (o == null) continue;
                boolean on = o.get("enabled").getAsBoolean();
                if (on != m.enabled && (Module.mc.player != null || on)) m.toggle();
                m.key = o.get("key").getAsInt();
                for (var s : m.sliders) if (o.has(s.name)) s.set(o.get(s.name).getAsInt());
            }
            save();
        } catch (Exception e) { log(e); }
    }

    private static Path slot(int n) { return FILE.resolveSibling("432k-slot" + n + ".json"); }
    static boolean hasSlot(int n) { return Files.exists(slot(n)); }
    static void saveSlot(int n) { write(slot(n)); }
    static void loadSlot(int n) { try { importText(Files.readString(slot(n))); } catch (Exception e) { log(e); } }
    static void deleteSlot(int n) { try { Files.deleteIfExists(slot(n)); } catch (Exception e) { log(e); } }
    static void save() { write(FILE); }
    private static void write(Path p) { try { Files.writeString(p, snapshot().toString()); } catch (Exception e) { log(e); } }
    private static void log(Exception e) { LoggerFactory.getLogger("432k").error("Config problem", e); }

    static void load() {
        if (!Files.exists(FILE)) return;
        try { importText(Files.readString(FILE)); } catch (Exception e) { log(e); }
        if (!restore) for (Module m : Modules.ALL) m.enabled = false;
    }
}
