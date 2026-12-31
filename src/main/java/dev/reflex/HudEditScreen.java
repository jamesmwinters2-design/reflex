package dev.reflex;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class HudEditScreen extends Screen {
    private Config.Element dragging;
    private String id;
    private double dx, dy;

    public HudEditScreen() { super(Component.literal("REFLEX HUD Editor")); }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        g.fill(0, 0, width, height, 0x60000000);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        Hud.draw(g);
        g.drawCenteredString(font, "Drag HUD elements. Press Esc to save.", width / 2, height / 2, 0xFFFFFFFF);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        float s = Config.get().hudScale / 100f;
        for (var entry : Config.get().hud.entrySet()) {
            Config.Element e = entry.getValue();
            if (e.on && event.x() >= e.x && event.x() < e.x + Hud.width(entry.getKey()) * s
                    && event.y() >= e.y && event.y() < e.y + Hud.height(entry.getKey()) * s) {
                dragging = e;
                id = entry.getKey();
                dx = event.x() - e.x;
                dy = event.y() - e.y;
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double moveX, double moveY) {
        if (dragging == null) return false;
        float s = Config.get().hudScale / 100f;
        dragging.x = (int) Math.max(0, Math.min(width - Hud.width(id) * s, event.x() - dx));
        dragging.y = (int) Math.max(0, Math.min(height - Hud.height(id) * s, event.y() - dy));
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        dragging = null;
        return true;
    }

    @Override
    public void onClose() {
        minecraft.setScreen(new ReflexScreen());
    }

    @Override
    public void removed() { Config.save(); }

    @Override
    public boolean isPauseScreen() { return false; }
}
