package com.winterheart.entity;

import com.winterheart.registry.WinterheartEntities;
import com.winterheart.registry.WinterheartParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;

public class RimeShardProjectile extends ThrowableProjectile {
    public RimeShardProjectile(EntityType<? extends RimeShardProjectile> entityType, Level level) {
        super(entityType, level);
    }

    public RimeShardProjectile(Level level, LivingEntity shooter) {
        super(WinterheartEntities.RIME_SHARD, shooter, level);
    }

    @Override
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
        // No extra synched data needed
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            level().addParticle(WinterheartParticles.FROST_WIND_SNOW, getX(), getY(), getZ(), 0, 0, 0);
        } else if (tickCount > 100) {
            discard();
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        Entity target = result.getEntity();
        if (!level().isClientSide()) {
            Entity owner = getOwner();
            target.hurt(damageSources().mobProjectile(this, owner instanceof LivingEntity le ? le : null), 5.0F);
            if (target instanceof LivingEntity living) {
                living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 0));
            }
            playSound(SoundEvents.GLASS_BREAK, 0.7F, 1.4F);
            discard();
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        if (!level().isClientSide() && level() instanceof ServerLevel sl) {
            BlockPos pos = result.getBlockPos();
            sl.sendParticles(WinterheartParticles.FROST_WIND_SNOW,
                    pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 6, 0.2, 0.2, 0.2, 0.02);
            playSound(SoundEvents.GLASS_BREAK, 0.6F, 1.5F);
            discard();
        }
    }
}
