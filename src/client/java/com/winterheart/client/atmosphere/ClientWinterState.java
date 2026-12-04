package com.winterheart.client.atmosphere;

import com.winterheart.weather.BlizzardPhase;

public final class ClientWinterState {
    private static BlizzardPhase blizzardPhase = BlizzardPhase.CALM_SNOW;
    private static float blizzardIntensity = 0.15f;
    private static float windX = 0.7f;
    private static float windZ = 0.7f;

    private static float chill = 0.0f;
    private static float cozy = 0.0f;
    private static boolean serverSheltered = false;
    private static boolean nearHearth = false;

    private static float shelterFactor = 0.0f;

    private ClientWinterState() {
    }

    public static void updateBlizzard(int phaseOrdinal, float intensity, float wx, float wz) {
        blizzardPhase = BlizzardPhase.byOrdinal(phaseOrdinal);
        blizzardIntensity = Math.max(0.0f, Math.min(1.0f, intensity));
        windX = wx;
        windZ = wz;
    }

    public static void updateThermal(float newChill, float newCozy, boolean sheltered, boolean hearth) {
        chill = Math.max(0.0f, Math.min(100.0f, newChill));
        cozy = Math.max(0.0f, Math.min(100.0f, newCozy));
        serverSheltered = sheltered;
        nearHearth = hearth;
    }

    public static void setShelterFactor(float factor) {
        shelterFactor = Math.max(0.0f, Math.min(1.0f, factor));
    }

    public static void reset() {
        blizzardPhase = BlizzardPhase.CALM_SNOW;
        blizzardIntensity = 0.15f;
        windX = 0.7f;
        windZ = 0.7f;
        chill = 0.0f;
        cozy = 0.0f;
        serverSheltered = false;
        nearHearth = false;
        shelterFactor = 0.0f;
    }

    public static BlizzardPhase getBlizzardPhase() {
        return blizzardPhase;
    }

    public static float getBlizzardIntensity() {
        return blizzardIntensity;
    }

    public static float getWindX() {
        return windX;
    }

    public static float getWindZ() {
        return windZ;
    }

    public static float getChill() {
        return chill;
    }

    public static float getCozy() {
        return cozy;
    }

    public static boolean isServerSheltered() {
        return serverSheltered;
    }

    public static boolean isNearHearth() {
        return nearHearth;
    }

    public static float getShelterFactor() {
        return shelterFactor;
    }
}
