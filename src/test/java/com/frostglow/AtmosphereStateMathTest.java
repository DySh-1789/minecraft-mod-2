package com.frostglow;

import com.frostglow.atmosphere.AtmosphereMath;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AtmosphereStateMathTest {
    @Test
    void sunElevationAndNightFactorMatchMinecraftDayCycle() {
        // 0.0 = noon -> sun zenith (+1), not night
        assertEquals(1.0f, AtmosphereMath.computeSunElevation(0.0f), 1e-4f);
        assertEquals(0.0f, AtmosphereMath.computeNightFactor(0.0f), 1e-4f);

        // 0.25 = sunset, 0.75 = sunrise -> horizon (0), transitional twilight
        assertEquals(0.0f, AtmosphereMath.computeSunElevation(0.25f), 1e-4f);
        assertEquals(0.0f, AtmosphereMath.computeSunElevation(0.75f), 1e-4f);
        float sunsetNight = AtmosphereMath.computeNightFactor(0.25f);
        assertTrue(sunsetNight > 0.1f && sunsetNight < 0.7f);
        assertEquals(sunsetNight, AtmosphereMath.computeNightFactor(0.75f), 1e-4f);

        // 0.5 = midnight -> sun nadir (-1), full night
        assertEquals(-1.0f, AtmosphereMath.computeSunElevation(0.5f), 1e-4f);
        assertEquals(1.0f, AtmosphereMath.computeNightFactor(0.5f), 1e-4f);
    }

    @Test
    void auroraStormShelterAndBiomeGating() {
        float clearNightCold = AtmosphereMath.computeAuroraFactor(1.0f, 0.0f, 0.0f, 1.0f, true);
        float stormyNight = AtmosphereMath.computeAuroraFactor(1.0f, 1.0f, 0.0f, 1.0f, true);
        float indoorNight = AtmosphereMath.computeAuroraFactor(1.0f, 0.0f, 1.0f, 1.0f, true);
        float daytime = AtmosphereMath.computeAuroraFactor(0.0f, 0.0f, 0.0f, 1.0f, true);

        assertEquals(1.0f, clearNightCold, 1e-4f);
        assertEquals(0.0f, daytime, 1e-4f);
        assertTrue(stormyNight < clearNightCold * 0.25f);
        assertTrue(indoorNight < clearNightCold);

        // Warm biome gated off when auroraEverywhere=false, visible when auroraEverywhere=true
        assertEquals(0.0f, AtmosphereMath.computeAuroraFactor(1.0f, 0.0f, 0.0f, 0.0f, false), 1e-4f);
        assertTrue(AtmosphereMath.computeAuroraFactor(1.0f, 0.0f, 0.0f, 0.0f, true) > 0.6f);
    }

    @Test
    void standaloneChillAndCozyTargetsRespondToExposureAndWarmth() {
        float exposedSnow = AtmosphereMath.computeStandaloneChillTarget(0.0f, 0.8f, true, 0.0f, 1.0f, 0.0f);
        float shelteredWarm = AtmosphereMath.computeStandaloneChillTarget(0.0f, 0.8f, true, 1.0f, 1.0f, 0.9f);
        float inPowderSnow = AtmosphereMath.computeStandaloneChillTarget(0.95f, 0.0f, false, 0.0f, 0.0f, 0.0f);

        assertTrue(exposedSnow > 0.5f);
        assertTrue(shelteredWarm < 0.05f);
        assertEquals(0.95f, inPowderSnow, 1e-4f);

        float farFromFire = AtmosphereMath.computeStandaloneCozyTarget(0.0f, 1.0f, 1.0f);
        float besideHearth = AtmosphereMath.computeStandaloneCozyTarget(0.9f, 1.0f, 1.0f);
        assertEquals(0.0f, farFromFire, 1e-4f);
        assertTrue(besideHearth > 0.85f);
    }

    @Test
    void warmLightClassifierCoversVanillaModdedCoolAndDimBlocks() {
        float[] rgba = new float[4];

        assertTrue(AtmosphereMath.classifyWarmLight("campfire", 15, rgba));
        assertTrue(rgba[0] > rgba[2], "campfire should be warm amber/orange");

        assertTrue(AtmosphereMath.classifyWarmLight("winter_hearth", 14, rgba));
        assertTrue(rgba[0] > rgba[2], "modded hearth should be warm amber/orange");

        assertTrue(AtmosphereMath.classifyWarmLight("soul_lantern", 10, rgba));
        assertTrue(rgba[2] > rgba[0], "soul lantern should emit cool cyan light");

        assertTrue(AtmosphereMath.classifyWarmLight("glow_crystal_custom", 14, rgba));
        assertFalse(AtmosphereMath.classifyWarmLight("redstone_torch", 6, rgba));
        assertFalse(AtmosphereMath.classifyWarmLight("sculk_sensor", 8, rgba));
    }

    @Test
    void inverseViewProjRoundtripMatchesCameraRelativeWorldPoint() {
        Matrix4f proj = new Matrix4f().perspective((float) Math.toRadians(70.0), 16.0f / 9.0f, 0.05f, 512.0f);
        Matrix4f viewRot = new Matrix4f().rotation(new Quaternionf().rotateYXZ(0.85f, -0.35f, 0.0f));
        Matrix4f invViewProj = new Matrix4f();

        assertTrue(AtmosphereMath.computeInvViewProj(proj, viewRot, invViewProj));

        Vector3f relWorldPoint = new Vector3f(-6.4f, 3.2f, -14.7f);
        Vector4f clip = new Vector4f(relWorldPoint, 1.0f).mul(viewRot).mul(proj);
        Vector4f ndc = new Vector4f(clip.x / clip.w, clip.y / clip.w, clip.z / clip.w, 1.0f);

        Vector4f recovered = new Vector4f(ndc).mul(invViewProj);
        recovered.div(recovered.w);

        assertEquals(relWorldPoint.x, recovered.x, 1e-3f);
        assertEquals(relWorldPoint.y, recovered.y, 1e-3f);
        assertEquals(relWorldPoint.z, recovered.z, 1e-3f);

        Matrix4f singular = new Matrix4f().zero();
        assertFalse(AtmosphereMath.computeInvViewProj(singular, viewRot, invViewProj));
    }

    @Test
    void smoothApproachDtIsFramerateIndependent() {
        float at30fps = 0.0f;
        for (int i = 0; i < 30; i++) {
            at30fps = AtmosphereMath.smoothApproachDt(at30fps, 1.0f, 3.2f, 1.0f / 30.0f);
        }

        float at120fps = 0.0f;
        for (int i = 0; i < 120; i++) {
            at120fps = AtmosphereMath.smoothApproachDt(at120fps, 1.0f, 3.2f, 1.0f / 120.0f);
        }

        assertEquals(at30fps, at120fps, 1e-4f);
        assertEquals(0.0f, AtmosphereMath.smoothApproachDt(0.0f, 1.0f, 3.2f, 0.0f), 1e-5f);
    }
}
