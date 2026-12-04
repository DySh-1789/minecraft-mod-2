package com.winterheart.entity;

import com.winterheart.registry.WinterheartAdvancements;
import com.winterheart.registry.WinterheartEffects;
import com.winterheart.registry.WinterheartItems;
import com.winterheart.registry.WinterheartParticles;
import com.winterheart.registry.WinterheartSounds;
import com.winterheart.thermal.ThermalPlayerHandler;
import com.winterheart.weather.BlizzardManager;
import com.winterheart.weather.BlizzardPhase;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public class BlizzardLanternerEntity extends PathfinderMob {
    private static final EntityDataAccessor<Boolean> DATA_GIFTED =
            SynchedEntityData.defineId(BlizzardLanternerEntity.class, EntityDataSerializers.BOOLEAN);
    private int vanishTicks = 0;
    private int calmTicks = 0;

    public BlizzardLanternerEntity(EntityType<? extends BlizzardLanternerEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_GIFTED, false);
    }

    public boolean isGifted() {
        return this.entityData.get(DATA_GIFTED);
    }

    public void setGifted(boolean value) {
        this.entityData.set(DATA_GIFTED, value);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 32.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.ATTACK_DAMAGE, 5.0)
                .add(Attributes.ATTACK_KNOCKBACK, 2.2);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.15, true));
        this.goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, 0.85));
        this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 12.0F));
        this.goalSelector.addGoal(4, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            if (tickCount % 5 == 0) {
                level().addParticle(WinterheartParticles.HEARTH_EMBER,
                        getX() + (random.nextDouble() - 0.5) * 0.4,
                        getY() + 1.25,
                        getZ() + (random.nextDouble() - 0.5) * 0.4,
                        0.0, 0.02, 0.0);
            }
            return;
        }

        if (!(level() instanceof ServerLevel sl)) return;

        if (isGifted()) {
            vanishTicks--;
            if (vanishTicks <= 0) {
                sl.sendParticles(WinterheartParticles.FROST_WIND_SNOW,
                        getX(), getY() + 1.0, getZ(), 24, 0.4, 0.6, 0.4, 0.06);
                discard();
            }
            return;
        }

        // Radiate gentle warmth to nearby players (6.5m) & guide toward nearest player in storms (up to 16m)
        if (tickCount % 20 == 0 && getTarget() == null) {
            boolean hasWarmNearby = false;
            ServerPlayer nearestApproacher = null;
            double nearestDistSq = 256.0;
            for (ServerPlayer sp : sl.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(16.0))) {
                if (sp.isSpectator()) continue;
                double dSq = sp.distanceToSqr(this);
                if (dSq <= 42.25) {
                    ThermalPlayerHandler.boostCozy(sp, 4.0f);
                    hasWarmNearby = true;
                } else if (dSq <= nearestDistSq) {
                    nearestDistSq = dSq;
                    nearestApproacher = sp;
                }
            }
            if (!hasWarmNearby && nearestApproacher != null && getNavigation().isDone()) {
                getNavigation().moveTo(nearestApproacher, 0.9);
            }
        }

        // Only naturally fade after lingering in prolonged calm weather (never fades if named or persistent)
        if (!isPersistenceRequired() && !hasCustomName() && getTarget() == null) {
            if (BlizzardManager.getMachine(sl).getPhase() == BlizzardPhase.CALM_SNOW) {
                if (++calmTicks > 1800) {
                    sl.sendParticles(WinterheartParticles.FROST_WIND_SNOW,
                            getX(), getY() + 1.0, getZ(), 16, 0.35, 0.5, 0.35, 0.04);
                    discard();
                }
            } else {
                calmTicks = 0;
            }
        }
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!isGifted() && (stack.is(WinterheartItems.WARMTH_BUNDLE) || stack.is(WinterheartItems.LANTERN_BERRIES))) {
            if (!level().isClientSide() && level() instanceof ServerLevel sl) {
                boolean isBundle = stack.is(WinterheartItems.WARMTH_BUNDLE);
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
                spawnAtLocation(new ItemStack(WinterheartItems.LANTERNER_EMBER, isBundle ? 2 : 1));
                player.addEffect(new MobEffectInstance(WinterheartEffects.COZY, 2400, 0, false, true));
                if (player instanceof ServerPlayer sp) {
                    ThermalPlayerHandler.boostCozy(sp, 45.0f);
                    WinterheartAdvancements.award(sp, "blizzard_lanterner");
                    sp.displayClientMessage(Component.translatable("message.winterheart.lanterner_gift"), true);
                }
                playSound(WinterheartSounds.ENTITY_BLIZZARD_LANTERNER_GIFT, 1.0F, 1.05F);
                sl.sendParticles(WinterheartParticles.HEARTH_EMBER,
                        getX(), getY() + 1.1, getZ(), 22, 0.45, 0.5, 0.45, 0.05);
                setGifted(true);
                vanishTicks = 30;
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Gifted", isGifted());
        tag.putInt("VanishTicks", vanishTicks);
        tag.putInt("CalmTicks", calmTicks);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.setGifted(tag.getBoolean("Gifted"));
        this.vanishTicks = Math.max(0, tag.getInt("VanishTicks"));
        this.calmTicks = Math.max(0, tag.getInt("CalmTicks"));
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return WinterheartSounds.ENTITY_BLIZZARD_LANTERNER_AMBIENT;
    }

    @Nullable
    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return WinterheartSounds.ENTITY_BLIZZARD_LANTERNER_AMBIENT;
    }
}
