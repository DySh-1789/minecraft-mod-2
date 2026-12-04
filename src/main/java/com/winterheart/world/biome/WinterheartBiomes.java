package com.winterheart.world.biome;

import com.winterheart.WinterheartMod;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;

import java.util.Collections;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class WinterheartBiomes {
    private WinterheartBiomes() {
    }

    public static final ResourceKey<Biome> FROSTWOOD_FOREST = key("frostwood_forest");
    public static final ResourceKey<Biome> FROST_DUNES = key("frost_dunes");
    public static final ResourceKey<Biome> GEOTHERMAL_SPRINGS = key("geothermal_springs");

    public static final TagKey<Biome> ETERNAL_WINTER_EXEMPT = TagKey.create(
            Registries.BIOME,
            WinterheartMod.id("eternal_winter_exempt")
    );

    public static final TagKey<Biome> HAS_STORYTELLER_CABIN = TagKey.create(
            Registries.BIOME,
            WinterheartMod.id("has_structure/storyteller_cabin")
    );
    public static final TagKey<Biome> HAS_GLACIER_OBELISK = TagKey.create(
            Registries.BIOME,
            WinterheartMod.id("has_structure/glacier_obelisk")
    );
    public static final TagKey<Biome> HAS_WINTERHEART_SHRINE = TagKey.create(
            Registries.BIOME,
            WinterheartMod.id("has_structure/winterheart_shrine")
    );
    public static final TagKey<Biome> HAS_WAYFARER_SHRINE = TagKey.create(
            Registries.BIOME,
            WinterheartMod.id("has_structure/wayfarer_shrine")
    );

    private static final Set<Biome> EXEMPT_INSTANCES = Collections.newSetFromMap(new ConcurrentHashMap<>());

    private static ResourceKey<Biome> key(String path) {
        return ResourceKey.create(Registries.BIOME, WinterheartMod.id(path));
    }

    public static void rebuildExemptCache(Registry<Biome> biomeRegistry) {
        EXEMPT_INSTANCES.clear();
        if (biomeRegistry == null) return;
        for (Holder<Biome> holder : biomeRegistry.asHolderIdMap()) {
            if (holder.is(ETERNAL_WINTER_EXEMPT) || holder.is(GEOTHERMAL_SPRINGS)
                    || holder.is(Biomes.THE_VOID) || holder.is(Biomes.THE_END)
                    || holder.is(Biomes.END_HIGHLANDS) || holder.is(Biomes.END_MIDLANDS)
                    || holder.is(Biomes.SMALL_END_ISLANDS) || holder.is(Biomes.END_BARRENS)
                    || holder.is(Biomes.NETHER_WASTES) || holder.is(Biomes.SOUL_SAND_VALLEY)
                    || holder.is(Biomes.CRIMSON_FOREST) || holder.is(Biomes.WARPED_FOREST)
                    || holder.is(Biomes.BASALT_DELTAS)) {
                EXEMPT_INSTANCES.add(holder.value());
            }
        }
    }

    public static boolean isExempt(Biome biome) {
        if (biome == null) return true;
        // Fallback temperature check ensures Nether biomes (baseTemperature 2.0) are never frozen
        if (biome.getBaseTemperature() >= 1.9f) return true;
        return EXEMPT_INSTANCES.contains(biome);
    }

    public static boolean isGeothermalSprings(Holder<Biome> holder) {
        return holder != null && holder.is(GEOTHERMAL_SPRINGS);
    }

    public static boolean isFrostDunes(Holder<Biome> holder) {
        return holder != null && holder.is(FROST_DUNES);
    }

    public static boolean isFrostwoodForest(Holder<Biome> holder) {
        return holder != null && holder.is(FROSTWOOD_FOREST);
    }

    public static ResourceLocation id(String path) {
        return WinterheartMod.id(path);
    }
}
