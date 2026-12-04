package com.winterheart;

import com.winterheart.config.WinterheartConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class WinterheartConfigTest {
    @Test
    void createsDefaultConfigAndReloads(@TempDir Path tempDir) {
        Path cfgFile = tempDir.resolve("winterheart.json");
        assertFalse(Files.exists(cfgFile));

        WinterheartConfig loaded = WinterheartConfig.loadFromPath(cfgFile);
        assertTrue(Files.exists(cfgFile));
        assertTrue(loaded.eternalWinterEnabled);
        assertTrue(loaded.replaceWarmBiomes);
        assertTrue(loaded.blizzardsEnabled);
        assertTrue(loaded.snowdriftAccumulationEnabled);
        assertEquals(5, loaded.maxBlizzardSnowLayers);

        loaded.maxBlizzardSnowLayers = 99;
        loaded.minCalmTicks = 10;
        loaded.windSoundVolume = -2.0f;
        loaded.validate();
        assertEquals(7, loaded.maxBlizzardSnowLayers);
        assertEquals(200, loaded.minCalmTicks);
        assertEquals(0.0f, loaded.windSoundVolume);
    }
}
