package com.winterheart.world.biome;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Pure deterministic warm-biome replacement map so every hot/tropical vanilla biome
 * becomes a winter or frost biome while preserving sand/terracotta/bamboo progression paths.
 */
public final class WarmBiomeRemapper {
    private static final AtomicInteger CACHE_EPOCH = new AtomicInteger(0);
    private static final Map<String, String> WARM_TO_WINTER_IDS;

    static {
        Map<String, String> map = new LinkedHashMap<>();
        // Deserts & Badlands -> Frost Dunes / Snowy Slopes
        map.put("minecraft:desert", "winterheart:frost_dunes");
        map.put("minecraft:badlands", "winterheart:frost_dunes");
        map.put("minecraft:eroded_badlands", "winterheart:frost_dunes");
        map.put("minecraft:wooded_badlands", "minecraft:snowy_slopes");

        // Jungles -> Ancient Frostwood Forest
        map.put("minecraft:jungle", "winterheart:frostwood_forest");
        map.put("minecraft:sparse_jungle", "winterheart:frostwood_forest");
        map.put("minecraft:bamboo_jungle", "winterheart:frostwood_forest");

        // Savannas -> Snowy Plains / Windswept Hills
        map.put("minecraft:savanna", "minecraft:snowy_plains");
        map.put("minecraft:savanna_plateau", "minecraft:snowy_plains");
        map.put("minecraft:windswept_savanna", "minecraft:windswept_hills");

        // Swamps -> Geothermal Springs
        map.put("minecraft:swamp", "winterheart:geothermal_springs");
        map.put("minecraft:mangrove_swamp", "winterheart:geothermal_springs");

        // Warm / Lukewarm Oceans & Beaches -> Frozen Ocean / Snowy Beach
        map.put("minecraft:warm_ocean", "minecraft:frozen_ocean");
        map.put("minecraft:lukewarm_ocean", "minecraft:frozen_ocean");
        map.put("minecraft:deep_lukewarm_ocean", "minecraft:deep_frozen_ocean");
        map.put("minecraft:beach", "minecraft:snowy_beach");

        WARM_TO_WINTER_IDS = Collections.unmodifiableMap(map);
    }

    private WarmBiomeRemapper() {
    }

    public static int getCacheEpoch() {
        return CACHE_EPOCH.get();
    }

    public static void invalidateBiomeSourceCaches() {
        CACHE_EPOCH.incrementAndGet();
    }

    public static String remapId(String biomeId) {
        if (biomeId == null) return null;
        return WARM_TO_WINTER_IDS.getOrDefault(biomeId, biomeId);
    }

    public static boolean isWarmBiomeId(String biomeId) {
        return biomeId != null && WARM_TO_WINTER_IDS.containsKey(biomeId);
    }

    public static Map<String, String> getAllMappings() {
        return WARM_TO_WINTER_IDS;
    }

    public static ResourceKey<Biome> remapKey(ResourceKey<Biome> original) {
        if (original == null) return null;
        String origStr = original.location().toString();
        String mapped = WARM_TO_WINTER_IDS.get(origStr);
        if (mapped == null) {
            return original;
        }
        return ResourceKey.create(Registries.BIOME, ResourceLocation.parse(mapped));
    }
}
