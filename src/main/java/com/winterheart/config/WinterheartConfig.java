package com.winterheart.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.winterheart.WinterheartMod;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public class WinterheartConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static volatile WinterheartConfig instance = new WinterheartConfig();
    private static volatile Path configPath;

    private static volatile boolean serverSynced = false;
    private static volatile boolean syncedEternalWinter = true;
    private static volatile boolean syncedBlizzards = true;
    private static volatile boolean syncedFootprints = true;
    private static volatile boolean syncedThermalComfort = true;

    public boolean eternalWinterEnabled = true;
    public boolean replaceWarmBiomes = true;
    public boolean blizzardsEnabled = true;
    public int minCalmTicks = 12000;
    public int maxCalmTicks = 24000;
    public int minBlizzardTicks = 3600;
    public int maxBlizzardTicks = 7200;
    public boolean snowdriftAccumulationEnabled = true;
    public int maxBlizzardSnowLayers = 5;
    public boolean thermalComfortEnabled = true;
    public boolean footprintsEnabled = true;
    public float windSoundVolume = 0.85f;

    public static WinterheartConfig get() {
        return instance;
    }

    public static void setInstance(WinterheartConfig config) {
        if (config != null) {
            config.validate();
            instance = config;
        }
    }

    public static void setConfigPath(Path path) {
        configPath = path;
    }

    public static WinterheartConfig reloadFromDisk() {
        Path p = configPath;
        if (p != null) {
            WinterheartConfig loaded = loadFromPath(p);
            setInstance(loaded);
            return loaded;
        }
        return instance;
    }

    public static void applyServerSync(boolean eternalWinter, boolean blizzards, boolean footprints, boolean thermalComfort) {
        syncedEternalWinter = eternalWinter;
        syncedBlizzards = blizzards;
        syncedFootprints = footprints;
        syncedThermalComfort = thermalComfort;
        serverSynced = true;
    }

    public static void clearServerSync() {
        serverSynced = false;
    }

    public static boolean isEternalWinterActive() {
        return serverSynced ? syncedEternalWinter : instance.eternalWinterEnabled;
    }

    public static boolean areBlizzardsActive() {
        return serverSynced ? syncedBlizzards : instance.blizzardsEnabled;
    }

    public static boolean areFootprintsActive() {
        return serverSynced ? syncedFootprints : instance.footprintsEnabled;
    }

    public static boolean isThermalComfortActive() {
        return serverSynced ? syncedThermalComfort : instance.thermalComfortEnabled;
    }

    public void validate() {
        if (minCalmTicks < 200) minCalmTicks = 200;
        if (maxCalmTicks < minCalmTicks) maxCalmTicks = minCalmTicks;
        if (minBlizzardTicks < 200) minBlizzardTicks = 200;
        if (maxBlizzardTicks < minBlizzardTicks) maxBlizzardTicks = minBlizzardTicks;
        if (maxBlizzardSnowLayers < 1) maxBlizzardSnowLayers = 1;
        if (maxBlizzardSnowLayers > 7) maxBlizzardSnowLayers = 7;
        if (!Float.isFinite(windSoundVolume)) windSoundVolume = 0.85f;
        if (windSoundVolume < 0.0f) windSoundVolume = 0.0f;
        if (windSoundVolume > 2.0f) windSoundVolume = 2.0f;
    }

    public static WinterheartConfig loadFromPath(Path path) {
        if (Files.exists(path)) {
            try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                WinterheartConfig loaded = GSON.fromJson(reader, WinterheartConfig.class);
                if (loaded != null) {
                    loaded.validate();
                    return loaded;
                }
            } catch (Exception e) {
                WinterheartMod.LOGGER.warn("Failed to read Winterheart config at {}, recreating defaults", path, e);
            }
        }
        WinterheartConfig defaults = new WinterheartConfig();
        defaults.validate();
        saveToPath(path, defaults);
        return defaults;
    }

    public static void saveToPath(Path path, WinterheartConfig config) {
        try {
            if (path.getParent() != null) {
                Files.createDirectories(path.getParent());
            }
            try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
                GSON.toJson(config, writer);
            }
        } catch (IOException e) {
            WinterheartMod.LOGGER.warn("Failed to save Winterheart config to {}", path, e);
        }
    }
}
