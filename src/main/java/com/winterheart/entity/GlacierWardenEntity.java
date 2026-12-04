package com.winterheart.entity;

import com.winterheart.registry.WinterheartParticles;
import com.winterheart.registry.WinterheartSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class GlacierWardenEntity extends Monster {
    private int slamCooldown = 80;
    private int volleyCooldown = 60;

    public GlacierWardenEntity(EntityType<? extends GlacierWardenEntity> type, Level level) {
        super(type, level);
        this.xpReward = 35;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 110.0)
                .add(Attributes.ARMOR, 10.0)
                .add(Attributes.MOVEMENT_SPEED, 0.22)
                .add(Attributes.ATTACK_DAMAGE, 9.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8)
                .add(Attributes.FOLLOW_RANGE, 26.0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.05, false));
        this.goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, 0.7));
        this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 12.0F));
        this.goalSelector.addGoal(4, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (slamCooldown > 0) slamCooldown--;
        if (volleyCooldown > 0) volleyCooldown--;

        LivingEntity target = getTarget();
        if (target == null || !target.isAlive() || !(level() instanceof ServerLevel sl)) return;

        double distSq = distanceToSqr(target);

        // 1. Frost Slam AoE when close (<= 4 blocks)
        if (distSq <= 16.0 && slamCooldown <= 0) {
            slamCooldown = 100;
            playSound(WinterheartSounds.ENTITY_GLACIER_WARDEN_SLAM, 1.1F, 0.85F);
            sl.sendParticles(WinterheartParticles.FROST_WIND_SNOW,
                    getX(), getY() + 0.3, getZ(), 30, 1.8, 0.3, 1.8, 0.12);
            for (LivingEntity hit : sl.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(4.0))) {
                if (hit == this || hit instanceof GlacierWardenEntity || !hit.isAttackable()) continue;
                if (hit instanceof Player p && (p.isCreative() || p.isSpectator())) continue;
                if (!(hit instanceof Player) && hit != target && !(hit instanceof Enemy)) continue;
                if (!hasLineOfSight(hit)) continue;
                if (hit.hurt(damageSources().mobAttack(this), 6.0F)) {
                    hit.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 70, 1));
                    hit.knockback(0.9, getX() - hit.getX(), getZ() - hit.getZ());
                }
            }
        }

        // 2. 3-Shard Rime Volley (> 4 blocks, closes deadzone) with gravity arc compensation
        if (distSq > 16.0 && distSq <= 324.0 && volleyCooldown <= 0 && hasLineOfSight(target)) {
            volleyCooldown = 80;
            playSound(WinterheartSounds.ENTITY_GLACIER_WARDEN_AMBIENT, 1.0F, 1.2F);
            double horizDist = Math.sqrt((target.getX() - getX()) * (target.getX() - getX())
                    + (target.getZ() - getZ()) * (target.getZ() - getZ()));
            Vec3 aim = new Vec3(
                    target.getX() - getX(),
                    (target.getEyeY() - getEyeY()) + horizDist * 0.025,
                    target.getZ() - getZ()
            ).normalize();

            for (int i = -1; i <= 1; i++) {
                RimeShardProjectile shard = new RimeShardProjectile(level(), this);
                shard.setPos(getX(), getEyeY() - 0.2, getZ());
                Vec3 spread = aim.yRot(i * 0.16F);
                shard.shoot(spread.x, spread.y, spread.z, 1.15F, 2.0F);
                level().addFreshEntity(shard);
            }
        }
    }

    @Override
    public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("SlamCooldown", slamCooldown);
        tag.putInt("VolleyCooldown", volleyCooldown);
    }

    @Override
    public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("SlamCooldown")) {
            this.slamCooldown = Math.max(0, tag.getInt("SlamCooldown"));
        }
        if (tag.contains("VolleyCooldown")) {
            this.volleyCooldown = Math.max(0, tag.getInt("VolleyCooldown"));
        }
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return WinterheartSounds.ENTITY_GLACIER_WARDEN_AMBIENT;
    }

    @Nullable
    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return WinterheartSounds.ENTITY_GLACIER_WARDEN_HURT;
    }

    @Nullable
    @Override
    protected SoundEvent getDeathSound() {
        return WinterheartSounds.ENTITY_GLACIER_WARDEN_DEATH;
    }
}
