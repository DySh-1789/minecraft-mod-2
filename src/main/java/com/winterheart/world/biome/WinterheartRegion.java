package com.winterheart.world.biome;

import com.mojang.datafixers.util.Pair;
import com.winterheart.config.WinterheartConfig;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.Climate;
import terrablender.api.Region;
import terrablender.api.RegionType;

import java.util.function.Consumer;

public class WinterheartRegion extends Region {
    public WinterheartRegion(ResourceLocation name, int weight) {
        super(name, RegionType.OVERWORLD, weight);
    }

    @Override
    public void addBiomes(Registry<Biome> registry, Consumer<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> mapper) {
        this.addModifiedVanillaOverworldBiomes(mapper, builder -> {
            if (WinterheartConfig.get().replaceWarmBiomes) {
                builder.replaceBiome(Biomes.DESERT, WinterheartBiomes.FROST_DUNES);
                builder.replaceBiome(Biomes.BADLANDS, WinterheartBiomes.FROST_DUNES);
                builder.replaceBiome(Biomes.ERODED_BADLANDS, WinterheartBiomes.FROST_DUNES);
                builder.replaceBiome(Biomes.WOODED_BADLANDS, Biomes.SNOWY_SLOPES);

                builder.replaceBiome(Biomes.JUNGLE, WinterheartBiomes.FROSTWOOD_FOREST);
                builder.replaceBiome(Biomes.SPARSE_JUNGLE, WinterheartBiomes.FROSTWOOD_FOREST);
                builder.replaceBiome(Biomes.BAMBOO_JUNGLE, WinterheartBiomes.FROSTWOOD_FOREST);

                builder.replaceBiome(Biomes.SAVANNA, Biomes.SNOWY_PLAINS);
                builder.replaceBiome(Biomes.SAVANNA_PLATEAU, Biomes.SNOWY_PLAINS);
                builder.replaceBiome(Biomes.WINDSWEPT_SAVANNA, Biomes.WINDSWEPT_HILLS);

                builder.replaceBiome(Biomes.SWAMP, WinterheartBiomes.GEOTHERMAL_SPRINGS);
                builder.replaceBiome(Biomes.MANGROVE_SWAMP, WinterheartBiomes.GEOTHERMAL_SPRINGS);

                builder.replaceBiome(Biomes.WARM_OCEAN, Biomes.FROZEN_OCEAN);
                builder.replaceBiome(Biomes.LUKEWARM_OCEAN, Biomes.FROZEN_OCEAN);
                builder.replaceBiome(Biomes.DEEP_LUKEWARM_OCEAN, Biomes.DEEP_FROZEN_OCEAN);
                builder.replaceBiome(Biomes.BEACH, Biomes.SNOWY_BEACH);
            } else {
                builder.replaceBiome(Biomes.WINDSWEPT_GRAVELLY_HILLS, WinterheartBiomes.FROST_DUNES);
                builder.replaceBiome(Biomes.OLD_GROWTH_SPRUCE_TAIGA, WinterheartBiomes.GEOTHERMAL_SPRINGS);
            }

            // Weave Ancient Frostwood Forest into cool forest slots so it feels lush & accessible
            builder.replaceBiome(Biomes.DARK_FOREST, WinterheartBiomes.FROSTWOOD_FOREST);
        });
    }
}
