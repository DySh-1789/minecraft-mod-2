package com.winterheart.entity;

import com.winterheart.registry.WinterheartItems;
import com.winterheart.registry.WinterheartParticles;
import com.winterheart.registry.WinterheartSounds;
import com.winterheart.world.HearthTracker;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class RimeSpriteEntity extends PathfinderMob {
    private int mischiefCooldown = 80;
    private int fleeDropCooldown = 0;

    public RimeSpriteEntity(EntityType<? extends RimeSpriteEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 14.0)
                .add(Attributes.MOVEMENT_SPEED, 0.34);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new WaterAvoidingRandomStrollGoal(this, 1.15));
        this.goalSelector.addGoal(2, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(3, new RandomLookAroundGoal(this));
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            if (tickCount % 4 == 0) {
                level().addParticle(WinterheartParticles.FROST_WIND_SNOW,
                        getX() + (random.nextDouble() - 0.5) * 0.4,
                        getY() + 0.5,
                        getZ() + (random.nextDouble() - 0.5) * 0.4,
                        0.0, 0.02, 0.0);
            }
            return;
        }

        if (fleeDropCooldown > 0) fleeDropCooldown--;
        if (mischiefCooldown > 0) mischiefCooldown--;

        if (!(level() instanceof ServerLevel sl)) return;

        // 1. Flee from Frost Chimes, Lit Hearths, and Eternal Hearth Lantern holders
        if (tickCount % 10 == 0) {
            BlockPos repellent = HearthTracker.findNearestRepellent(sl, blockPosition(), 11);
            if (repellent != null) {
                fleeFrom(repellent.getX() + 0.5, repellent.getZ() + 0.5);
                if (fleeDropCooldown <= 0 && HearthTracker.isNearFrostChime(sl, blockPosition(), 10)) {
                    spawnAtLocation(new ItemStack(WinterheartItems.ANCIENT_RIME_SHARD));
                    fleeDropCooldown = 1200;
                    playSound(WinterheartSounds.ENTITY_RIME_SPRITE_FLEE, 0.9F, 1.25F);
                }
                return;
            }

            Player lanternHolder = sl.getNearestPlayer(this, 8.0);
            if (lanternHolder != null && (lanternHolder.getMainHandItem().is(WinterheartItems.ETERNAL_HEARTH_LANTERN)
                    || lanternHolder.getOffhandItem().is(WinterheartItems.ETERNAL_HEARTH_LANTERN))) {
                fleeFrom(lanternHolder.getX(), lanternHolder.getZ());
                return;
            }
        }

        // 2. Mischievously pop unprotected regular torches (never destroys valuables)
        if (mischiefCooldown <= 0) {
            mischiefCooldown = 180 + random.nextInt(120);
            BlockPos origin = blockPosition();
            for (BlockPos check : BlockPos.betweenClosed(origin.offset(-3, -1, -3), origin.offset(3, 2, 3))) {
                BlockState state = sl.getBlockState(check);
                if ((state.is(Blocks.TORCH) || state.is(Blocks.WALL_TORCH))
                        && !HearthTracker.isProtectedFromSnowdrift(sl, check)) {
                    sl.destroyBlock(check, true, this);
                    sl.playSound(null, check, SoundEvents.CANDLE_EXTINGUISH, SoundSource.HOSTILE, 0.8F, 1.2F);
                    playSound(WinterheartSounds.ENTITY_RIME_SPRITE_AMBIENT, 0.9F, 1.3F);
                    break;
                }
            }
        }
    }

    public void fleeFrom(double awayX, double awayZ) {
        double dx = getX() - awayX;
        double dz = getZ() - awayZ;
        double len = Math.max(0.01, Math.sqrt(dx * dx + dz * dz));
        double tx = getX() + (dx / len) * 10.0;
        double tz = getZ() + (dz / len) * 10.0;
        getNavigation().moveTo(tx, getY(), tz, 1.45);
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return WinterheartSounds.ENTITY_RIME_SPRITE_AMBIENT;
    }

    @Nullable
    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return WinterheartSounds.ENTITY_RIME_SPRITE_HURT;
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource damageSource, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, damageSource, recentlyHit);
        if (random.nextFloat() < 0.75f) {
            spawnAtLocation(new ItemStack(WinterheartItems.ANCIENT_RIME_SHARD));
        }
    }
}
