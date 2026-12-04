package com.winterheart.block.entity;

import com.winterheart.block.HearthKettleBlock;
import com.winterheart.block.WinterHearthBlock;
import com.winterheart.registry.WinterheartAdvancements;
import com.winterheart.registry.WinterheartBlockEntities;
import com.winterheart.registry.WinterheartBlocks;
import com.winterheart.registry.WinterheartItems;
import com.winterheart.registry.WinterheartParticles;
import com.winterheart.registry.WinterheartSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class HearthKettleBlockEntity extends BlockEntity {
    public static final int BREW_TIME_TICKS = 100;

    private final NonNullList<ItemStack> ingredients = NonNullList.withSize(3, ItemStack.EMPTY);
    private ItemStack outputStack = ItemStack.EMPTY;
    private int servingsRemaining = 0;
    private int brewProgress = 0;
    private int soundCooldown = 0;

    public HearthKettleBlockEntity(BlockPos pos, BlockState state) {
        super(WinterheartBlockEntities.HEARTH_KETTLE, pos, state);
    }

    public void dropContents(Level level, BlockPos pos) {
        Containers.dropContents(level, pos, ingredients);
        ingredients.clear();
        if (servingsRemaining > 0 && !outputStack.isEmpty()) {
            Block.popResource(level, pos, outputStack.copyWithCount(servingsRemaining));
            servingsRemaining = 0;
            outputStack = ItemStack.EMPTY;
        }
    }

    public static boolean isHeatSourceBelow(Level level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        if (below.is(WinterheartBlocks.WINTER_HEARTH)) {
            return below.getValue(WinterHearthBlock.LIT);
        }
        if (below.is(Blocks.CAMPFIRE) || below.is(Blocks.SOUL_CAMPFIRE)) {
            return below.getValue(CampfireBlock.LIT);
        }
        return below.is(Blocks.FIRE) || below.is(Blocks.SOUL_FIRE) || below.is(Blocks.MAGMA_BLOCK);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, HearthKettleBlockEntity be) {
        boolean heated = isHeatSourceBelow(level, pos);
        Item matchedRecipe = be.matchRecipe();
        boolean canBrew = heated && matchedRecipe != null && be.servingsRemaining == 0;

        if (canBrew) {
            be.brewProgress++;
            if (be.brewProgress >= BREW_TIME_TICKS) {
                be.brewProgress = 0;
                int emptyBottlesToDrop = 0;
                for (int i = 0; i < be.ingredients.size(); i++) {
                    ItemStack ing = be.ingredients.get(i);
                    if (!ing.isEmpty() && (ing.is(Items.HONEY_BOTTLE) || ing.is(Items.POTION))) {
                        emptyBottlesToDrop++;
                    }
                    be.ingredients.set(i, ItemStack.EMPTY);
                }
                if (emptyBottlesToDrop > 0) {
                    Block.popResource(level, pos.above(), new ItemStack(Items.GLASS_BOTTLE, emptyBottlesToDrop));
                }
                be.outputStack = new ItemStack(matchedRecipe);
                be.servingsRemaining = 2;
                be.syncAndMarkDirty();
                level.playSound(null, pos, WinterheartSounds.BLOCK_KETTLE_BUBBLE, SoundSource.BLOCKS, 0.9F, 1.1F);
            }
        } else if (!heated || matchedRecipe == null) {
            be.brewProgress = 0;
        }

        boolean shouldBoil = heated && (canBrew || be.servingsRemaining > 0);
        if (state.getValue(HearthKettleBlock.BOILING) != shouldBoil) {
            level.setBlock(pos, state.setValue(HearthKettleBlock.BOILING, shouldBoil), 3);
        }
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, HearthKettleBlockEntity be) {
        if (!state.getValue(HearthKettleBlock.BOILING)) return;

        if (level.random.nextFloat() < 0.35f) {
            double x = pos.getX() + 0.35 + level.random.nextDouble() * 0.3;
            double y = pos.getY() + 0.65;
            double z = pos.getZ() + 0.35 + level.random.nextDouble() * 0.3;
            level.addParticle(WinterheartParticles.GEOTHERMAL_STEAM, x, y, z, 0.0, 0.035, 0.0);
        }

        if (++be.soundCooldown >= 45 + level.random.nextInt(35)) {
            be.soundCooldown = 0;
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.4, pos.getZ() + 0.5,
                    WinterheartSounds.BLOCK_KETTLE_BUBBLE, SoundSource.BLOCKS, 0.45F, 0.9F + level.random.nextFloat() * 0.2F, false);
        }
    }

    public boolean handleInteraction(Level level, BlockPos pos, BlockState state, Player player, ItemStack stack) {
        if (stack.isEmpty()) return false;

        if (servingsRemaining > 0 && !outputStack.isEmpty()) {
            boolean needsBowl = outputStack.is(WinterheartItems.WAYFARER_STEW);
            Item requiredContainer = needsBowl ? Items.BOWL : Items.GLASS_BOTTLE;
            if (stack.is(requiredContainer)) {
                if (!level.isClientSide()) {
                    giveServing(level, pos, player, stack, true);
                }
                return true;
            }
            return false;
        }

        // Insert ingredient ONLY when kettle has an empty slot and no ready servings (never dupe bottles on insert!)
        if (servingsRemaining == 0 && isValidIngredient(stack)) {
            for (int i = 0; i < ingredients.size(); i++) {
                if (ingredients.get(i).isEmpty()) {
                    if (!level.isClientSide()) {
                        ingredients.set(i, stack.copyWithCount(1));
                        if (!player.getAbilities().instabuild) {
                            stack.shrink(1);
                        }
                        syncAndMarkDirty();
                        level.playSound(null, pos, SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 0.7F, 1.0F);
                        sendStatus(level, pos, player);
                    }
                    return true;
                }
            }
        }

        return false;
    }

    public void handleEmptyHand(Level level, BlockPos pos, Player player) {
        if (level.isClientSide()) return;

        if (servingsRemaining > 0 && !outputStack.isEmpty()) {
            boolean needsBowl = outputStack.is(WinterheartItems.WAYFARER_STEW);
            Item container = needsBowl ? Items.BOWL : Items.GLASS_BOTTLE;
            int slot = findItemInInventory(player, container);
            if (slot >= 0) {
                ItemStack invStack = player.getInventory().getItem(slot);
                giveServing(level, pos, player, invStack, true);
                return;
            }
            if (player.getAbilities().instabuild) {
                giveServing(level, pos, player, ItemStack.EMPTY, false);
                return;
            }
            player.displayClientMessage(Component.translatable(
                    needsBowl ? "message.winterheart.kettle_need_bowl" : "message.winterheart.kettle_need_bottle"), true);
            return;
        }

        if (player.isShiftKeyDown()) {
            boolean returnedAny = false;
            for (int i = 0; i < ingredients.size(); i++) {
                if (!ingredients.get(i).isEmpty()) {
                    player.getInventory().placeItemBackInInventory(ingredients.get(i).copy());
                    ingredients.set(i, ItemStack.EMPTY);
                    returnedAny = true;
                }
            }
            if (returnedAny) {
                brewProgress = 0;
                syncAndMarkDirty();
                player.displayClientMessage(Component.translatable("message.winterheart.kettle_cleared"), true);
                return;
            }
        }

        sendStatus(level, pos, player);
    }

    private void giveServing(Level level, BlockPos pos, Player player, ItemStack containerStack, boolean consumeContainer) {
        if (consumeContainer && !player.getAbilities().instabuild && !containerStack.isEmpty()) {
            containerStack.shrink(1);
        }
        ItemStack result = outputStack.copyWithCount(1);
        player.getInventory().placeItemBackInInventory(result);
        servingsRemaining--;
        if (servingsRemaining <= 0) {
            servingsRemaining = 0;
            outputStack = ItemStack.EMPTY;
        }
        syncAndMarkDirty();
        level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 0.85F, 1.05F);
        if (player instanceof ServerPlayer serverPlayer) {
            WinterheartAdvancements.award(serverPlayer, "brew_warmth");
        }
    }

    private void syncAndMarkDirty() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            BlockState st = getBlockState();
            level.sendBlockUpdated(worldPosition, st, st, 3);
        }
    }

    private int findItemInInventory(Player player, Item item) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i).is(item)) {
                return i;
            }
        }
        return -1;
    }

    private void sendStatus(Level level, BlockPos pos, Player player) {
        if (!isHeatSourceBelow(level, pos)) {
            player.displayClientMessage(Component.translatable("message.winterheart.kettle_no_heat"), true);
            return;
        }
        if (servingsRemaining > 0 && !outputStack.isEmpty()) {
            player.displayClientMessage(Component.translatable("message.winterheart.kettle_ready",
                    outputStack.getHoverName(), servingsRemaining), true);
            return;
        }
        int count = countIngredients();
        if (count == 0) {
            player.displayClientMessage(Component.translatable("message.winterheart.kettle_empty"), true);
        } else if (matchRecipe() != null) {
            int pct = Math.min(100, (brewProgress * 100) / BREW_TIME_TICKS);
            player.displayClientMessage(Component.translatable("message.winterheart.kettle_brewing", pct), true);
        } else {
            player.displayClientMessage(Component.translatable("message.winterheart.kettle_ingredients", count), true);
        }
    }

    private int countIngredients() {
        int c = 0;
        for (ItemStack s : ingredients) {
            if (!s.isEmpty()) c++;
        }
        return c;
    }

    private boolean isValidIngredient(ItemStack stack) {
        return stack.is(WinterheartItems.LANTERN_BERRIES)
                || stack.is(Items.SNOWBALL)
                || isWaterPotion(stack)
                || stack.is(Items.SUGAR)
                || stack.is(Items.SPRUCE_SAPLING)
                || stack.is(WinterheartBlocks.FROSTWOOD_SAPLING.asItem())
                || stack.is(Items.HONEY_BOTTLE)
                || stack.is(Items.WHEAT)
                || stack.is(WinterheartItems.EMBER_HEART_LOG)
                || stack.is(Items.POTATO)
                || stack.is(Items.CARROT)
                || stack.is(Items.BROWN_MUSHROOM)
                || stack.is(Items.RED_MUSHROOM)
                || stack.is(Items.COOKED_BEEF)
                || stack.is(Items.BEEF)
                || stack.is(Items.COOKED_MUTTON)
                || stack.is(Items.MUTTON)
                || stack.is(Items.COOKED_RABBIT)
                || stack.is(Items.RABBIT);
    }

    private static boolean isWaterPotion(ItemStack stack) {
        if (!stack.is(Items.POTION)) return false;
        PotionContents contents = stack.get(DataComponents.POTION_CONTENTS);
        return contents != null && contents.is(Potions.WATER);
    }

    private Item matchRecipe() {
        boolean hasBerries = hasAny(WinterheartItems.LANTERN_BERRIES);
        if (!hasBerries) return null;

        boolean hasHoney = hasAny(Items.HONEY_BOTTLE);
        boolean hasWheatOrEmber = hasAny(Items.WHEAT) || hasAny(WinterheartItems.EMBER_HEART_LOG);
        if (hasHoney && hasWheatOrEmber) {
            return WinterheartItems.HEARTH_HONEY_DRAFT;
        }

        boolean hasWaterOrSnow = hasAny(Items.SNOWBALL) || hasWaterPotion();
        boolean hasSpice = hasAny(Items.SUGAR) || hasAny(Items.SPRUCE_SAPLING) || hasAny(WinterheartBlocks.FROSTWOOD_SAPLING.asItem());
        if (hasWaterOrSnow && hasSpice) {
            return WinterheartItems.SPICED_BERRY_BREW;
        }

        boolean hasVeggie = hasAny(Items.POTATO) || hasAny(Items.CARROT);
        boolean hasHearty = hasAny(Items.BROWN_MUSHROOM) || hasAny(Items.RED_MUSHROOM)
                || hasAny(Items.COOKED_BEEF) || hasAny(Items.BEEF)
                || hasAny(Items.COOKED_MUTTON) || hasAny(Items.MUTTON)
                || hasAny(Items.COOKED_RABBIT) || hasAny(Items.RABBIT);
        if (hasVeggie && hasHearty) {
            return WinterheartItems.WAYFARER_STEW;
        }

        return null;
    }

    private boolean hasAny(Item item) {
        for (ItemStack s : ingredients) {
            if (!s.isEmpty() && s.is(item)) return true;
        }
        return false;
    }

    private boolean hasWaterPotion() {
        for (ItemStack s : ingredients) {
            if (!s.isEmpty() && isWaterPotion(s)) return true;
        }
        return false;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, ingredients, registries);
        tag.putInt("Servings", servingsRemaining);
        tag.putInt("BrewProgress", brewProgress);
        if (!outputStack.isEmpty()) {
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(outputStack.getItem());
            tag.putString("OutputItem", id.toString());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        ingredients.clear();
        ContainerHelper.loadAllItems(tag, ingredients, registries);
        this.servingsRemaining = Math.max(0, tag.getInt("Servings"));
        this.brewProgress = Math.max(0, tag.getInt("BrewProgress"));
        this.outputStack = ItemStack.EMPTY;
        if (tag.contains("OutputItem")) {
            ResourceLocation parsed = ResourceLocation.tryParse(tag.getString("OutputItem"));
            if (parsed != null) {
                Item item = BuiltInRegistries.ITEM.get(parsed);
                if (item != Items.AIR) {
                    this.outputStack = new ItemStack(item);
                }
            }
        }
        if (this.outputStack.isEmpty()) {
            this.servingsRemaining = 0;
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
