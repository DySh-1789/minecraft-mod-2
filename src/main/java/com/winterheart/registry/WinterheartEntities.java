package com.winterheart.registry;

import com.winterheart.WinterheartMod;
import com.winterheart.entity.BlizzardLanternerEntity;
import com.winterheart.entity.FrostStagEntity;
import com.winterheart.entity.GlacierWardenEntity;
import com.winterheart.entity.RimeShardProjectile;
import com.winterheart.entity.RimeSpriteEntity;
import com.winterheart.mixin.SpawnPlacementsAccessor;
import com.winterheart.world.HearthTracker;
import com.winterheart.world.biome.WinterheartBiomes;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

public final class WinterheartEntities {
    private WinterheartEntities() {
    }

    public static final EntityType<FrostStagEntity> FROST_STAG = register("frost_stag",
            EntityType.Builder.of(FrostStagEntity::new, MobCategory.CREATURE)
                    .sized(1.1F, 1.45F)
                    .clientTrackingRange(10)
                    .build());

    public static final EntityType<BlizzardLanternerEntity> BLIZZARD_LANTERNER = register("blizzard_lanterner",
            EntityType.Builder.of(BlizzardLanternerEntity::new, MobCategory.AMBIENT)
                    .sized(0.7F, 1.95F)
                    .clientTrackingRange(10)
                    .build());

    public static final EntityType<RimeSpriteEntity> RIME_SPRITE = register("rime_sprite",
            EntityType.Builder.of(RimeSpriteEntity::new, MobCategory.MONSTER)
                    .sized(0.6F, 0.9F)
                    .clientTrackingRange(8)
                    .build());

    public static final EntityType<GlacierWardenEntity> GLACIER_WARDEN = register("glacier_warden",
            EntityType.Builder.of(GlacierWardenEntity::new, MobCategory.MONSTER)
                    .sized(1.4F, 2.7F)
                    .clientTrackingRange(10)
                    .build());

    public static final EntityType<RimeShardProjectile> RIME_SHARD = register("rime_shard",
            EntityType.Builder.<RimeShardProjectile>of(RimeShardProjectile::new, MobCategory.MISC)
                    .sized(0.35F, 0.35F)
                    .clientTrackingRange(6)
                    .updateInterval(10)
                    .build());

    private static <T extends Entity> EntityType<T> register(String path, EntityType<T> type) {
        return Registry.register(BuiltInRegistries.ENTITY_TYPE, WinterheartMod.id(path), type);
    }

    public static void init() {
        FabricDefaultAttributeRegistry.register(FROST_STAG, FrostStagEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(BLIZZARD_LANTERNER, BlizzardLanternerEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(RIME_SPRITE, RimeSpriteEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(GLACIER_WARDEN, GlacierWardenEntity.createAttributes());

        BiomeModifications.addSpawn(
                BiomeSelectors.includeByKey(
                        WinterheartBiomes.FROSTWOOD_FOREST,
                        Biomes.SNOWY_TAIGA),
                MobCategory.CREATURE,
                FROST_STAG,
                8, 1, 2
        );

        BiomeModifications.addSpawn(
                BiomeSelectors.includeByKey(
                        WinterheartBiomes.FROST_DUNES,
                        Biomes.ICE_SPIKES),
                MobCategory.MONSTER,
                RIME_SPRITE,
                16, 1, 2
        );

        SpawnPlacementsAccessor.winterheart$register(
                FROST_STAG,
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                WinterheartEntities::checkFrostStagSpawn
        );

        SpawnPlacementsAccessor.winterheart$register(
                RIME_SPRITE,
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                WinterheartEntities::checkRimeSpriteSpawn
        );
    }

    public static boolean checkFrostStagSpawn(EntityType<? extends Animal> type,
                                              ServerLevelAccessor level,
                                              MobSpawnType spawnType,
                                              BlockPos pos,
                                              RandomSource random) {
        BlockState below = level.getBlockState(pos.below());
        boolean validGround = below.is(BlockTags.ANIMALS_SPAWNABLE_ON)
                || below.is(Blocks.SNOW_BLOCK)
                || below.is(Blocks.GRASS_BLOCK);
        return validGround && level.getRawBrightness(pos, 0) > 8;
    }

    public static boolean checkRimeSpriteSpawn(EntityType<RimeSpriteEntity> type,
                                               ServerLevelAccessor level,
                                               MobSpawnType spawnType,
                                               BlockPos pos,
                                               RandomSource random) {
        if (level.getDifficulty() == Difficulty.PEACEFUL) return false;
        if (HearthTracker.isProtectedFromSnowdrift(level, pos)) return false;
        return Monster.isDarkEnoughToSpawn(level, pos, random);
    }
}
