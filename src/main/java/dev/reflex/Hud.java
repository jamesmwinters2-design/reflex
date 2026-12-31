package dev.reflex;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Hud {
    private static final ArrayDeque<Long> left = new ArrayDeque<>(), right = new ArrayDeque<>();
    private static boolean wasLeft, wasRight;
    private static final Logger LOG = LoggerFactory.getLogger("REFLEX");
    private static final Set<String> broken = new HashSet<>();

    public static void render(GuiGraphics g) {
        if (broken.contains("HUD")) return;
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.options.hideGui || mc.screen instanceof HudEditScreen) return;
            clicks(mc);
            draw(g);
        } catch (RuntimeException | LinkageError t) {
            fail("HUD", t);
        }
    }

    /** A HUD problem must never close the game: log it once and switch that part off. */
    private static void fail(String part, Throwable t) {
        if (!broken.add(part)) return;
        LOG.error("HUD part '{}' failed and is off until restart", part, t);
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.player.displayClientMessage(Component.literal(
                    "[REFLEX] " + part + " hit an error and was turned off. Please send logs/latest.log."), false);
        }
    }

    public static Set<String> broken() { return broken; }

    public static int leftCps() { return left.size(); }

    private static void clicks(Minecraft mc) {
        long now = System.currentTimeMillis();
        boolean l = mc.screen == null && mc.options.keyAttack.isDown();
        boolean r = mc.screen == null && mc.options.keyUse.isDown();
        if (l && !wasLeft) left.add(now);
        if (r && !wasRight) right.add(now);
        wasLeft = l;
        wasRight = r;
        while (!left.isEmpty() && now - left.peek() > 1000) left.poll();
        while (!right.isEmpty() && now - right.peek() > 1000) right.poll();
    }

    static void draw(GuiGraphics g) {
        Config c = Config.get();
        float s = c.hudScale / 100f;
        c.hud.forEach((id, e) -> {
            if (!e.on || broken.contains(id)) return;
            g.pose().pushMatrix();
            try {
                g.pose().translate((float) e.x, (float) e.y);
                g.pose().scale(s, s);
                if (id.equals("Keystrokes")) {
                    keys(g);
                } else {
                    String text = text(id);
                    g.fill(0, 0, Minecraft.getInstance().font.width(text) + 8, 12, 0x90101014);
                    g.fill(0, 0, 2, 12, c.color());
                    g.drawString(Minecraft.getInstance().font, text, 5, 2, 0xFFFFFFFF, true);
                }
            } catch (RuntimeException | LinkageError t) {
                fail(id, t);
            } finally {
                g.pose().popMatrix();
            }
        });
    }

    static int width(String id) {
        if (id.equals("Keystrokes")) return 58;
        return broken.contains(id) ? 0 : Minecraft.getInstance().font.width(text(id)) + 8;
    }

    static int height(String id) { return id.equals("Keystrokes") ? 58 : 12; }

    private static String text(String id) {
        Minecraft mc = Minecraft.getInstance();
        switch (id) {
            case "FPS": return "FPS " + mc.getFps();
            case "CPS": return "CPS " + left.size() + " | " + right.size();
            case "Coordinates": return mc.player == null ? "XYZ"
                    : "XYZ " + mc.player.getBlockX() + " " + mc.player.getBlockY() + " " + mc.player.getBlockZ();
            case "Ping": {
                PlayerInfo info = mc.getConnection() == null || mc.player == null ? null
                        : mc.getConnection().getPlayerInfo(mc.player.getUUID());
                return "Ping " + (info == null ? "-" : info.getLatency() + " ms");
            }
            case "RAM": return "RAM " + ram();
            case "Preset": return "REFLEX " + Config.get().preset;
            default: return id;
        }
    }

    static String ram() {
        Runtime r = Runtime.getRuntime();
        return ((r.totalMemory() - r.freeMemory()) >> 20) + " / " + (r.maxMemory() >> 20) + " MB";
    }

    private static void keys(GuiGraphics g) {
        var o = Minecraft.getInstance().options;
        key(g, "W", 20, 0, 18, o.keyUp.isDown());
        key(g, "A", 0, 20, 18, o.keyLeft.isDown());
        key(g, "S", 20, 20, 18, o.keyDown.isDown());
        key(g, "D", 40, 20, 18, o.keyRight.isDown());
        key(g, "LMB", 0, 40, 28, o.keyAttack.isDown());
        key(g, "RMB", 30, 40, 28, o.keyUse.isDown());
    }

    private static void key(GuiGraphics g, String label, int x, int y, int w, boolean down) {
        g.fill(x, y, x + w, y + 18, down ? Config.get().color() : 0x90101014);
        var font = Minecraft.getInstance().font;
        g.drawString(font, label, x + (w - font.width(label)) / 2, y + 5, 0xFFFFFFFF, false);
    }
}
