package dev.reflex;

import java.util.ArrayDeque;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.PlayerInfo;
import org.lwjgl.glfw.GLFW;

public final class Hud {
    private static final ArrayDeque<Long> left = new ArrayDeque<>(), right = new ArrayDeque<>();
    private static boolean wasLeft, wasRight;

    public static void render(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.screen instanceof HudEditScreen) return;
        clicks(mc);
        draw(g);
    }

    private static void clicks(Minecraft mc) {
        long w = GLFW.glfwGetCurrentContext(), now = System.currentTimeMillis();
        boolean l = mc.screen == null && GLFW.glfwGetMouseButton(w, 0) == 1;
        boolean r = mc.screen == null && GLFW.glfwGetMouseButton(w, 1) == 1;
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
            if (!e.on) return;
            g.pose().pushMatrix();
            g.pose().translate((float) e.x, (float) e.y);
            g.pose().scale(s, s);
            if (id.equals("Keystrokes")) keys(g);
            else {
                String text = text(id);
                g.fill(0, 0, Minecraft.getInstance().font.width(text) + 8, 12, 0x90101014);
                g.fill(0, 0, 2, 12, c.color());
                g.drawString(Minecraft.getInstance().font, text, 5, 2, 0xFFFFFFFF, true);
            }
            g.pose().popMatrix();
        });
    }

    static int width(String id) {
        return id.equals("Keystrokes") ? 58 : Minecraft.getInstance().font.width(text(id)) + 8;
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
