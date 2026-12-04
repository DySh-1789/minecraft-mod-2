package com.winterheart.registry;

import com.winterheart.WinterheartMod;
import com.winterheart.entity.BlizzardLanternerEntity;
import com.winterheart.entity.FrostStagEntity;
import com.winterheart.entity.GlacierWardenEntity;
import com.winterheart.entity.RimeShardProjectile;
import com.winterheart.entity.RimeSpriteEntity;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.biome.Biomes;

public final class WinterheartEntities {
    private WinterheartEntities() {
    }

    public static final EntityType<FrostStagEntity> FROST_STAG = register("frost_stag",
            EntityType.Builder.of(FrostStagEntity::new, MobCategory.CREATURE)
                    .sized(1.1F, 1.45F)
                    .clientTrackingRange(10)
                    .build());

    public static final EntityType<BlizzardLanternerEntity> BLIZZARD_LANTERNER = register("blizzard_lanterner",
            EntityType.Builder.of(BlizzardLanternerEntity::new, MobCategory.CREATURE)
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

        // Biome spawns for Frost Stag & Rime Sprite (Blizzard Lanterner spawns dynamically in blizzards)
        BiomeModifications.addSpawn(
                BiomeSelectors.includeByKey(
                        com.winterheart.world.biome.WinterheartBiomes.FROSTWOOD_FOREST,
                        Biomes.SNOWY_TAIGA),
                MobCategory.CREATURE,
                FROST_STAG,
                8, 1, 2
        );

        BiomeModifications.addSpawn(
                BiomeSelectors.includeByKey(
                        com.winterheart.world.biome.WinterheartBiomes.FROST_DUNES,
                        Biomes.ICE_SPIKES),
                MobCategory.MONSTER,
                RIME_SPRITE,
                18, 1, 3
        );

        com.winterheart.mixin.SpawnPlacementsAccessor.winterheart$register(
                FROST_STAG,
                net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND,
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                WinterheartEntities::checkAnimalOrSnowSpawn
        );
        com.winterheart.mixin.SpawnPlacementsAccessor.winterheart$register(
                RIME_SPRITE,
                net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND,
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (type, level, spawnType, pos, random) -> true
        );
    }

    public static boolean checkAnimalOrSnowSpawn(EntityType<? extends Animal> type,
                                                 net.minecraft.world.level.ServerLevelAccessor level,
                                                 net.minecraft.world.entity.MobSpawnType spawnType,
                                                 net.minecraft.core.BlockPos pos,
                                                 net.minecraft.util.RandomSource random) {
        return level.getRawBrightness(pos, 0) > 6;
    }
}
