package dev.reflex;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import net.minecraft.SharedConstants;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Options;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ParticleStatus;
import org.lwjgl.glfw.GLFW;

public class ReflexScreen extends Screen {
    private static final String[] TABS = {"HOME", "PERFORMANCE", "HUD", "SETTINGS"};
    private static final int W = 400, H = 240, ROW = 26, LIST_Y = 34;
    private static int tab;

    /** One setting: a label, a description, a value on the right, and what a click does. */
    private record Row(String tab, String name, String help, Supplier<String> value,
                       BooleanSupplier toggle, IntSupplier get, IntConsumer set, int min, int max,
                       Consumer<Integer> click) {}

    private final List<Row> rows = new ArrayList<>();
    private final long opened = System.currentTimeMillis();
    private String search = "";
    private int scroll;
    private boolean binding;
    private long typingFrom = System.currentTimeMillis() + 100;
    private Row sliding;
    private String gpu = "Unknown";

    public ReflexScreen() { super(Component.literal("REFLEX")); }

    public boolean isBinding() { return binding; }

    @Override
    protected void init() {
        try { gpu = RenderSystem.getDevice().getRenderer(); } catch (RuntimeException | LinkageError ignored) {}
        rows.clear();
        Options o = minecraft.options;
        Config c = Config.get();

        info("HOME", "FPS", "Live frame rate", () -> "" + minecraft.getFps());
        info("HOME", "Minecraft", "Game version", () -> SharedConstants.getCurrentVersion().name());
        info("HOME", "RAM", "Java memory in use / limit", Hud::ram);
        info("HOME", "CPU", "Logical cores available",
                () -> Runtime.getRuntime().availableProcessors() + " threads");
        info("HOME", "GPU", "Graphics renderer", () -> gpu);
        action("HOME", "Preset", "Click to cycle performance presets", () -> c.preset, b -> nextPreset(b));

        action("PERFORMANCE", "Preset", "POTATO, LOW, BALANCED, HIGH FPS. Any edit = CUSTOM",
                () -> c.preset, b -> nextPreset(b));
        slider("PERFORMANCE", "Render distance", "Chunks drawn around you",
                () -> o.renderDistance().get(), v -> { o.renderDistance().set(v); custom(); }, 2, 32);
        slider("PERFORMANCE", "Simulation distance", "Chunks that tick",
                () -> o.simulationDistance().get(), v -> { o.simulationDistance().set(v); custom(); }, 5, 32);
        slider("PERFORMANCE", "Max FPS", "260 = unlimited",
                () -> o.framerateLimit().get(), v -> { o.framerateLimit().set(v / 10 * 10); custom(); }, 10, 260);
        toggle("PERFORMANCE", "VSync", "Sync frames to your monitor",
                () -> o.enableVsync().get(), () -> { o.enableVsync().set(!o.enableVsync().get()); custom(); });
        slider("PERFORMANCE", "Entity distance %", "How far entities are drawn",
                () -> (int) Math.round(o.entityDistanceScaling().get() * 100),
                v -> { o.entityDistanceScaling().set(v / 25 * 25 / 100.0); custom(); }, 50, 500);
        toggle("PERFORMANCE", "Entity shadows", "Shadows under entities",
                () -> o.entityShadows().get(), () -> { o.entityShadows().set(!o.entityShadows().get()); custom(); });
        action("PERFORMANCE", "Particles", "Amount of particles", () -> o.particles().get().name(), b -> {
            ParticleStatus[] v = ParticleStatus.values();
            o.particles().set(v[Math.floorMod(o.particles().get().ordinal() + dir(b), v.length)]);
            custom();
        });
        action("PERFORMANCE", "Clouds", "Cloud rendering", () -> o.cloudStatus().get().name(), b -> {
            CloudStatus[] v = CloudStatus.values();
            o.cloudStatus().set(v[Math.floorMod(o.cloudStatus().get().ordinal() + dir(b), v.length)]);
            custom();
        });
        toggle("PERFORMANCE", "Background limit", "Cap FPS while the window is unfocused",
                () -> c.limitBackground, () -> c.limitBackground = !c.limitBackground);
        slider("PERFORMANCE", "Background FPS", "Cap used by the background limit",
                () -> c.backgroundFps, v -> c.backgroundFps = v, 10, 120);

        action("HUD", "Edit positions", "Drag elements around the screen", () -> "OPEN",
                b -> minecraft.setScreen(new HudEditScreen()));
        c.hud.forEach((id, e) -> toggle("HUD", id, "Show " + id + " on screen", () -> e.on, () -> e.on = !e.on));
        slider("HUD", "HUD size %", "Scale of all HUD elements", () -> c.hudScale, v -> c.hudScale = v, 50, 200);

        action("SETTINGS", "Menu key", "Click, then press a key (Esc cancels)",
                () -> binding ? "PRESS A KEY" : keyName(c.menuKey), b -> binding = true);
        action("SETTINGS", "Accent color", "Menu and HUD highlight",
                () -> Config.ACCENT_NAMES[c.accent],
                b -> c.accent = Math.floorMod(c.accent + dir(b), Config.ACCENTS.length));
        slider("SETTINGS", "Menu size %", "Scale of this menu", () -> c.menuScale, v -> c.menuScale = v, 60, 130);
        toggle("SETTINGS", "Animations", "Slide-in when the menu opens",
                () -> c.animations, () -> c.animations = !c.animations);
        action("SETTINGS", "Save config", "Also saved automatically on close", () -> "SAVE", b -> Config.save());
        action("SETTINGS", "Load config", "Reload config/reflex.json", () -> "LOAD",
                b -> { Config.load(); rebuildWidgets(); });
        action("SETTINGS", "Reset", "Restore REFLEX defaults", () -> "RESET",
                b -> { Config.reset(); rebuildWidgets(); });
    }

    private void info(String t, String n, String h, Supplier<String> v) {
        rows.add(new Row(t, n, h, v, null, null, null, 0, 0, null));
    }

    private void action(String t, String n, String h, Supplier<String> v, Consumer<Integer> click) {
        rows.add(new Row(t, n, h, v, null, null, null, 0, 0, click));
    }

    private void toggle(String t, String n, String h, BooleanSupplier state, Runnable flip) {
        rows.add(new Row(t, n, h, null, state, null, null, 0, 0, b -> flip.run()));
    }

    private void slider(String t, String n, String h, IntSupplier get, IntConsumer set, int min, int max) {
        rows.add(new Row(t, n, h, null, null, get, set, min, max, null));
    }

    private static int dir(int button) { return button == 1 ? -1 : 1; }

    private void custom() { Config.get().preset = "CUSTOM"; }

    private void nextPreset(int button) {
        int i = List.of(Presets.NAMES).indexOf(Config.get().preset);
        int next = i < 0 ? 0 : Math.floorMod(i + dir(button), Presets.NAMES.length);
        Presets.apply(Presets.NAMES[next]);
    }

    private static String keyName(int key) {
        return InputConstants.Type.KEYSYM.getOrCreate(key).getDisplayName().getString().toUpperCase(Locale.ROOT);
    }

    private List<Row> visible() {
        String q = search.toLowerCase(Locale.ROOT);
        return rows.stream().filter(r -> q.isEmpty()
                ? r.tab.equals(TABS[tab])
                : (r.name + " " + r.help).toLowerCase(Locale.ROOT).contains(q)).toList();
    }

    private float scale() {
        return Math.min(Config.get().menuScale / 100f, Math.min(width / (float) W, height / (float) H));
    }

    private double localX(double x) { return (x - (width - W * scale()) / 2) / scale(); }

    private double localY(double y) { return (y - (height - H * scale()) / 2) / scale(); }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        g.fill(0, 0, width, height, 0x90000000);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        Config c = Config.get();
        float t = c.animations ? Math.min(1f, (System.currentTimeMillis() - opened) / 160f) : 1f;
        float slide = (1 - t) * (1 - t) * 24;
        float s = scale();
        g.pose().pushMatrix();
        g.pose().translate((width - W * s) / 2f, (height - H * s) / 2f + slide);
        g.pose().scale(s, s);

        panel(g, 0, 0, W, H, 0xF20E0F13);
        panel(g, 0, 0, 96, H, 0xFF15171D);
        g.drawString(font, "REFLEX", 14, 12, c.color(), false);
        g.fill(14, 23, 60, 24, c.color());
        for (int i = 0; i < TABS.length; i++) {
            boolean active = i == tab && search.isEmpty();
            int y = 36 + i * 22;
            if (active) panel(g, 6, y, 84, 18, 0xFF22262F);
            if (active) g.fill(6, y + 3, 8, y + 15, c.color());
            g.drawString(font, TABS[i], 14, y + 5, active ? 0xFFFFFFFF : 0xFF8A909C, false);
        }

        panel(g, 104, 8, W - 112, 18, 0xFF1A1D24);
        g.drawString(font, search.isEmpty() ? "Type to search..." : search + "_", 112, 13,
                search.isEmpty() ? 0xFF6B7280 : 0xFFFFFFFF, false);

        g.enableScissor(100, LIST_Y, W, H - 6);
        int y = LIST_Y - scroll;
        for (Row r : visible()) {
            panel(g, 104, y, W - 112, ROW - 3, 0xFF171A21);
            g.drawString(font, r.name, 112, y + 3, 0xFFFFFFFF, false);
            g.pose().pushMatrix();
            g.pose().translate(112f, (float) (y + 14));
            g.pose().scale(0.75f, 0.75f);
            g.drawString(font, r.help, 0, 0, 0xFF7D8491, false);
            g.pose().popMatrix();
            if (r.toggle != null) {
                boolean on = r.toggle.getAsBoolean();
                panel(g, W - 40, y + 6, 24, 11, on ? c.color() : 0xFF3A3F4B);
                panel(g, on ? W - 27 : W - 39, y + 7, 9, 9, on && c.accent == 5 ? 0xFF15171D : 0xFFFFFFFF);
            } else if (r.get != null) {
                int v = r.get.getAsInt();
                int fill = Math.round(90f * (Math.max(r.min, Math.min(r.max, v)) - r.min) / (r.max - r.min));
                g.drawString(font, "" + v, W - 112 - font.width("" + v), y + 7, 0xFFFFFFFF, false);
                g.fill(W - 106, y + 10, W - 16, y + 13, 0xFF3A3F4B);
                g.fill(W - 106, y + 10, W - 106 + fill, y + 13, c.color());
                g.fill(W - 108 + fill, y + 7, W - 104 + fill, y + 16, 0xFFFFFFFF);
            } else {
                String v = font.plainSubstrByWidth(r.value.get(), 180);
                g.drawString(font, v, W - 16 - font.width(v), y + 7,
                        r.click == null ? 0xFFB6BDC9 : c.color(), false);
            }
            y += ROW;
        }
        g.disableScissor();
        g.pose().popMatrix();
    }

    /** Rectangle with softened corners. */
    private static void panel(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x + 2, y, x + w - 2, y + 1, color);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, color);
        g.fill(x, y + 2, x + w, y + h - 2, color);
        g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, color);
        g.fill(x + 2, y + h - 1, x + w - 2, y + h, color);
    }

    private void slide(Row r, double x) {
        double p = Math.max(0, Math.min(1, (x - (W - 106)) / 90.0));
        r.set.accept(r.min + (int) Math.round(p * (r.max - r.min)));
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double x = localX(event.x()), y = localY(event.y());
        for (int i = 0; i < TABS.length; i++) {
            if (x >= 6 && x < 90 && y >= 36 + i * 22 && y < 54 + i * 22) {
                tab = i;
                scroll = 0;
                search = "";
                return true;
            }
        }
        if (x < 104 || x >= W - 8 || y < LIST_Y || y >= H - 6) return false;
        List<Row> list = visible();
        int index = (int) ((y - LIST_Y + scroll) / ROW);
        if (index >= list.size()) return false;
        Row r = list.get(index);
        if (r.set != null) {
            if (x >= W - 110) {
                sliding = r;
                slide(r, x);
            }
        } else if (r.click != null) {
            r.click.accept(event.button());
        }
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double moveX, double moveY) {
        if (sliding == null) return false;
        slide(sliding, localX(event.x()));
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        sliding = null;
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int max = Math.max(0, visible().size() * ROW - (H - 6 - LIST_Y));
        scroll = Math.max(0, Math.min(max, scroll - (int) (scrollY * ROW)));
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (binding) {
            if (event.key() != GLFW.GLFW_KEY_ESCAPE) Config.get().menuKey = event.key();
            binding = false;
            typingFrom = System.currentTimeMillis() + 100;
            return true;
        }
        if (event.key() == GLFW.GLFW_KEY_BACKSPACE && !search.isEmpty()) {
            search = search.substring(0, search.length() - 1);
            scroll = 0;
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (!binding && System.currentTimeMillis() >= typingFrom && search.length() < 24) {
            search += event.codepointAsString();
            scroll = 0;
        }
        return true;
    }

    @Override
    public void removed() {
        minecraft.options.save();
        Config.save();
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
