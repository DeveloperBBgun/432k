package dev.k432;

import java.util.*;
import net.minecraft.client.MinecraftClient;

public abstract class Module {
    public static final class Slider {
        public final String name; public final int min, max; public int value;
        public String[] labels;
        Slider(String n, int min, int max, int v) { name = n; this.min = min; this.max = max; value = v; }
        public void set(int v) { value = Math.max(min, Math.min(max, v)); }
    }
    public final String name, category, description;
    public final List<Slider> sliders = new ArrayList<>();
    public boolean enabled;
    public int key = -1;
    public boolean real = true;
    protected static final MinecraftClient mc = MinecraftClient.getInstance();

    Module(String n, String c, String d) { name = n; category = c; description = d; }
    Slider slider(String n, int min, int max, int v) { Slider s = new Slider(n, min, max, v); sliders.add(s); return s; }
    public void toggle() { enabled = !enabled; if (!enabled) onDisable(); }
    void tick() {}
    void onDisable() {}
}
