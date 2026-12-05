package com.frostglow.compat;

import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Method;

public final class IrisCompat {
    private static final Logger LOGGER = LoggerFactory.getLogger("FrostglowIrisCompat");
    private static final long CACHE_TTL_NANOS = 250_000_000L;

    private static volatile boolean initialized;
    private static volatile boolean irisLoaded;
    private static volatile MethodHandle isShaderPackInUseHandle;
    private static boolean cachedActive;
    private static long lastCheckNanoTime;

    private IrisCompat() {
    }

    public static synchronized void init() {
        if (initialized) {
            return;
        }
        initialized = true;
        try {
            if (!FabricLoader.getInstance().isModLoaded("iris")) {
                irisLoaded = false;
                return;
            }
            Class<?> apiClass = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            Method getInstance = apiClass.getMethod("getInstance");
            Object apiObj = getInstance.invoke(null);
            Method inUse = apiClass.getMethod("isShaderPackInUse");
            if (apiObj != null) {
                isShaderPackInUseHandle = MethodHandles.publicLookup().unreflect(inUse).bindTo(apiObj);
                irisLoaded = true;
                LOGGER.info("Detected Iris API; Frostglow will automatically yield while an Iris shaderpack is active.");
            }
        } catch (Throwable ex) {
            irisLoaded = false;
            isShaderPackInUseHandle = null;
            LOGGER.debug("Iris API not active: {}", ex.toString());
        }
    }

    public static boolean isIrisLoaded() {
        if (!initialized) {
            init();
        }
        return irisLoaded;
    }

    public static boolean isExternalShaderPackActive() {
        if (!isIrisLoaded()) {
            return false;
        }
        MethodHandle handle = isShaderPackInUseHandle;
        if (handle == null) {
            return false;
        }
        long now = System.nanoTime();
        if (lastCheckNanoTime != 0L && (now - lastCheckNanoTime) < CACHE_TTL_NANOS) {
            return cachedActive;
        }
        try {
            boolean active = (boolean) handle.invokeExact();
            cachedActive = active;
            lastCheckNanoTime = now;
            return active;
        } catch (Throwable ex) {
            LOGGER.warn("Disabling Iris compat check due to reflection error: {}", ex.toString());
            irisLoaded = false;
            isShaderPackInUseHandle = null;
            cachedActive = false;
            lastCheckNanoTime = 0L;
            return false;
        }
    }
}
