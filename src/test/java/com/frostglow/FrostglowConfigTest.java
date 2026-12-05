package com.frostglow;

import com.frostglow.config.FrostglowConfig;
import com.frostglow.config.QualityPreset;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FrostglowConfigTest {
    @Test
    void defaultsAndQualityPresetCycling() {
        FrostglowConfig config = new FrostglowConfig();
        assertTrue(config.enabled);
        assertEquals(QualityPreset.HIGH, config.preset);
        assertTrue(config.isActive());

        assertEquals(QualityPreset.MEDIUM, QualityPreset.HIGH.next());
        assertEquals(QualityPreset.LOW, QualityPreset.MEDIUM.next());
        assertEquals(QualityPreset.OFF, QualityPreset.LOW.next());
        assertEquals(QualityPreset.HIGH, QualityPreset.OFF.next());

        assertEquals(QualityPreset.LOW, QualityPreset.fromString("low"));
        assertEquals(QualityPreset.MEDIUM, QualityPreset.fromString(" MeDiUm "));
        assertNull(QualityPreset.fromString("ultra"));
        assertNull(QualityPreset.fromString(null));
    }

    @Test
    void sanitizeClampsOutOfRangeNanAndNull() {
        FrostglowConfig config = new FrostglowConfig();
        config.preset = null;
        config.auroraIntensity = 99.0f;
        config.bloomIntensity = -2.0f;
        config.bloomThreshold = Float.NaN;
        config.mistIntensity = Float.POSITIVE_INFINITY;
        config.warmLightIntensity = 1.5f;
        config.gradingIntensity = -0.5f;
        config.frostIntensity = 2.0f;
        config.sparkleIntensity = Float.NEGATIVE_INFINITY;
        config.effectScale = 0.1f;

        config.sanitize();

        assertEquals(QualityPreset.HIGH, config.preset);
        assertEquals(1.0f, config.auroraIntensity);
        assertEquals(0.0f, config.bloomIntensity);
        assertEquals(0.82f, config.bloomThreshold);
        assertEquals(0.65f, config.mistIntensity);
        assertEquals(1.0f, config.warmLightIntensity);
        assertEquals(0.0f, config.gradingIntensity);
        assertEquals(1.0f, config.frostIntensity);
        assertEquals(0.45f, config.sparkleIntensity);
        assertEquals(0.5f, config.effectScale);

        config.preset = QualityPreset.OFF;
        assertFalse(config.isActive());
    }

    @Test
    void jsonSaveLoadRoundtripAndMalformedRecovery(@TempDir Path tempDir) throws Exception {
        Path configFile = tempDir.resolve("frostglow.json");

        FrostglowConfig saved = new FrostglowConfig();
        saved.preset = QualityPreset.MEDIUM;
        saved.auroraEverywhere = false;
        saved.effectScale = 0.75f;
        saved.bloomIntensity = 0.25f;
        saved.winterheartIntegration = false;
        FrostglowConfig.save(saved, configFile);

        FrostglowConfig loaded = FrostglowConfig.load(configFile);
        assertEquals(QualityPreset.MEDIUM, loaded.preset);
        assertFalse(loaded.auroraEverywhere);
        assertEquals(0.75f, loaded.effectScale, 0.0001f);
        assertEquals(0.25f, loaded.bloomIntensity, 0.0001f);
        assertFalse(loaded.winterheartIntegration);

        // Corrupt JSON recovers safely to sanitized defaults
        Files.writeString(configFile, "{ invalid json", StandardCharsets.UTF_8);
        FrostglowConfig recovered = FrostglowConfig.load(configFile);
        assertEquals(QualityPreset.HIGH, recovered.preset);
        assertTrue(recovered.isActive());
    }

    @Test
    void toggleAndSetPresetPreserveLastActivePreset() {
        FrostglowConfig config = new FrostglowConfig();
        config.setPreset(QualityPreset.MEDIUM);
        assertTrue(config.isActive());
        assertEquals(QualityPreset.MEDIUM, config.preset);

        config.setPreset(QualityPreset.OFF);
        assertFalse(config.isActive());
        assertEquals(QualityPreset.OFF, config.preset);

        // Toggle back on must restore MEDIUM instead of remaining stuck at OFF
        assertTrue(config.toggleEnabled());
        assertTrue(config.isActive());
        assertEquals(QualityPreset.MEDIUM, config.preset);

        // Normal toggle disables and re-enables cleanly
        assertFalse(config.toggleEnabled());
        assertFalse(config.isActive());
        assertTrue(config.toggleEnabled());
        assertTrue(config.isActive());
        assertEquals(QualityPreset.MEDIUM, config.preset);
    }
}
