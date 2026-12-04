package com.winterheart.weather;

import java.util.Random;

/**
 * Pure deterministic weather state machine controlling eternal winter phases, intensity, and wind vector.
 */
public class BlizzardStateMachine {
    private BlizzardPhase phase;
    private int ticksRemaining;
    private float intensity;
    private float windAngleRadians;
    private int hornCalmTicks;

    public BlizzardStateMachine() {
        this.phase = BlizzardPhase.CALM_SNOW;
        this.ticksRemaining = 12000;
        this.intensity = BlizzardPhase.CALM_SNOW.getTargetIntensity();
        this.windAngleRadians = 0.65f;
        this.hornCalmTicks = 0;
    }

    public void loadState(BlizzardPhase phase, int ticksRemaining, float intensity, float windAngleRadians, int hornCalmTicks) {
        this.phase = phase == null ? BlizzardPhase.CALM_SNOW : phase;
        this.ticksRemaining = Math.max(1, ticksRemaining);
        this.intensity = Float.isFinite(intensity) ? Math.max(0.0f, Math.min(1.0f, intensity)) : this.phase.getTargetIntensity();
        this.windAngleRadians = Float.isFinite(windAngleRadians) ? windAngleRadians : 0.65f;
        this.hornCalmTicks = Math.max(0, hornCalmTicks);
    }

    public void tick(boolean blizzardsEnabled,
                     int minCalmTicks, int maxCalmTicks,
                     int minBlizzardTicks, int maxBlizzardTicks,
                     Random random) {
        if (!blizzardsEnabled) {
            this.phase = BlizzardPhase.CALM_SNOW;
            this.hornCalmTicks = 0;
            stepIntensityAndWind(BlizzardPhase.CALM_SNOW.getTargetIntensity());
            return;
        }

        if (hornCalmTicks > 0) {
            hornCalmTicks--;
            this.phase = BlizzardPhase.CALM_SNOW;
            if (hornCalmTicks == 0) {
                transitionNext(minCalmTicks, maxCalmTicks, minBlizzardTicks, maxBlizzardTicks, random);
            }
            stepIntensityAndWind(0.05f);
            return;
        }

        ticksRemaining--;
        if (ticksRemaining <= 0) {
            transitionNext(minCalmTicks, maxCalmTicks, minBlizzardTicks, maxBlizzardTicks, random);
        }

        stepIntensityAndWind(phase.getTargetIntensity());
    }

    private void transitionNext(int minCalm, int maxCalm, int minBlizzard, int maxBlizzard, Random random) {
        int safeMinCalm = Math.max(200, minCalm);
        int safeMaxCalm = Math.max(safeMinCalm, maxCalm);
        int safeMinBlizz = Math.max(200, minBlizzard);
        int safeMaxBlizz = Math.max(safeMinBlizz, maxBlizzard);

        switch (phase) {
            case CALM_SNOW -> {
                phase = BlizzardPhase.SNOWFALL;
                ticksRemaining = nextBetween(random, safeMinCalm / 2, safeMaxCalm / 2);
            }
            case SNOWFALL -> {
                if (random.nextFloat() < 0.65f) {
                    phase = BlizzardPhase.BLIZZARD;
                    ticksRemaining = nextBetween(random, safeMinBlizz, safeMaxBlizz);
                } else {
                    phase = BlizzardPhase.CALM_SNOW;
                    ticksRemaining = nextBetween(random, safeMinCalm, safeMaxCalm);
                }
            }
            case BLIZZARD -> {
                phase = BlizzardPhase.SNOWFALL;
                ticksRemaining = nextBetween(random, safeMinBlizz / 2, safeMaxBlizz / 2);
            }
        }
    }

    private static int nextBetween(Random random, int min, int max) {
        if (max <= min) return min;
        return min + random.nextInt(max - min + 1);
    }

    private void stepIntensityAndWind(float target) {
        float diff = target - intensity;
        float maxStep = 0.006f;
        if (Math.abs(diff) <= maxStep) {
            intensity = target;
        } else {
            intensity += Math.copySign(maxStep, diff);
        }
        windAngleRadians += 0.0007f;
        if (windAngleRadians > (float) (Math.PI * 2.0)) {
            windAngleRadians -= (float) (Math.PI * 2.0);
        }
    }

    public void calmByHorn(int durationTicks) {
        this.phase = BlizzardPhase.CALM_SNOW;
        this.hornCalmTicks = Math.max(200, durationTicks);
        this.ticksRemaining = this.hornCalmTicks;
        this.intensity = Math.min(this.intensity, 0.25f);
    }

    public void forcePhase(BlizzardPhase newPhase, int durationTicks) {
        this.phase = newPhase;
        this.hornCalmTicks = 0;
        this.ticksRemaining = Math.max(200, durationTicks);
    }

    public BlizzardPhase getPhase() {
        return phase;
    }

    public int getTicksRemaining() {
        return ticksRemaining;
    }

    public float getIntensity() {
        return intensity;
    }

    public float getWindAngleRadians() {
        return windAngleRadians;
    }

    public float getWindX() {
        return (float) Math.cos(windAngleRadians);
    }

    public float getWindZ() {
        return (float) Math.sin(windAngleRadians);
    }

    public int getHornCalmTicks() {
        return hornCalmTicks;
    }
}
