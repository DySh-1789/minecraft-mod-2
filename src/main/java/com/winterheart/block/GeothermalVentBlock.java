package com.winterheart.block;

import com.winterheart.registry.WinterheartParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public class GeothermalVentBlock extends Block {
    public GeothermalVentBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextFloat() < 0.45f) {
            double x = pos.getX() + 0.3 + random.nextDouble() * 0.4;
            double y = pos.getY() + 1.05;
            double z = pos.getZ() + 0.3 + random.nextDouble() * 0.4;
            level.addParticle(WinterheartParticles.GEOTHERMAL_STEAM, x, y, z, 0.0, 0.055, 0.0);
        }
    }
}
