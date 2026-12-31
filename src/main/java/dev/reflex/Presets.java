package dev.reflex;

import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.server.level.ParticleStatus;

public final class Presets {
    public static final String[] NAMES = {"POTATO", "LOW", "BALANCED", "HIGH FPS"};

    public static void apply(String name) {
        Options o = Minecraft.getInstance().options;
        switch (name) {
            case "POTATO" -> set(o, 2, 5, ParticleStatus.MINIMAL, CloudStatus.OFF, false, 0.5);
            case "LOW" -> set(o, 6, 5, ParticleStatus.MINIMAL, CloudStatus.OFF, false, 0.75);
            case "BALANCED" -> set(o, 12, 8, ParticleStatus.DECREASED, CloudStatus.FAST, true, 1.0);
            case "HIGH FPS" -> set(o, 8, 5, ParticleStatus.DECREASED, CloudStatus.OFF, false, 0.75);
            default -> { return; }
        }
        Config.get().preset = name;
        o.save();
        Config.save();
    }

    private static void set(Options o, int render, int sim, ParticleStatus particles, CloudStatus clouds,
                            boolean shadows, double entities) {
        o.renderDistance().set(render);
        o.simulationDistance().set(sim);
        o.particles().set(particles);
        o.cloudStatus().set(clouds);
        o.entityShadows().set(shadows);
        o.entityDistanceScaling().set(entities);
        o.enableVsync().set(false);
        o.framerateLimit().set(260);
    }
}
