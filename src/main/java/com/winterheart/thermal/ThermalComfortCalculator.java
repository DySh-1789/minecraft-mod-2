package com.winterheart.thermal;

/**
 * Pure soft-thermal calculator for "Стужа и Уют" (Chill & Cozy).
 * Guarantees that chill NEVER deals damage or causes death; only mild slowness and cozy regeneration.
 */
public final class ThermalComfortCalculator {
    public record ThermalInput(
            float blizzardIntensity,
            boolean isNight,
            boolean isExposedToSky,
            boolean inFrostDunes,
            boolean inGeothermalSprings,
            boolean nearLitHearth,
            boolean nearFrostChime,
            boolean holdingEternalLantern,
            int attirePiecesCount,
            float currentChill,
            float currentCozy
    ) {
    }

    public record ThermalOutput(
            float newChill,
            float newCozy,
            boolean applyChilled,
            int chilledAmplifier,
            boolean applyCozy,
            int cozyAmplifier,
            boolean neverDealsDamage
    ) {
    }

    private ThermalComfortCalculator() {
    }

    public static ThermalOutput step(ThermalInput in) {
        float chill = clamp(in.currentChill());
        float cozy = clamp(in.currentCozy());

        int pieces = Math.max(0, Math.min(4, in.attirePiecesCount()));
        float attireProtection = pieces * 0.1875f; // up to 0.75 (75%) reduction for full 4-piece set

        boolean warmed = in.nearLitHearth() || in.inGeothermalSprings() || in.holdingEternalLantern();

        if (warmed) {
            chill -= 3.5f;
            float cozyGain = in.nearLitHearth() ? 2.4f : (in.inGeothermalSprings() ? 1.8f : 1.5f);
            if (!in.isExposedToSky()) {
                cozyGain += 0.6f;
            }
            cozy += cozyGain;
        } else {
            float chillDelta = 0.0f;
            if (in.isExposedToSky()) {
                if (in.blizzardIntensity() > 0.65f) {
                    chillDelta += 1.4f * in.blizzardIntensity();
                } else if (in.blizzardIntensity() > 0.35f) {
                    chillDelta += 0.35f;
                }
                if (in.isNight()) {
                    chillDelta += 0.45f;
                }
            }
            if (in.inFrostDunes()) {
                chillDelta += 0.45f;
            }
            if (in.nearFrostChime()) {
                chillDelta *= 0.45f;
            }
            chillDelta *= (1.0f - attireProtection);

            if (chillDelta > 0.0f) {
                // If player still has Cozy reserve, Cozy absorbs incoming chill first
                if (cozy > 0.0f) {
                    cozy -= Math.max(0.4f, chillDelta * 0.65f);
                    chill += chillDelta * 0.2f;
                } else {
                    chill += chillDelta;
                }
            } else {
                // Indoors / sheltered gradually recovers chill
                chill -= (!in.isExposedToSky() ? 1.5f : 0.4f);
                cozy -= 0.25f;
            }
        }

        chill = clamp(chill);
        cozy = clamp(cozy);

        boolean applyCozy = cozy >= 40.0f;
        int cozyAmp = cozy >= 80.0f ? 1 : 0;

        boolean applyChilled = !applyCozy && !warmed && chill >= 55.0f;
        int chilledAmp = chill >= 85.0f ? 1 : 0;

        return new ThermalOutput(chill, cozy, applyChilled, chilledAmp, applyCozy, cozyAmp, true);
    }

    public static float clamp(float value) {
        if (Float.isNaN(value)) return 0.0f;
        return Math.max(0.0f, Math.min(100.0f, value));
    }
}
