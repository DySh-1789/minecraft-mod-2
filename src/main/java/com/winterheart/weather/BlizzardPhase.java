package com.winterheart.weather;

public enum BlizzardPhase {
    CALM_SNOW(0.15f),
    SNOWFALL(0.50f),
    BLIZZARD(1.00f);

    private final float targetIntensity;

    BlizzardPhase(float targetIntensity) {
        this.targetIntensity = targetIntensity;
    }

    public float getTargetIntensity() {
        return targetIntensity;
    }

    public static BlizzardPhase byOrdinal(int ordinal) {
        BlizzardPhase[] values = values();
        if (ordinal < 0 || ordinal >= values.length) {
            return CALM_SNOW;
        }
        return values[ordinal];
    }
}
