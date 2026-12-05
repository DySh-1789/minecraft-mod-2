package com.frostglow;

import com.frostglow.compat.IrisCompat;
import com.frostglow.compat.WinterheartBridge;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class OptionalIntegrationTest {
    @Test
    void irisAndWinterheartBridgesAreSafeWithoutOptionalMods() {
        IrisCompat.init();
        assertFalse(IrisCompat.isIrisLoaded());
        assertFalse(IrisCompat.isExternalShaderPackActive());

        WinterheartBridge.init();
        assertFalse(WinterheartBridge.isAvailable());

        WinterheartBridge.Snapshot snapshot = new WinterheartBridge.Snapshot();
        snapshot.blizzardIntensity = 0.9f;
        assertFalse(WinterheartBridge.sampleInto(snapshot));
        assertEquals(0.9f, snapshot.blizzardIntensity, 1e-4f);
    }
}
