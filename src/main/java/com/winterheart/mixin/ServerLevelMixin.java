package com.winterheart.mixin;

import com.winterheart.config.WinterheartConfig;
import com.winterheart.weather.BlizzardManager;
import com.winterheart.weather.BlizzardPhase;
import com.winterheart.world.HearthTracker;
import com.winterheart.world.biome.WinterheartBiomes;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.BooleanSupplier;

@Mixin(ServerLevel.class)
public abstract class ServerLevelMixin {
    @Unique
    private static final ThreadLocal<BlockPos.MutableBlockPos> WINTERHEART_MUTABLE_POS =
            ThreadLocal.withInitial(BlockPos.MutableBlockPos::new);
    @Unique
    private static final ThreadLocal<BlockPos.MutableBlockPos> WINTERHEART_BELOW_POS =
            ThreadLocal.withInitial(BlockPos.MutableBlockPos::new);

    @Inject(method = "tick", at = @At("TAIL"))
    private void winterheart$tickBlizzard(BooleanSupplier hasTimeLeft, CallbackInfo ci) {
        ServerLevel level = (ServerLevel) (Object) this;
        BlizzardManager.tickOverworld(level);
    }

    @Inject(method = "tickChunk", at = @At("TAIL"))
    private void winterheart$accumulateSnowdrifts(LevelChunk chunk, int randomTickSpeed, CallbackInfo ci) {
        ServerLevel level = (ServerLevel) (Object) this;
        if (!level.dimension().equals(Level.OVERWORLD)) return;

        WinterheartConfig cfg = WinterheartConfig.get();
        if (!cfg.eternalWinterEnabled || !cfg.snowdriftAccumulationEnabled) return;

        if (BlizzardManager.getCachedOverworldPhase() != BlizzardPhase.BLIZZARD) return;

        RandomSource random = level.random;
        if (random.nextInt(8) != 0) return;

        ChunkPos chunkPos = chunk.getPos();
        int lx = random.nextInt(16);
        int lz = random.nextInt(16);

        // Guard neighbor chunks on chunk edges so block updates & light checks never trigger sync chunk loads
        if ((lx == 0 && !level.hasChunk(chunkPos.x - 1, chunkPos.z))
                || (lx == 15 && !level.hasChunk(chunkPos.x + 1, chunkPos.z))
                || (lz == 0 && !level.hasChunk(chunkPos.x, chunkPos.z - 1))
                || (lz == 15 && !level.hasChunk(chunkPos.x, chunkPos.z + 1))) {
            return;
        }

        int x = chunkPos.getMinBlockX() + lx;
        int z = chunkPos.getMinBlockZ() + lz;
        int topY = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING, lx, lz) + 1;
        if (topY <= level.getMinBuildHeight() || topY >= level.getMaxBuildHeight()) return;

        BlockPos.MutableBlockPos topPos = WINTERHEART_MUTABLE_POS.get().set(x, topY, z);

        if (WinterheartBiomes.isExempt(level.getBiome(topPos).value())) return;
        if (level.getBrightness(LightLayer.BLOCK, topPos) >= 10) return;
        if (HearthTracker.isProtectedFromSnowdrift(level, topPos)) return;

        BlockState state = chunk.getBlockState(topPos);
        if (state.is(Blocks.SNOW)) {
            int layers = state.getValue(SnowLayerBlock.LAYERS);
            if (layers < cfg.maxBlizzardSnowLayers) {
                BlockPos immutable = topPos.immutable();
                BlockState next = state.setValue(SnowLayerBlock.LAYERS, layers + 1);
                Block.pushEntitiesUp(state, next, level, immutable);
                level.setBlockAndUpdate(immutable, next);
            }
        } else if (state.isAir() && Blocks.SNOW.defaultBlockState().canSurvive(level, topPos)) {
            BlockPos.MutableBlockPos belowPos = WINTERHEART_BELOW_POS.get().set(x, topY - 1, z);
            BlockState below = chunk.getBlockState(belowPos);
            if (below.getFluidState().isEmpty() && !below.is(Blocks.ICE)) {
                level.setBlockAndUpdate(topPos.immutable(), Blocks.SNOW.defaultBlockState());
            }
        }
    }
}
