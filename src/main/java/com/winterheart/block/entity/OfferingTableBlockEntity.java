package com.winterheart.block.entity;

import com.winterheart.block.OfferingTableBlock;
import com.winterheart.registry.WinterheartAdvancements;
import com.winterheart.registry.WinterheartBlockEntities;
import com.winterheart.registry.WinterheartEffects;
import com.winterheart.registry.WinterheartItems;
import com.winterheart.registry.WinterheartParticles;
import com.winterheart.thermal.ThermalPlayerHandler;
import com.winterheart.village.WinterheartVillagers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.List;
import java.util.UUID;

public class OfferingTableBlockEntity extends BlockEntity {
    private boolean hasOffering = false;
    private int ritualTimer = 0;
    private UUID offererUuid = null;

    public OfferingTableBlockEntity(BlockPos pos, BlockState state) {
        super(WinterheartBlockEntities.OFFERING_TABLE, pos, state);
    }

    public void dropOfferingIfActive(Level level, BlockPos pos) {
        if (hasOffering && !level.isClientSide()) {
            net.minecraft.world.Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5,
                    new ItemStack(WinterheartItems.WARMTH_BUNDLE));
            hasOffering = false;
            offererUuid = null;
        }
    }

    public boolean placeOffering(Level level, BlockPos pos, BlockState state, Player player, ItemStack stack) {
        if (!stack.is(WinterheartItems.WARMTH_BUNDLE)
                || state.getValue(OfferingTableBlock.HAS_OFFERING)
                || hasOffering) {
            return false;
        }
        if (!level.isClientSide()) {
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
            this.hasOffering = true;
            this.ritualTimer = 40;
            this.offererUuid = player.getUUID();
            level.setBlock(pos, state.setValue(OfferingTableBlock.HAS_OFFERING, true), 3);
            setChanged();
            level.playSound(null, pos, SoundEvents.BUNDLE_DROP_CONTENTS, SoundSource.BLOCKS, 0.85F, 1.0F);
        }
        return true;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, OfferingTableBlockEntity be) {
        if (!be.hasOffering || !(level instanceof ServerLevel serverLevel)) return;

        if (be.ritualTimer > 0) {
            be.ritualTimer--;
            if (be.ritualTimer % 10 == 0) {
                serverLevel.sendParticles(WinterheartParticles.HEARTH_EMBER,
                        pos.getX() + 0.5, pos.getY() + 0.95, pos.getZ() + 0.5,
                        4, 0.25, 0.15, 0.25, 0.01);
            }
            return;
        }

        List<Villager> nearbyVillagers = serverLevel.getEntitiesOfClass(Villager.class, new AABB(pos).inflate(18.0));
        boolean hasHearthkeeper = nearbyVillagers.stream()
                .anyMatch(v -> v.getVillagerData().getProfession() == WinterheartVillagers.HEARTHKEEPER);

        Item[] warmGifts = new Item[]{
                Items.TERRACOTTA, Items.BAMBOO, Items.COCOA_BEANS,
                Items.GREEN_DYE, Items.SAND, Items.OAK_SAPLING, WinterheartItems.ANCIENT_RIME_SHARD
        };
        Item giftItem = warmGifts[serverLevel.random.nextInt(warmGifts.length)];
        int count = giftItem == WinterheartItems.ANCIENT_RIME_SHARD ? 1 : 2 + serverLevel.random.nextInt(3);

        spawnGift(serverLevel, pos, new ItemStack(giftItem, count));
        spawnGift(serverLevel, pos, new ItemStack(Items.EMERALD, hasHearthkeeper ? 3 + serverLevel.random.nextInt(3) : 1));
        if (hasHearthkeeper && serverLevel.random.nextFloat() < 0.35f) {
            spawnGift(serverLevel, pos, new ItemStack(WinterheartItems.SPICED_BERRY_BREW, 1));
        }

        for (Villager v : nearbyVillagers) {
            v.addEffect(new MobEffectInstance(WinterheartEffects.COZY, 2400, 0, false, true));
        }

        if (be.offererUuid != null
                && serverLevel.getServer().getPlayerList().getPlayer(be.offererUuid) instanceof ServerPlayer sp
                && sp.level() == serverLevel) {
            sp.addEffect(new MobEffectInstance(WinterheartEffects.COZY, 3600, 0, false, true));
            ThermalPlayerHandler.boostCozy(sp, 40.0f);
            WinterheartAdvancements.award(sp, "tradition_of_giving");
            sp.displayClientMessage(Component.translatable(
                    hasHearthkeeper ? "message.winterheart.offering_accepted_keeper" : "message.winterheart.offering_accepted"), true);
        }

        serverLevel.sendParticles(WinterheartParticles.HEARTH_EMBER,
                pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5,
                20, 0.45, 0.35, 0.45, 0.04);
        serverLevel.playSound(null, pos, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.BLOCKS, 0.9F, 1.15F);

        be.hasOffering = false;
        be.offererUuid = null;
        serverLevel.setBlock(pos, state.setValue(OfferingTableBlock.HAS_OFFERING, false), 3);
        be.setChanged();
    }

    private static void spawnGift(ServerLevel level, BlockPos pos, ItemStack stack) {
        ItemEntity entity = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 1.05, pos.getZ() + 0.5, stack);
        entity.setDefaultPickUpDelay();
        level.addFreshEntity(entity);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putBoolean("HasOffering", hasOffering);
        tag.putInt("RitualTimer", ritualTimer);
        if (offererUuid != null) {
            tag.putUUID("Offerer", offererUuid);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.hasOffering = tag.getBoolean("HasOffering");
        this.ritualTimer = tag.getInt("RitualTimer");
        this.offererUuid = tag.hasUUID("Offerer") ? tag.getUUID("Offerer") : null;
    }
}
