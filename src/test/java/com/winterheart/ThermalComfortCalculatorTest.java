package com.winterheart;

import com.winterheart.thermal.ThermalComfortCalculator;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ThermalComfortCalculatorTest {
    @Test
    void extremeExposureNeverDealsLethalDamageAndCapsAt100() {
        ThermalComfortCalculator.ThermalInput extreme = new ThermalComfortCalculator.ThermalInput(
                1.0f, true, true, true, false, false, false, false, 0,
                99.0f, 0.0f
        );
        ThermalComfortCalculator.ThermalOutput out = ThermalComfortCalculator.step(extreme);
        assertTrue(out.neverDealsDamage());
        assertEquals(100.0f, out.newChill());
        assertTrue(out.applyChilled());
        assertFalse(out.applyCozy());
    }

    @Test
    void attireAndFrostChimeStronglyMitigateChill() {
        ThermalComfortCalculator.ThermalInput naked = new ThermalComfortCalculator.ThermalInput(
                1.0f, true, true, false, false, false, false, false, 0,
                0.0f, 0.0f
        );
        ThermalComfortCalculator.ThermalInput dressed = new ThermalComfortCalculator.ThermalInput(
                1.0f, true, true, false, false, false, true, false, 4,
                0.0f, 0.0f
        );
        ThermalComfortCalculator.ThermalOutput outNaked = ThermalComfortCalculator.step(naked);
        ThermalComfortCalculator.ThermalOutput outDressed = ThermalComfortCalculator.step(dressed);
        assertTrue(outDressed.newChill() < outNaked.newChill() * 0.25f);
    }

    @Test
    void litHearthClearsChillAndBuildsCozy() {
        ThermalComfortCalculator.ThermalInput byHearth = new ThermalComfortCalculator.ThermalInput(
                1.0f, true, false, false, false, true, true, false, 0,
                80.0f, 38.5f
        );
        ThermalComfortCalculator.ThermalOutput out = ThermalComfortCalculator.step(byHearth);
        assertTrue(out.newChill() < 80.0f);
        assertTrue(out.newCozy() >= 40.0f);
        assertTrue(out.applyCozy());
        assertFalse(out.applyChilled());
    }
}
