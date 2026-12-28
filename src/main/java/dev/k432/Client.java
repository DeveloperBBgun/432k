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
    static int accent = 0;
    private final Set<Integer> held = new HashSet<>();

    @Override public void onInitializeClient() {
        load();
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.player == null) return;
            if (pressed(344) && mc.currentScreen == null) mc.setScreen(new ClickGui()); // Right Shift
            for (Module m : Modules.ALL) {
                if (m.key >= 0 && pressed(m.key) && mc.currentScreen == null) { m.toggle(); save(); }
                if (m.enabled) m.tick();
            }
        });
        HudElementRegistry.addLast(Identifier.of("k432", "hud"), (ctx, counter) -> {
            var mc = Module.mc;
            var h = Modules.HUD;
            if (!h.enabled || mc.player == null) return;
            int x = h.x.value, y = h.y.value, c = 0xFF000000 | ClickGui.ACCENTS[accent];
            ctx.drawTextWithShadow(mc.textRenderer, "432k  " + mc.getCurrentFps() + " fps", x, y, c);
            ctx.drawTextWithShadow(mc.textRenderer, String.format("XYZ %.1f %.1f %.1f", mc.player.getX(), mc.player.getY(), mc.player.getZ()), x, y += 11, -1);
            for (Module m : Modules.ALL) if (m.enabled) ctx.drawTextWithShadow(mc.textRenderer, m.name, x, y += 11, c);
        });
    }

    /** True only on the tick a key goes down. */
    private boolean pressed(int key) {
        if (!InputUtil.isKeyPressed(Module.mc.getWindow(), key)) { held.remove(key); return false; }
        return held.add(key);
    }

    static void save() {
        JsonObject root = new JsonObject();
        root.addProperty("accent", accent);
        for (Module m : Modules.ALL) {
            JsonObject o = new JsonObject();
            o.addProperty("enabled", m.enabled);
            o.addProperty("key", m.key);
            for (var s : m.sliders) o.addProperty(s.name, s.value);
            root.add(m.name, o);
        }
        try { Files.writeString(FILE, new GsonBuilder().setPrettyPrinting().create().toJson(root)); }
        catch (Exception e) { LoggerFactory.getLogger("432k").error("Could not save config", e); }
    }

    static void load() {
        if (!Files.exists(FILE)) return;
        try {
            JsonObject root = JsonParser.parseString(Files.readString(FILE)).getAsJsonObject();
            accent = Math.floorMod(root.get("accent").getAsInt(), ClickGui.ACCENTS.length);
            for (Module m : Modules.ALL) {
                JsonObject o = root.getAsJsonObject(m.name);
                if (o == null) continue;
                m.enabled = o.get("enabled").getAsBoolean();
                m.key = o.get("key").getAsInt();
                for (var s : m.sliders) if (o.has(s.name)) s.set(o.get(s.name).getAsInt());
            }
        } catch (Exception e) { LoggerFactory.getLogger("432k").error("Could not load config", e); }
    }
}
