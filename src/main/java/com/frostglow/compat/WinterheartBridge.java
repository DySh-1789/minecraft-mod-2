package com.frostglow.compat;

import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Method;

public final class WinterheartBridge {
    private static final Logger LOGGER = LoggerFactory.getLogger("FrostglowWinterheartBridge");

    private static volatile boolean initialized;
    private static volatile boolean available;

    private static volatile Method getBlizzardIntensity;
    private static volatile Method getWindX;
    private static volatile Method getWindZ;
    private static volatile Method getShelterFactor;
    private static volatile Method getChill;
    private static volatile Method getCozy;
    private static volatile Method isNearHearth;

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
            getBlizzardIntensity = stateClass.getMethod("getBlizzardIntensity");
            getWindX = stateClass.getMethod("getWindX");
            getWindZ = stateClass.getMethod("getWindZ");
            getShelterFactor = stateClass.getMethod("getShelterFactor");
            getChill = stateClass.getMethod("getChill");
            getCozy = stateClass.getMethod("getCozy");
            isNearHearth = stateClass.getMethod("isNearHearth");
            available = true;
            LOGGER.info("Detected optional Winterheart integration via reflection.");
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
            out.blizzardIntensity = clamp01(invokeFloat(getBlizzardIntensity));
            out.windX = finiteOrZero(invokeFloat(getWindX));
            out.windZ = finiteOrZero(invokeFloat(getWindZ));
            out.shelterFactor = clamp01(invokeFloat(getShelterFactor));
            out.chill = clamp01(invokeFloat(getChill) / 100.0f);
            out.cozy = clamp01(invokeFloat(getCozy) / 100.0f);
            Object hearth = isNearHearth.invoke(null);
            out.nearHearth = hearth instanceof Boolean b && b;
            return true;
        } catch (Throwable ex) {
            LOGGER.warn("Disabling optional Winterheart bridge after reflection error: {}", ex.toString());
            clearMethods();
            out.reset();
            return false;
        }
    }

    private static float invokeFloat(Method method) throws Exception {
        Object val = method.invoke(null);
        return val instanceof Number num ? num.floatValue() : 0.0f;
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
