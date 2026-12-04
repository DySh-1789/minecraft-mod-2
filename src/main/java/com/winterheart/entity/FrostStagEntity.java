package com.winterheart.entity;

import com.winterheart.registry.WinterheartAdvancements;
import com.winterheart.registry.WinterheartEffects;
import com.winterheart.registry.WinterheartEntities;
import com.winterheart.registry.WinterheartItems;
import com.winterheart.registry.WinterheartParticles;
import com.winterheart.registry.WinterheartSounds;
import com.winterheart.world.biome.WinterheartBiomes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public class FrostStagEntity extends Animal {
    private static final TagKey<net.minecraft.world.level.levelgen.structure.Structure> SHRINE_TAG =
            TagKey.create(Registries.STRUCTURE, com.winterheart.WinterheartMod.id("shrines"));

    private int guidingTicks = 0;
    private BlockPos guideTarget = null;
    private int shedCooldown = 0;

    public FrostStagEntity(EntityType<? extends FrostStagEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 24.0)
                .add(Attributes.MOVEMENT_SPEED, 0.27);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new PanicGoal(this, 1.35));
        this.goalSelector.addGoal(2, new AvoidEntityGoal<>(this, Monster.class, 10.0F, 1.15, 1.35));
        this.goalSelector.addGoal(3, new TemptGoal(this, 1.1, Ingredient.of(WinterheartItems.LANTERN_BERRIES), false));
        this.goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 0.9));
        this.goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(WinterheartItems.LANTERN_BERRIES);
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        return WinterheartEntities.FROST_STAG.create(level);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.is(WinterheartItems.LANTERN_BERRIES)) {
            if (!level().isClientSide() && level() instanceof ServerLevel serverLevel) {
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
                player.addEffect(new MobEffectInstance(WinterheartEffects.GUIDES_BLESSING, 1200, 0, false, true));

                if (shedCooldown <= 0) {
                    spawnAtLocation(WinterheartItems.FROST_STAG_ANTLER_SHARD);
                    shedCooldown = 2400;
                }

                // Locate nearest Geothermal Springs or Winterheart Shrine to guide toward
                BlockPos target = null;
                var biomePair = serverLevel.findClosestBiome3d(
                        WinterheartBiomes::isGeothermalSprings, blockPosition(), 1600, 32, 64);
                if (biomePair != null) {
                    target = biomePair.getFirst();
                } else {
                    target = serverLevel.findNearestMapStructure(SHRINE_TAG, blockPosition(), 64, false);
                }

                this.guideTarget = target;
                this.guidingTicks = 600;
                if (player instanceof ServerPlayer sp) {
                    WinterheartAdvancements.award(sp, "guide_stag");
                    sp.displayClientMessage(Component.translatable(
                            target != null ? "message.winterheart.stag_guiding" : "message.winterheart.stag_blessed"), true);
                }
                playSound(WinterheartSounds.ENTITY_FROST_STAG_AMBIENT, 1.0F, 1.15F);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide()) {
            if (shedCooldown > 0) shedCooldown--;
            if (guidingTicks > 0) {
                guidingTicks--;
                if (guideTarget != null && guidingTicks % 20 == 0) {
                    double dx = guideTarget.getX() - getX();
                    double dz = guideTarget.getZ() - getZ();
                    double dist = Math.sqrt(dx * dx + dz * dz);
                    if (dist > 6.0) {
                        double step = Math.min(10.0, dist);
                        double tx = getX() + (dx / dist) * step;
                        double tz = getZ() + (dz / dist) * step;
                        getNavigation().moveTo(tx, getY(), tz, 1.05);
                    }
                }
                if (guidingTicks % 8 == 0 && level() instanceof ServerLevel sl) {
                    sl.sendParticles(WinterheartParticles.SPIRIT_FOOTPRINT,
                            getX(), getY() + 0.08, getZ(), 1, 0.15, 0.02, 0.15, 0.0);
                }
            }
        }
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return WinterheartSounds.ENTITY_FROST_STAG_AMBIENT;
    }

    @Nullable
    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return WinterheartSounds.ENTITY_FROST_STAG_HURT;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }
}
