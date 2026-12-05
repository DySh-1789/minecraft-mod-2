package com.frostglow.atmosphere;

import org.joml.Matrix4f;

import java.util.Locale;

public final class AtmosphereMath {
    private static final float TWO_PI = (float) (Math.PI * 2.0);

    private AtmosphereMath() {
    }

    public static float clamp01(float value) {
        if (!Float.isFinite(value)) {
            return 0.0f;
        }
        return Math.max(0.0f, Math.min(1.0f, value));
    }

    public static float clamp(float value, float min, float max) {
        if (!Float.isFinite(value)) {
            return min;
        }
        return Math.max(min, Math.min(max, value));
    }

    public static float smoothstep(float edge0, float edge1, float x) {
        if (!Float.isFinite(x)) {
            return 0.0f;
        }
        if (edge0 == edge1) {
            return x >= edge1 ? 1.0f : 0.0f;
        }
        float t;
        if (edge0 < edge1) {
            t = clamp01((x - edge0) / (edge1 - edge0));
        } else {
            t = clamp01((edge0 - x) / (edge0 - edge1));
        }
        return t * t * (3.0f - 2.0f * t);
    }

    public static float smoothApproach(float current, float target, float speed) {
        float s = clamp01(speed);
        return current + (target - current) * s;
    }

    public static float smoothApproachDt(float current, float target, float ratePerSecond, float dtSeconds) {
        if (!Float.isFinite(dtSeconds) || dtSeconds <= 0.0f) {
            return current;
        }
        float alpha = 1.0f - (float) Math.exp(-Math.max(0.0f, ratePerSecond) * dtSeconds);
        return current + (target - current) * clamp01(alpha);
    }

    /**
     * Converts Minecraft {@code timeOfDay} (0.0=noon, 0.25=sunset, 0.5=midnight, 0.75=sunrise)
     * into approximate solar elevation in [-1, 1].
     */
    public static float computeSunElevation(float timeOfDay) {
        if (!Float.isFinite(timeOfDay)) {
            return 0.0f;
        }
        return (float) Math.cos(timeOfDay * TWO_PI);
    }

    public static float computeNightFactor(float timeOfDay) {
        return smoothstep(0.15f, -0.25f, computeSunElevation(timeOfDay));
    }

    public static float computeAuroraFactor(
            float nightFactor,
            float stormIntensity,
            float shelterFactor,
            float coldBiomeFactor,
            boolean auroraEverywhere
    ) {
        float night = clamp01(nightFactor);
        if (night <= 0.001f) {
            return 0.0f;
        }
        float cold = clamp01(coldBiomeFactor);
        if (!auroraEverywhere && cold <= 0.05f) {
            return 0.0f;
        }
        float clearSky = 1.0f - smoothstep(0.30f, 0.88f, clamp01(stormIntensity)) * 0.85f;
        float outdoorVisibility = 1.0f - clamp01(shelterFactor) * 0.35f;
        float regionScale = auroraEverywhere ? (0.72f + 0.28f * cold) : cold;
        return clamp01(night * clearSky * outdoorVisibility * regionScale);
    }

    public static float computeStandaloneChillTarget(
            float powderSnowFraction,
            float stormIntensity,
            boolean snowyBiome,
            float shelterFactor,
            float nightFactor,
            float warmLightProximity
    ) {
        float powder = clamp01(powderSnowFraction);
        float storm = clamp01(stormIntensity);
        float shelter = clamp01(shelterFactor);
        float night = clamp01(nightFactor);
        float warmth = clamp01(warmLightProximity);

        float biomeExposure = snowyBiome ? (0.22f + 0.18f * night) : 0.0f;
        float stormExposure = storm * (snowyBiome ? 0.42f : 0.18f);
        float outdoorCold = (biomeExposure + stormExposure) * (1.0f - shelter * 0.78f);
        float rawChill = Math.max(powder, outdoorCold);
        return clamp01(rawChill * (1.0f - warmth * 0.85f));
    }

    public static float computeStandaloneCozyTarget(
            float warmLightProximity,
            float shelterFactor,
            float nightFactor
    ) {
        float warmth = clamp01(warmLightProximity);
        if (warmth <= 0.001f) {
            return 0.0f;
        }
        float boost = 0.68f + 0.20f * clamp01(shelterFactor) + 0.12f * clamp01(nightFactor);
        return clamp01(warmth * boost);
    }

    public static boolean classifyWarmLight(String blockPath, int lightEmission, float[] outRgba) {
        if (outRgba == null || outRgba.length < 4 || lightEmission < 7) {
            return false;
        }
        String path = blockPath == null ? "" : blockPath.toLowerCase(Locale.ROOT);
        float emissionStrength = clamp(lightEmission / 15.0f, 0.42f, 1.0f);

        if (containsAny(path, "soul_", "sea_lantern", "spirit", "frost", "glacier", "aurora", "prismarine")) {
            outRgba[0] = 0.38f;
            outRgba[1] = 0.84f;
            outRgba[2] = 1.00f;
            outRgba[3] = emissionStrength * 0.90f;
            return true;
        }

        if (containsAny(path, "hearth", "fire", "campfire", "lava", "magma", "ember", "stove", "brazier")) {
            outRgba[0] = 1.00f;
            outRgba[1] = 0.56f;
            outRgba[2] = 0.20f;
            outRgba[3] = emissionStrength;
            return true;
        }

        if (containsAny(path, "lantern", "torch", "furnace", "smoker", "blast_furnace", "jack_o_lantern")) {
            outRgba[0] = 1.00f;
            outRgba[1] = 0.72f;
            outRgba[2] = 0.34f;
            outRgba[3] = emissionStrength * 0.95f;
            return true;
        }

        if (containsAny(path, "candle", "lamp", "glowstone", "shroomlight")) {
            outRgba[0] = 1.00f;
            outRgba[1] = 0.80f;
            outRgba[2] = 0.46f;
            outRgba[3] = emissionStrength * 0.90f;
            return true;
        }

        if (lightEmission >= 12) {
            outRgba[0] = 1.00f;
            outRgba[1] = 0.86f;
            outRgba[2] = 0.68f;
            outRgba[3] = emissionStrength * 0.75f;
            return true;
        }

        return false;
    }

    private static boolean containsAny(String haystack, String... needles) {
        for (String needle : needles) {
            if (haystack.contains(needle)) {
                return true;
            }
        }
        return false;
    }

    public static boolean computeInvViewProj(Matrix4f projection, Matrix4f viewRotation, Matrix4f dest) {
        if (projection == null || viewRotation == null || dest == null) {
            return false;
        }
        dest.set(projection).mul(viewRotation);
        if (Math.abs(dest.determinant()) < 1.0e-8f) {
            dest.identity();
            return false;
        }
        dest.invert();
        return true;
    }
}
