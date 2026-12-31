package dev.reflex.test;

import dev.reflex.Config;
import dev.reflex.Hud;
import dev.reflex.HudEditScreen;
import dev.reflex.ReflexScreen;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import org.lwjgl.glfw.GLFW;

public class ReflexClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            context.waitTicks(100);
            context.runOnClient(mc -> {
                for (String id : new String[] {"Ping", "RAM", "Preset"}) Config.get().hud.get(id).on = true;
            });
            context.waitTicks(5);
            context.takeScreenshot("1-hud");

            open(context);
            context.takeScreenshot("2-home");
            click(context, 250, 174); // preset row: CUSTOM -> POTATO
            check(context.computeOnClient(mc -> mc.options.renderDistance().get() == 2), "preset: render distance");
            check(context.computeOnClient(mc -> !mc.options.entityShadows().get()), "preset: entity shadows");

            click(context, 48, 67); // PERFORMANCE
            context.takeScreenshot("3-performance");
            click(context, 48, 89); // HUD
            click(context, 370, 224); // keystrokes toggle
            check(context.computeOnClient(mc -> Config.get().hud.get("Keystrokes").on), "keystrokes toggle");
            context.takeScreenshot("4-hud-tab");
            click(context, 48, 111); // SETTINGS
            context.takeScreenshot("5-settings");
            context.getInput().typeChars("fps");
            context.waitTicks(5);
            context.takeScreenshot("6-search");

            close(context);
            for (int i = 0; i < 3; i++) {
                context.getInput().holdMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
                context.waitTicks(2);
                context.getInput().releaseMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
                context.waitTicks(2);
            }
            check(context.computeOnClient(mc -> Hud.leftCps() > 0), "CPS counts clicks");
            context.takeScreenshot("7-hud-all");

            // drag the FPS counter in the HUD editor
            open(context);
            click(context, 48, 89);
            click(context, 250, 44);
            context.waitForScreen(HudEditScreen.class);
            context.waitTicks(5);
            cursor(context, 8, 8);
            context.getInput().holdMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
            context.waitTicks(3);
            cursor(context, 208, 108);
            context.waitTicks(3);
            context.getInput().releaseMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
            context.waitTicks(3);
            context.takeScreenshot("8-hud-editor");
            close(context);
            check(context.computeOnClient(mc -> Hud.broken().isEmpty()), "no HUD errors");

            // settings survive a reload, and a corrupt file falls back to defaults
            context.runOnClient(mc -> {
                Config.load();
                check(Config.get().preset.equals("POTATO"), "saved preset");
                check(Config.get().hud.get("FPS").x > 150, "saved HUD position");
                Path file = FabricLoader.getInstance().getConfigDir().resolve("reflex.json");
                try {
                    Files.writeString(file, "{ not json");
                } catch (java.io.IOException e) {
                    throw new AssertionError(e);
                }
                Config.load();
                check(Config.get().preset.equals("CUSTOM") && Config.get().menuKey == GLFW.GLFW_KEY_LEFT_ALT,
                        "corrupt config fallback");
            });
        }
    }

    private static void open(ClientGameTestContext context) {
        context.getInput().pressKey(GLFW.GLFW_KEY_LEFT_ALT);
        context.waitForScreen(ReflexScreen.class);
        context.waitTicks(10);
    }

    private static void close(ClientGameTestContext context) {
        context.getInput().pressKey(GLFW.GLFW_KEY_LEFT_ALT);
        context.waitForScreen(null);
        context.waitTicks(10);
    }

    /** Move the mouse to a point given in GUI coordinates. */
    private static void cursor(ClientGameTestContext context, double x, double y) {
        double ratio = context.computeOnClient(
                mc -> mc.getWindow().getScreenWidth() / (double) mc.getWindow().getGuiScaledWidth());
        context.getInput().setCursorPos(x * ratio, y * ratio);
    }

    /** Click a point given in the menu's own 400x240 coordinates. */
    private static void click(ClientGameTestContext context, int x, int y) {
        double[] point = context.computeOnClient(mc -> {
            float s = Math.min(Config.get().menuScale / 100f,
                    Math.min(mc.screen.width / 400f, mc.screen.height / 240f));
            return new double[] {(mc.screen.width - 400 * s) / 2 + x * s, (mc.screen.height - 240 * s) / 2 + y * s};
        });
        cursor(context, point[0], point[1]);
        context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        context.waitTicks(5);
    }

    private static void check(boolean ok, String what) {
        if (!ok) throw new AssertionError("REFLEX test failed: " + what);
        System.out.println("[REFLEX-TEST] ok: " + what);
    }
}
