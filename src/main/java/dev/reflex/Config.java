package dev.reflex;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;

public class Config {
    public static class Element {
        public boolean on;
        public int x, y;
        Element() {}
        Element(boolean on, int x, int y) { this.on = on; this.x = x; this.y = y; }
    }

    public int menuKey = 342; // GLFW Left Alt
    public String preset = "CUSTOM";
    public boolean limitBackground = true;
    public int backgroundFps = 30;
    public int accent = 0;
    public int menuScale = 100;
    public int hudScale = 100;
    public boolean animations = true;
    public Map<String, Element> hud = new LinkedHashMap<>();

    public static final int[] ACCENTS = {0xFF1E90FF, 0xFF00E5FF, 0xFF7C4DFF, 0xFF00E676, 0xFFFF5252, 0xFFFFFFFF};
    public static final String[] ACCENT_NAMES = {"Electric Blue", "Cyan", "Violet", "Green", "Red", "White"};

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static Config instance;

    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("reflex.json"); }

    public static Config get() {
        if (instance == null) load();
        return instance;
    }

    public static void load() {
        Config c = null;
        try {
            if (Files.exists(file())) c = GSON.fromJson(Files.readString(file()), Config.class);
        } catch (Exception e) {
            System.err.println("[REFLEX] Config unreadable, using defaults: " + e);
        }
        instance = c == null ? new Config() : c;
        instance.repair();
    }

    private void repair() {
        if (preset == null) preset = "CUSTOM";
        if (hud == null) hud = new LinkedHashMap<>();
        hud.values().removeIf(v -> v == null);
        String[] ids = {"FPS", "CPS", "Coordinates", "Ping", "RAM", "Preset", "Keystrokes"};
        for (int i = 0; i < ids.length; i++) hud.putIfAbsent(ids[i], new Element(i < 3, 4, 4 + i * 14));
        accent = Math.floorMod(accent, ACCENTS.length);
        menuScale = Math.max(60, Math.min(130, menuScale));
        hudScale = Math.max(50, Math.min(200, hudScale));
        backgroundFps = Math.max(10, Math.min(120, backgroundFps));
    }

    public int color() { return ACCENTS[accent]; }

    public static void save() {
        try {
            Files.writeString(file(), GSON.toJson(get()));
        } catch (Exception e) {
            System.err.println("[REFLEX] Could not save config: " + e);
        }
    }

    public static void reset() {
        instance = new Config();
        instance.repair();
        save();
    }
}
