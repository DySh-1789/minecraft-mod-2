package com.frostglow.compat;

import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Method;

public final class IrisCompat {
    private static final Logger LOGGER = LoggerFactory.getLogger("FrostglowIrisCompat");

    private static volatile boolean initialized;
    private static volatile boolean irisLoaded;
    private static volatile Object irisApiInstance;
    private static volatile Method isShaderPackInUseMethod;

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
                irisApiInstance = apiObj;
                isShaderPackInUseMethod = inUse;
                irisLoaded = true;
                LOGGER.info("Detected Iris API; Frostglow will automatically yield while an Iris shaderpack is active.");
            }
        } catch (Throwable ex) {
            irisLoaded = false;
            irisApiInstance = null;
            isShaderPackInUseMethod = null;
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
        Object api = irisApiInstance;
        Method method = isShaderPackInUseMethod;
        if (api == null || method == null) {
            return false;
        }
        try {
            Object result = method.invoke(api);
            return result instanceof Boolean active && active;
        } catch (Throwable ex) {
            LOGGER.warn("Disabling Iris compat check due to reflection error: {}", ex.toString());
            irisLoaded = false;
            irisApiInstance = null;
            isShaderPackInUseMethod = null;
            return false;
        }
    }
}
