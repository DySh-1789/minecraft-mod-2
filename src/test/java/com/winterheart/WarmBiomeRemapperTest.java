package com.winterheart;

import com.winterheart.world.biome.WarmBiomeRemapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class WarmBiomeRemapperTest {
    @Test
    void remapsAllHotVanillaBiomesToWinterBiomes() {
        assertEquals("winterheart:frost_dunes", WarmBiomeRemapper.remapId("minecraft:desert"));
        assertEquals("winterheart:frost_dunes", WarmBiomeRemapper.remapId("minecraft:badlands"));
        assertEquals("winterheart:frostwood_forest", WarmBiomeRemapper.remapId("minecraft:jungle"));
        assertEquals("winterheart:frostwood_forest", WarmBiomeRemapper.remapId("minecraft:bamboo_jungle"));
        assertEquals("winterheart:geothermal_springs", WarmBiomeRemapper.remapId("minecraft:swamp"));
        assertEquals("winterheart:geothermal_springs", WarmBiomeRemapper.remapId("minecraft:mangrove_swamp"));
        assertEquals("minecraft:snowy_plains", WarmBiomeRemapper.remapId("minecraft:savanna"));
        assertEquals("minecraft:frozen_ocean", WarmBiomeRemapper.remapId("minecraft:warm_ocean"));
        assertEquals("minecraft:snowy_beach", WarmBiomeRemapper.remapId("minecraft:beach"));
    }

    @Test
    void leavesColdAndCustomBiomesUntouched() {
        assertFalse(WarmBiomeRemapper.isWarmBiomeId("minecraft:snowy_taiga"));
        assertFalse(WarmBiomeRemapper.isWarmBiomeId("winterheart:geothermal_springs"));
        assertFalse(WarmBiomeRemapper.isWarmBiomeId("minecraft:nether_wastes"));
        assertEquals("minecraft:snowy_taiga", WarmBiomeRemapper.remapId("minecraft:snowy_taiga"));
        assertEquals("winterheart:geothermal_springs", WarmBiomeRemapper.remapId("winterheart:geothermal_springs"));
    }
}
