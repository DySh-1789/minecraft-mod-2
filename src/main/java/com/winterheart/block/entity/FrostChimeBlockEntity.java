package com.winterheart.block.entity;

import com.winterheart.registry.WinterheartBlockEntities;
import com.winterheart.registry.WinterheartSounds;
import com.winterheart.weather.BlizzardManager;
import com.winterheart.world.HearthTracker;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class FrostChimeBlockEntity extends BlockEntity {
    private int chimeTimer = 40;
    private boolean registered = false;

    public FrostChimeBlockEntity(BlockPos pos, BlockState state) {
        super(WinterheartBlockEntities.FROST_CHIME, pos, state);
    }

    @Override
    public void setRemoved() {
        if (this.level != null && !this.level.isClientSide() && registered) {
            HearthTracker.setFrostChime(this.level, this.worldPosition, false);
            registered = false;
        }
        super.setRemoved();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, FrostChimeBlockEntity be) {
        if (!be.registered) {
            HearthTracker.setFrostChime(level, pos, true);
            be.registered = true;
        }
        if (level instanceof ServerLevel serverLevel && --be.chimeTimer <= 0) {
            float intensity = BlizzardManager.getMachine(serverLevel).getIntensity();
            be.chimeTimer = (int) Math.max(45, 190 - intensity * 125) + level.random.nextInt(40);
            float pitch = 0.88F + level.random.nextFloat() * 0.28F;
            float vol = 0.35F + intensity * 0.35F;
            level.playSound(null, pos, WinterheartSounds.BLOCK_FROST_CHIME, SoundSource.BLOCKS, vol, pitch);
        }
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, FrostChimeBlockEntity be) {
        // Sound played server-side
    }
}
