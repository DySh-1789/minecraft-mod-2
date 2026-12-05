package com.frostglow.compat;

import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;

public final class WinterheartBridge {
    private static final Logger LOGGER = LoggerFactory.getLogger("FrostglowWinterheartBridge");

    private static volatile boolean initialized;
    private static volatile boolean available;

    private static volatile MethodHandle getBlizzardIntensity;
    private static volatile MethodHandle getWindX;
    private static volatile MethodHandle getWindZ;
    private static volatile MethodHandle getShelterFactor;
    private static volatile MethodHandle getChill;
    private static volatile MethodHandle getCozy;
    private static volatile MethodHandle isNearHearth;

    private WinterheartBridge() {
    }

    public static final class Snapshot {
        public float blizzardIntensity;
        public float windX;
        public float windZ;
        public float shelterFactor;
        public float chill;
        public float cozy;
        public boolean nearHearth;

        public void reset() {
            blizzardIntensity = 0.0f;
            windX = 0.0f;
            windZ = 0.0f;
            shelterFactor = 0.0f;
            chill = 0.0f;
            cozy = 0.0f;
            nearHearth = false;
        }
    }

    public static synchronized void init() {
        if (initialized) {
            return;
        }
        initialized = true;
        try {
            if (!FabricLoader.getInstance().isModLoaded("winterheart")) {
                available = false;
                return;
            }
            Class<?> stateClass = Class.forName("com.winterheart.client.atmosphere.ClientWinterState");
            MethodHandles.Lookup lookup = MethodHandles.publicLookup();
            getBlizzardIntensity = lookup.unreflect(stateClass.getMethod("getBlizzardIntensity"));
            getWindX = lookup.unreflect(stateClass.getMethod("getWindX"));
            getWindZ = lookup.unreflect(stateClass.getMethod("getWindZ"));
            getShelterFactor = lookup.unreflect(stateClass.getMethod("getShelterFactor"));
            getChill = lookup.unreflect(stateClass.getMethod("getChill"));
            getCozy = lookup.unreflect(stateClass.getMethod("getCozy"));
            isNearHearth = lookup.unreflect(stateClass.getMethod("isNearHearth"));
            available = true;
            LOGGER.info("Detected optional Winterheart integration via MethodHandle reflection.");
        } catch (Throwable ex) {
            clearMethods();
            LOGGER.debug("Winterheart client state not present; running purely standalone: {}", ex.toString());
        }
    }

    private static void clearMethods() {
        available = false;
        getBlizzardIntensity = null;
        getWindX = null;
        getWindZ = null;
        getShelterFactor = null;
        getChill = null;
        getCozy = null;
        isNearHearth = null;
    }

    public static boolean isAvailable() {
        if (!initialized) {
            init();
        }
        return available;
    }

    public static boolean sampleInto(Snapshot out) {
        if (out == null || !isAvailable()) {
            return false;
        }
        try {
            out.blizzardIntensity = clamp01((float) getBlizzardIntensity.invokeExact());
            out.windX = finiteOrZero((float) getWindX.invokeExact());
            out.windZ = finiteOrZero((float) getWindZ.invokeExact());
            out.shelterFactor = clamp01((float) getShelterFactor.invokeExact());
            out.chill = clamp01(((float) getChill.invokeExact()) / 100.0f);
            out.cozy = clamp01(((float) getCozy.invokeExact()) / 100.0f);
            out.nearHearth = (boolean) isNearHearth.invokeExact();
            return true;
        } catch (Throwable ex) {
            LOGGER.warn("Disabling optional Winterheart bridge after reflection error: {}", ex.toString());
            clearMethods();
            out.reset();
            return false;
        }
    }

    private static float finiteOrZero(float v) {
        return Float.isFinite(v) ? v : 0.0f;
    }

    private static float clamp01(float v) {
        if (!Float.isFinite(v)) {
            return 0.0f;
        }
        return Math.max(0.0f, Math.min(1.0f, v));
    }
}
