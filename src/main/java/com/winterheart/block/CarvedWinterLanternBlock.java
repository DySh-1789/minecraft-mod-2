package com.winterheart.block;

import com.winterheart.world.HearthTracker;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;

public class CarvedWinterLanternBlock extends LanternBlock {
    public CarvedWinterLanternBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        HearthTracker.setWarmLantern(level, pos, true);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock())) {
            HearthTracker.setWarmLantern(level, pos, false);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return true;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        HearthTracker.setWarmLantern(level, pos, true);
        // Gently melt excess snow layers within radius 3
        for (int i = 0; i < 4; i++) {
            BlockPos check = pos.offset(random.nextInt(7) - 3, random.nextInt(3) - 1, random.nextInt(7) - 3);
            if (level.isLoaded(check) && level.getBlockState(check).is(Blocks.SNOW)) {
                level.removeBlock(check, false);
            }
        }
    }
}
