package com.winterheart;

import com.winterheart.weather.BlizzardPhase;
import com.winterheart.weather.BlizzardStateMachine;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class BlizzardStateMachineTest {
    @Test
    void transitionsAcrossPhasesAndRampsIntensitySmoothly() {
        BlizzardStateMachine machine = new BlizzardStateMachine();
        Random rng = new Random(12345L);

        machine.forcePhase(BlizzardPhase.BLIZZARD, 400);
        for (int i = 0; i < 200; i++) {
            machine.tick(true, 1000, 2000, 400, 800, rng);
        }
        assertEquals(BlizzardPhase.BLIZZARD, machine.getPhase());
        assertTrue(machine.getIntensity() > 0.9f);

        // Wind vector remains unit length
        double mag = Math.hypot(machine.getWindX(), machine.getWindZ());
        assertEquals(1.0, mag, 0.001);
    }

    @Test
    void hornOfCalmImmediatelyCalmsBlizzard() {
        BlizzardStateMachine machine = new BlizzardStateMachine();
        Random rng = new Random(42L);
        machine.forcePhase(BlizzardPhase.BLIZZARD, 1000);
        for (int i = 0; i < 180; i++) {
            machine.tick(true, 1000, 2000, 500, 1000, rng);
        }
        assertTrue(machine.getIntensity() > 0.85f);

        machine.calmByHorn(12000);
        assertEquals(BlizzardPhase.CALM_SNOW, machine.getPhase());
        assertEquals(12000, machine.getHornCalmTicks());

        for (int i = 0; i < 60; i++) {
            machine.tick(true, 1000, 2000, 500, 1000, rng);
        }
        assertEquals(BlizzardPhase.CALM_SNOW, machine.getPhase());
        assertTrue(machine.getIntensity() < 0.1f);
    }

    @Test
    void hornCalmTransitionsWithoutDoubleCalmDuration() {
        BlizzardStateMachine machine = new BlizzardStateMachine();
        Random rng = new Random(99L);
        machine.calmByHorn(300);
        assertEquals(BlizzardPhase.CALM_SNOW, machine.getPhase());

        for (int i = 0; i < 300; i++) {
            machine.tick(true, 1000, 2000, 500, 1000, rng);
        }
        assertEquals(0, machine.getHornCalmTicks());
        assertEquals(BlizzardPhase.SNOWFALL, machine.getPhase());
    }

    @Test
    void loadStateSanitizesNonFiniteInputs() {
        BlizzardStateMachine machine = new BlizzardStateMachine();
        machine.loadState(BlizzardPhase.BLIZZARD, -5, Float.NaN, Float.POSITIVE_INFINITY, -10);

        assertEquals(BlizzardPhase.BLIZZARD, machine.getPhase());
        assertTrue(machine.getTicksRemaining() >= 1);
        assertTrue(Float.isFinite(machine.getIntensity()));
        assertTrue(Float.isFinite(machine.getWindAngleRadians()));
        assertTrue(Float.isFinite(machine.getWindX()));
        assertTrue(Float.isFinite(machine.getWindZ()));
        assertEquals(0, machine.getHornCalmTicks());
    }
}
