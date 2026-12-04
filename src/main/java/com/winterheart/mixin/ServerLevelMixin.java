package com.winterheart.mixin;

import com.winterheart.config.WinterheartConfig;
import com.winterheart.entity.BlizzardLanternerEntity;
import com.winterheart.registry.WinterheartEntities;
import com.winterheart.weather.BlizzardManager;
import com.winterheart.weather.BlizzardPhase;
import com.winterheart.weather.BlizzardStateMachine;
import com.winterheart.world.HearthTracker;
import com.winterheart.world.biome.WinterheartBiomes;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.BooleanSupplier;

@Mixin(ServerLevel.class)
public abstract class ServerLevelMixin {
    @Inject(method = "tick", at = @At("TAIL"))
    private void winterheart$tickBlizzard(BooleanSupplier hasTimeLeft, CallbackInfo ci) {
        ServerLevel level = (ServerLevel) (Object) this;
        BlizzardManager.tickOverworld(level);
    }

    @Inject(method = "tickChunk", at = @At("TAIL"))
    private void winterheart$accumulateSnowdriftsAndLanterners(LevelChunk chunk, int randomTickSpeed, CallbackInfo ci) {
        ServerLevel level = (ServerLevel) (Object) this;
        if (!level.dimension().equals(Level.OVERWORLD)) return;

        WinterheartConfig cfg = WinterheartConfig.get();
        if (!cfg.eternalWinterEnabled || !cfg.snowdriftAccumulationEnabled) return;

        BlizzardStateMachine machine = BlizzardManager.getMachine(level);
        if (machine.getPhase() != BlizzardPhase.BLIZZARD) return;

        RandomSource random = level.random;
        ChunkPos chunkPos = chunk.getPos();

        // Gradual snowdrift accumulation during blizzards
        if (random.nextInt(3) == 0) {
            int x = chunkPos.getMinBlockX() + random.nextInt(16);
            int z = chunkPos.getMinBlockZ() + random.nextInt(16);
            BlockPos topPos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, new BlockPos(x, 0, z));

            if (!WinterheartBiomes.isGeothermalSprings(level.getBiome(topPos))
                    && !HearthTracker.isProtectedFromSnowdrift(level, topPos)) {
                BlockState state = level.getBlockState(topPos);
                if (state.is(Blocks.SNOW)) {
                    int layers = state.getValue(SnowLayerBlock.LAYERS);
                    if (layers < cfg.maxBlizzardSnowLayers) {
                        level.setBlockAndUpdate(topPos, state.setValue(SnowLayerBlock.LAYERS, layers + 1));
                    }
                } else if (state.isAir() && Blocks.SNOW.defaultBlockState().canSurvive(level, topPos)) {
                    BlockState below = level.getBlockState(topPos.below());
                    if (!below.is(Blocks.WATER) && !below.is(Blocks.ICE)) {
                        level.setBlockAndUpdate(topPos, Blocks.SNOW.defaultBlockState());
                    }
                }
            }
        }

        // Rare atmospheric Blizzard Lanterner spawn during heavy storms
        if (random.nextInt(280) == 0 && !level.players().isEmpty()) {
            ServerPlayer player = level.players().get(random.nextInt(level.players().size()));
            if (level.canSeeSky(player.blockPosition().above())
                    && level.getEntitiesOfClass(BlizzardLanternerEntity.class, player.getBoundingBox().inflate(48.0)).isEmpty()) {
                int ox = player.getBlockX() + random.nextInt(25) - 12;
                int oz = player.getBlockZ() + random.nextInt(25) - 12;
                if (Math.abs(ox - player.getBlockX()) > 6 || Math.abs(oz - player.getBlockZ()) > 6) {
                    BlockPos spawnPos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(ox, 0, oz));
                    if (level.getBlockState(spawnPos.below()).isSolid()) {
                        BlizzardLanternerEntity lanterner = WinterheartEntities.BLIZZARD_LANTERNER.create(level);
                        if (lanterner != null) {
                            lanterner.moveTo(spawnPos.getX() + 0.5, spawnPos.getY(), spawnPos.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
                            level.addFreshEntity(lanterner);
                        }
                    }
                }
            }
        }
    }
}
