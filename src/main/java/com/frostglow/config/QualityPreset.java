package com.frostglow.config;

import java.util.Locale;

public enum QualityPreset {
    OFF(0, 0, false, false),
    LOW(2, 4, false, false),
    MEDIUM(3, 8, true, true),
    HIGH(4, 12, true, true);

    private final int bloomLevels;
    private final int maxLights;
    private final boolean sparkleAllowed;
    private final boolean highDetailAurora;

    QualityPreset(int bloomLevels, int maxLights, boolean sparkleAllowed, boolean highDetailAurora) {
        this.bloomLevels = bloomLevels;
        this.maxLights = maxLights;
        this.sparkleAllowed = sparkleAllowed;
        this.highDetailAurora = highDetailAurora;
    }

    public int bloomLevels() {
        return bloomLevels;
    }

    public int maxLights() {
        return maxLights;
    }

    public boolean sparkleAllowed() {
        return sparkleAllowed;
    }

    public boolean highDetailAurora() {
        return highDetailAurora;
    }

    public QualityPreset next() {
        return switch (this) {
            case HIGH -> MEDIUM;
            case MEDIUM -> LOW;
            case LOW -> OFF;
            case OFF -> HIGH;
        };
    }

    public static QualityPreset fromString(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String normalized = raw.trim().toUpperCase(Locale.ROOT);
        for (QualityPreset preset : values()) {
            if (preset.name().equals(normalized)) {
                return preset;
            }
        }
        return null;
    }
}
