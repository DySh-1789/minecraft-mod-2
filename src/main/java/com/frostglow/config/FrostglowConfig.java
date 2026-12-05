package com.frostglow.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class FrostglowConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger("FrostglowConfig");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static volatile FrostglowConfig instance = new FrostglowConfig();

    public boolean enabled = true;
    public QualityPreset preset = QualityPreset.HIGH;

    public boolean auroraEnabled = true;
    public boolean auroraEverywhere = true;
    public float auroraIntensity = 0.85f;

    public boolean bloomEnabled = true;
    public float bloomIntensity = 0.42f;
    public float bloomThreshold = 0.82f;

    public boolean volumetricMistEnabled = true;
    public float mistIntensity = 0.65f;

    public boolean dynamicWarmLightsEnabled = true;
    public float warmLightIntensity = 0.75f;

    public boolean colorGradingEnabled = true;
    public float gradingIntensity = 0.65f;

    public boolean frostVignetteEnabled = true;
    public float frostIntensity = 0.75f;

    public boolean snowSparkleEnabled = true;
    public float sparkleIntensity = 0.45f;

    public boolean yieldToIrisShaders = true;
    public boolean winterheartIntegration = true;

    public float effectScale = 1.0f;

    private transient QualityPreset lastActivePreset = QualityPreset.HIGH;

    public FrostglowConfig() {
        sanitize();
    }

    public static FrostglowConfig get() {
        return instance;
    }

    public static void set(FrostglowConfig config) {
        if (config == null) {
            instance = new FrostglowConfig();
        } else {
            config.sanitize();
            instance = config;
        }
    }

    public boolean isActive() {
        return enabled && preset != null && preset != QualityPreset.OFF;
    }

    public void setPreset(QualityPreset newPreset) {
        if (newPreset == null) {
            return;
        }
        if (newPreset != QualityPreset.OFF) {
            lastActivePreset = newPreset;
            enabled = true;
        } else {
            enabled = false;
        }
        preset = newPreset;
        sanitize();
    }

    public boolean toggleEnabled() {
        if (isActive()) {
            if (preset != null && preset != QualityPreset.OFF) {
                lastActivePreset = preset;
            }
            enabled = false;
        } else {
            enabled = true;
            if (preset == null || preset == QualityPreset.OFF) {
                preset = (lastActivePreset != null && lastActivePreset != QualityPreset.OFF)
                        ? lastActivePreset
                        : QualityPreset.HIGH;
            }
        }
        sanitize();
        return isActive();
    }

    public void sanitize() {
        if (preset == null) {
            preset = QualityPreset.HIGH;
        }
        if (preset != QualityPreset.OFF) {
            lastActivePreset = preset;
        } else if (lastActivePreset == null || lastActivePreset == QualityPreset.OFF) {
            lastActivePreset = QualityPreset.HIGH;
        }
        auroraIntensity = clampFinite(auroraIntensity, 0.0f, 1.0f, 0.85f);
        bloomIntensity = clampFinite(bloomIntensity, 0.0f, 1.0f, 0.42f);
        bloomThreshold = clampFinite(bloomThreshold, 0.1f, 2.0f, 0.82f);
        mistIntensity = clampFinite(mistIntensity, 0.0f, 1.0f, 0.65f);
        warmLightIntensity = clampFinite(warmLightIntensity, 0.0f, 1.0f, 0.75f);
        gradingIntensity = clampFinite(gradingIntensity, 0.0f, 1.0f, 0.65f);
        frostIntensity = clampFinite(frostIntensity, 0.0f, 1.0f, 0.75f);
        sparkleIntensity = clampFinite(sparkleIntensity, 0.0f, 1.0f, 0.45f);
        effectScale = clampFinite(effectScale, 0.5f, 1.0f, 1.0f);
    }

    private static float clampFinite(float value, float min, float max, float fallback) {
        if (!Float.isFinite(value)) {
            return fallback;
        }
        return Math.max(min, Math.min(max, value));
    }

    public static Path resolveDefaultPath() {
        try {
            return FabricLoader.getInstance().getConfigDir().resolve("frostglow.json");
        } catch (Throwable ignored) {
            return Path.of("config", "frostglow.json");
        }
    }

    public static FrostglowConfig load(Path path) {
        FrostglowConfig loaded = null;
        if (path != null && Files.isRegularFile(path)) {
            try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                loaded = GSON.fromJson(reader, FrostglowConfig.class);
            } catch (Exception ex) {
                LOGGER.warn("Failed to parse config at {}, recreating defaults: {}", path, ex.getMessage());
            }
        }
        if (loaded == null) {
            loaded = new FrostglowConfig();
            if (path != null) {
                save(loaded, path);
            }
        } else {
            loaded.sanitize();
        }
        return loaded;
    }

    public static void save(Path path) {
        save(get(), path);
    }

    public static void save(FrostglowConfig config, Path path) {
        if (path == null || config == null) {
            return;
        }
        config.sanitize();
        try {
            Path parent = path.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
                GSON.toJson(config, writer);
            }
        } catch (IOException ex) {
            LOGGER.warn("Failed to save Frostglow config to {}: {}", path, ex.getMessage());
        }
    }

    public static void loadDefault() {
        set(load(resolveDefaultPath()));
    }

    public static void saveDefault() {
        save(resolveDefaultPath());
    }
}
