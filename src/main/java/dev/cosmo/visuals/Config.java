package dev.cosmo.visuals;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Simple JSON config: .minecraft/config/cosmovisuals.json */
public final class Config {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static Config instance = new Config();

    // --- effects ---
    public boolean hitFx = true;      // particles on hit
    public boolean killFx = true;     // big burst when the target dies
    public boolean trail = true;      // particle trail while moving
    public boolean aura = false;      // orbiting particles (third person only)

    // --- HUD ---
    public boolean watermark = true;
    public boolean fpsCounter = true;
    public boolean coords = false;
    public boolean hitMarker = true;

    // --- styles ---
    public int particleStyle = 0;     // see Effects.STYLE_NAMES
    public int quality = 1;           // 0 low, 1 medium, 2 high (particle amount)
    public int crosshair = 3;         // see CosmoHud.CROSSHAIR_NAMES

    public static Config get() {
        return instance;
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("cosmovisuals.json");
    }

    public static void load() {
        Path f = file();
        if (Files.exists(f)) {
            try {
                Config loaded = GSON.fromJson(Files.readString(f), Config.class);
                if (loaded != null) instance = loaded;
            } catch (Exception e) {
                System.err.println("[CosmoVisuals] Could not read config, using defaults: " + e);
            }
        }
        save();
    }

    public static void save() {
        try {
            Files.writeString(file(), GSON.toJson(instance));
        } catch (IOException e) {
            System.err.println("[CosmoVisuals] Could not save config: " + e);
        }
    }
}
