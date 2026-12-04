package com.winterheart.entity;

import com.winterheart.config.WinterheartConfig;
import com.winterheart.network.WinterheartNetworking;
import com.winterheart.registry.WinterheartAdvancements;
import com.winterheart.registry.WinterheartEffects;
import com.winterheart.registry.WinterheartEntities;
import com.winterheart.registry.WinterheartItems;
import com.winterheart.registry.WinterheartSounds;
import com.winterheart.world.WinterSearchCache;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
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
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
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
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import org.jetbrains.annotations.Nullable;

public class FrostStagEntity extends Animal {
    private static final TagKey<Structure> SHRINE_TAG =
            TagKey.create(Registries.STRUCTURE, com.winterheart.WinterheartMod.id("shrines"));

    private int guidingTicks = 0;
    private BlockPos guideTarget = null;
    private int shedCooldown = 0;
    private int searchCooldown = 0;
    private double lastTrackX = Double.NaN;
    private double lastTrackZ = Double.NaN;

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
        this.goalSelector.addGoal(3, new BreedGoal(this, 1.0));
        this.goalSelector.addGoal(4, new TemptGoal(this, 1.1, Ingredient.of(WinterheartItems.LANTERN_BERRIES), false));
        this.goalSelector.addGoal(5, new FollowParentGoal(this, 1.1));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.9));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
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
                boolean consumedForBreed = false;
                if (this.isBaby()) {
                    this.usePlayerItem(player, hand, stack);
                    this.ageUp(getSpeedUpSecondsWhenFeeding(-this.getAge()), true);
                    consumedForBreed = true;
                } else if (this.getAge() == 0 && this.canFallInLove()) {
                    this.usePlayerItem(player, hand, stack);
                    this.setInLove(player);
                    consumedForBreed = true;
                }

                if (!consumedForBreed) {
                    if (guidingTicks > 0 && shedCooldown > 0) {
                        return InteractionResult.PASS;
                    }
                    if (!player.getAbilities().instabuild) {
                        stack.shrink(1);
                    }
                }

                if (!this.isBaby()) {
                    player.addEffect(new MobEffectInstance(WinterheartEffects.GUIDES_BLESSING, 1200, 0, false, true));

                    if (shedCooldown <= 0) {
                        spawnAtLocation(WinterheartItems.FROST_STAG_ANTLER_SHARD);
                        shedCooldown = 2400;
                    }

                    if (guidingTicks <= 0 && searchCooldown <= 0 && serverLevel.dimension().equals(Level.OVERWORLD)) {
                        if (WinterSearchCache.tryConsumePlayerSearchBudget(player.getUUID(), serverLevel.getGameTime(), 200L)) {
                            BlockPos target = WinterSearchCache.findNearestGeothermalSprings(serverLevel, blockPosition(), 800);
                            if (target == null) {
                                target = WinterSearchCache.findNearestShrine(serverLevel, blockPosition(), 6);
                            }
                            this.guideTarget = target;
                            this.searchCooldown = 400;
                        }
                    }

                    if (this.guideTarget != null && serverLevel.dimension().equals(Level.OVERWORLD)) {
                        this.guidingTicks = 600;
                        this.lastTrackX = getX();
                        this.lastTrackZ = getZ();
                    }
                    if (player instanceof ServerPlayer sp) {
                        WinterheartAdvancements.award(sp, "guide_stag");
                        sp.displayClientMessage(Component.translatable(
                                guideTarget != null ? "message.winterheart.stag_guiding" : "message.winterheart.stag_blessed"), true);
                    }
                    playSound(WinterheartSounds.ENTITY_FROST_STAG_AMBIENT, 1.0F, 1.15F);
                }
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide() && level() instanceof ServerLevel sl) {
            if (shedCooldown > 0) shedCooldown--;
            if (searchCooldown > 0) searchCooldown--;

            if (!sl.dimension().equals(Level.OVERWORLD)) {
                guideTarget = null;
                guidingTicks = 0;
                return;
            }

            if (guidingTicks > 0) {
                guidingTicks--;
                if (guideTarget != null && guidingTicks % 20 == 0) {
                    double dx = guideTarget.getX() - getX();
                    double dz = guideTarget.getZ() - getZ();
                    double dist = Math.sqrt(dx * dx + dz * dz);
                    if (dist <= 6.0) {
                        guideTarget = null;
                        guidingTicks = 0;
                    } else {
                        double step = Math.min(10.0, dist);
                        double tx = getX() + (dx / dist) * step;
                        double tz = getZ() + (dz / dist) * step;
                        if (sl.hasChunk(Mth.floor(tx) >> 4, Mth.floor(tz) >> 4)) {
                            int ty = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(tx), Mth.floor(tz));
                            getNavigation().moveTo(tx, ty, tz, 1.05);
                        }
                    }
                }
                if (guidingTicks % 8 == 0 && guideTarget != null && onGround() && WinterheartConfig.get().footprintsEnabled) {
                    double tdx = Double.isNaN(lastTrackX) ? 1.0 : getX() - lastTrackX;
                    double tdz = Double.isNaN(lastTrackZ) ? 1.0 : getZ() - lastTrackZ;
                    if (tdx * tdx + tdz * tdz >= 0.36) {
                        lastTrackX = getX();
                        lastTrackZ = getZ();
                        float yawRad = (float) Math.toRadians(getYRot());
                        for (ServerPlayer sp : sl.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(32.0))) {
                            if (!sp.isSpectator()) {
                                WinterheartNetworking.sendFootprintSpawn(sp, getX(), getY() + 0.02, getZ(), yawRad, true);
                            }
                        }
                    }
                }
            }
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("GuidingTicks", guidingTicks);
        tag.putInt("ShedCooldown", shedCooldown);
        tag.putInt("SearchCooldown", searchCooldown);
        if (guideTarget != null) {
            tag.putBoolean("HasGuideTarget", true);
            tag.putInt("GuideX", guideTarget.getX());
            tag.putInt("GuideY", guideTarget.getY());
            tag.putInt("GuideZ", guideTarget.getZ());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.guidingTicks = Math.max(0, tag.getInt("GuidingTicks"));
        this.shedCooldown = Math.max(0, tag.getInt("ShedCooldown"));
        this.searchCooldown = Math.max(0, tag.getInt("SearchCooldown"));
        if (tag.getBoolean("HasGuideTarget")) {
            this.guideTarget = new BlockPos(tag.getInt("GuideX"), tag.getInt("GuideY"), tag.getInt("GuideZ"));
        } else {
            this.guideTarget = null;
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
