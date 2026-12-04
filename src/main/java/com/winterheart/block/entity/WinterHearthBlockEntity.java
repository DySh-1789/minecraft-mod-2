package com.winterheart.block.entity;

import com.winterheart.block.WinterHearthBlock;
import com.winterheart.item.relic.RimeCompassItem;
import com.winterheart.registry.WinterheartAdvancements;
import com.winterheart.registry.WinterheartBlockEntities;
import com.winterheart.registry.WinterheartEffects;
import com.winterheart.registry.WinterheartItems;
import com.winterheart.registry.WinterheartParticles;
import com.winterheart.registry.WinterheartSounds;
import com.winterheart.thermal.ThermalPlayerHandler;
import com.winterheart.world.HearthTracker;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.List;

public class WinterHearthBlockEntity extends BlockEntity {
    public static final int EMBER_LOG_BURN_TICKS = 48000;
    public static final int STANDARD_FUEL_TICKS = 6000;
    public static final int MAX_BURN_TICKS = 96000;

    private int burnTicksRemaining = 0;
    private int meltCooldown = 0;
    private int soundCooldown = 0;
    private boolean trackerRegistered = false;
    private boolean trackerLitState = false;

    public WinterHearthBlockEntity(BlockPos pos, BlockState state) {
        super(WinterheartBlockEntities.WINTER_HEARTH, pos, state);
        if (state.getValue(WinterHearthBlock.LIT)) {
            this.burnTicksRemaining = STANDARD_FUEL_TICKS;
        }
    }

    public boolean isLit() {
        return burnTicksRemaining > 0;
    }

    public int getBurnTicksRemaining() {
        return burnTicksRemaining;
    }

    @Override
    public void setRemoved() {
        if (this.level != null && !this.level.isClientSide() && trackerRegistered) {
            HearthTracker.setLitHearth(this.level, this.worldPosition, false);
            trackerRegistered = false;
            trackerLitState = false;
        }
        super.setRemoved();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, WinterHearthBlockEntity be) {
        boolean shouldBeLit = be.burnTicksRemaining > 0;
        boolean currentlyLit = state.getValue(WinterHearthBlock.LIT);

        if (shouldBeLit) {
            be.burnTicksRemaining--;
            if (!be.trackerRegistered || !be.trackerLitState) {
                HearthTracker.setLitHearth(level, pos, true);
                be.trackerRegistered = true;
                be.trackerLitState = true;
            }
            if (++be.meltCooldown >= 40) {
                be.meltCooldown = 0;
                be.clearNearbySnow(level, pos);
                be.setChanged();
            }
        } else if (!be.trackerRegistered || be.trackerLitState) {
            HearthTracker.setLitHearth(level, pos, false);
            be.trackerRegistered = true;
            be.trackerLitState = false;
        }

        boolean newLit = be.burnTicksRemaining > 0;
        if (currentlyLit != newLit) {
            level.setBlock(pos, state.setValue(WinterHearthBlock.LIT, newLit), 3);
            HearthTracker.setLitHearth(level, pos, newLit);
            be.trackerLitState = newLit;
            be.setChanged();
        }
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, WinterHearthBlockEntity be) {
        if (!state.getValue(WinterHearthBlock.LIT)) return;

        if (level.random.nextFloat() < 0.25f) {
            double x = pos.getX() + 0.35 + level.random.nextDouble() * 0.3;
            double y = pos.getY() + 0.45 + level.random.nextDouble() * 0.25;
            double z = pos.getZ() + 0.35 + level.random.nextDouble() * 0.3;
            level.addParticle(WinterheartParticles.HEARTH_EMBER, x, y, z, 0.0, 0.03, 0.0);
        }

        if (++be.soundCooldown >= 75 + level.random.nextInt(55)) {
            be.soundCooldown = 0;
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    WinterheartSounds.BLOCK_HEARTH_CRACKLE, SoundSource.BLOCKS, 0.55F, 0.92F + level.random.nextFloat() * 0.16F, false);
        }
    }

    private void clearNearbySnow(Level level, BlockPos pos) {
        for (int i = 0; i < 4; i++) {
            BlockPos check = pos.offset(level.random.nextInt(11) - 5, level.random.nextInt(3) - 1, level.random.nextInt(11) - 5);
            if (level.isLoaded(check) && level.getBlockState(check).is(Blocks.SNOW)) {
                level.removeBlock(check, false);
            }
        }
    }

    public boolean handleItemInteraction(Level level, BlockPos pos, BlockState state,
                                         Player player, InteractionHand hand, ItemStack stack) {
        if (stack.isEmpty()) return false;

        // 1. Sharing of Warmth Ritual on a lit hearth
        if (state.getValue(WinterHearthBlock.LIT)
                && (stack.is(WinterheartItems.WARMTH_BUNDLE) || stack.is(WinterheartItems.LANTERN_BERRIES))) {
            if (!level.isClientSide()) {
                boolean isBundle = stack.is(WinterheartItems.WARMTH_BUNDLE);
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
                performWarmthSharingRitual((ServerLevel) level, pos, player, isBundle);
            }
            return true;
        }

        // 2. Fueling / lighting the hearth (avoid wasting large fuel when already nearly full)
        int addedTicks = getFuelTicks(stack);
        if (addedTicks > 0) {
            if (burnTicksRemaining >= MAX_BURN_TICKS || burnTicksRemaining > MAX_BURN_TICKS - Math.min(addedTicks / 2, 6000)) {
                if (!level.isClientSide()) {
                    sendStatusMessage(player);
                }
                return false;
            }
            if (!level.isClientSide()) {
                burnTicksRemaining = Math.min(MAX_BURN_TICKS, burnTicksRemaining + addedTicks);
                if (!state.getValue(WinterHearthBlock.LIT)) {
                    level.setBlock(pos, state.setValue(WinterHearthBlock.LIT, true), 3);
                }
                HearthTracker.setLitHearth(level, pos, true);
                trackerRegistered = true;
                trackerLitState = true;

                if (!player.getAbilities().instabuild) {
                    if (stack.is(Items.FLINT_AND_STEEL)) {
                        stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
                    } else {
                        stack.shrink(1);
                    }
                }
                setChanged();
                level.playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.85F, 1.0F);
                if (player instanceof ServerPlayer serverPlayer && level instanceof ServerLevel sl) {
                    WinterheartAdvancements.award(serverPlayer, "light_hearth");
                    if (sl.structureManager().getStructureWithPieceAt(pos, RimeCompassItem.SHRINE_TAG).isValid()) {
                        WinterheartAdvancements.award(serverPlayer, "heart_of_winter");
                    }
                }
                sendStatusMessage(player);
            }
            return true;
        }

        return false;
    }

    private void performWarmthSharingRitual(ServerLevel level, BlockPos pos, Player caster, boolean strongBundle) {
        int duration = strongBundle ? 6000 : 2400;
        int amp = strongBundle ? 1 : 0;
        float cozyGain = strongBundle ? 65.0f : 35.0f;

        AABB box = new AABB(pos).inflate(14.0);
        List<ServerPlayer> players = level.getEntitiesOfClass(ServerPlayer.class, box);
        for (ServerPlayer sp : players) {
            if (sp.isSpectator()) continue;
            sp.addEffect(new MobEffectInstance(WinterheartEffects.COZY, duration, amp, false, true));
            sp.removeEffect(WinterheartEffects.CHILLED);
            ThermalPlayerHandler.boostCozy(sp, cozyGain);
            WinterheartAdvancements.award(sp, "light_hearth");
        }

        List<Villager> villagers = level.getEntitiesOfClass(Villager.class, box);
        for (Villager villager : villagers) {
            villager.addEffect(new MobEffectInstance(WinterheartEffects.COZY, duration, 0, false, true));
            villager.heal(4.0F);
        }

        level.sendParticles(WinterheartParticles.HEARTH_EMBER,
                pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5,
                28, 0.85, 0.5, 0.85, 0.05);
        level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0F, 1.15F);
        caster.displayClientMessage(Component.translatable("message.winterheart.hearth_ritual"), true);
    }

    public void sendStatusMessage(Player player) {
        if (burnTicksRemaining <= 0) {
            player.displayClientMessage(Component.translatable("message.winterheart.hearth_unlit"), true);
        } else {
            int minutes = Math.max(1, burnTicksRemaining / 1200);
            player.displayClientMessage(Component.translatable("message.winterheart.hearth_burning", minutes), true);
        }
    }

    private int getFuelTicks(ItemStack stack) {
        if (stack.is(WinterheartItems.EMBER_HEART_LOG)) {
            return EMBER_LOG_BURN_TICKS;
        }
        if (stack.is(Items.COAL) || stack.is(Items.CHARCOAL) || stack.is(ItemTags.LOGS_THAT_BURN)) {
            return STANDARD_FUEL_TICKS;
        }
        if (stack.is(ItemTags.PLANKS) || stack.is(Items.STICK)) {
            return 1800;
        }
        if (stack.is(Items.FLINT_AND_STEEL) || stack.is(Items.FIRE_CHARGE)) {
            return 2400;
        }
        return 0;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("BurnTicks", burnTicksRemaining);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.burnTicksRemaining = Math.max(0, tag.getInt("BurnTicks"));
    }
}
