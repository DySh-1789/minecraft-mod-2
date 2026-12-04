package com.winterheart.item.relic;

import com.winterheart.WinterheartMod;
import com.winterheart.world.biome.WinterheartBiomes;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.LodestoneTracker;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.Structure;

import java.util.List;
import java.util.Optional;

public class RimeCompassItem extends Item {
    public static final TagKey<Structure> SHRINE_TAG = TagKey.create(Registries.STRUCTURE, WinterheartMod.id("shrines"));
    private static final String MODE_KEY = "WinterheartTargetMode";
    private static final String MODE_SHRINE = "shrine";
    private static final String MODE_SPRINGS = "springs";

    public RimeCompassItem(Properties properties) {
        super(properties);
    }

    @SuppressWarnings("deprecation")
    public static String getMode(ItemStack stack) {
        CustomData customData = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        if (customData.isEmpty() || !customData.contains(MODE_KEY)) {
            return MODE_SHRINE;
        }
        String mode = customData.getUnsafe().getString(MODE_KEY);
        return MODE_SPRINGS.equals(mode) ? MODE_SPRINGS : MODE_SHRINE;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && level instanceof ServerLevel sl) {
            if (player.isShiftKeyDown()) {
                String current = getMode(stack);
                String next = MODE_SHRINE.equals(current) ? MODE_SPRINGS : MODE_SHRINE;
                CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putString(MODE_KEY, next));
                stack.remove(DataComponents.LODESTONE_TRACKER);
                player.displayClientMessage(Component.translatable(
                        MODE_SPRINGS.equals(next) ? "message.winterheart.compass_mode_springs" : "message.winterheart.compass_mode_shrine"), true);
                sl.playSound(null, player.blockPosition(), SoundEvents.LODESTONE_COMPASS_LOCK, SoundSource.PLAYERS, 0.7F, 1.3F);
                return InteractionResultHolder.sidedSuccess(stack, false);
            }

            if (!sl.dimension().equals(Level.OVERWORLD)) {
                player.displayClientMessage(Component.translatable("message.winterheart.compass_not_found"), true);
                player.getCooldowns().addCooldown(this, 60);
                return InteractionResultHolder.sidedSuccess(stack, false);
            }

            String mode = getMode(stack);
            BlockPos target = null;
            if (MODE_SPRINGS.equals(mode)) {
                var found = sl.findClosestBiome3d(WinterheartBiomes::isGeothermalSprings, player.blockPosition(), 1600, 64, 64);
                if (found != null) {
                    target = found.getFirst();
                }
            } else {
                target = sl.findNearestMapStructure(SHRINE_TAG, player.blockPosition(), 16, false);
            }

            if (target != null) {
                stack.set(DataComponents.LODESTONE_TRACKER, new LodestoneTracker(Optional.of(GlobalPos.of(sl.dimension(), target)), false));
                sl.playSound(null, player.blockPosition(), SoundEvents.LODESTONE_COMPASS_LOCK, SoundSource.PLAYERS, 0.9F, 1.0F);
                int dist = (int) Math.sqrt(player.blockPosition().distSqr(target));
                player.displayClientMessage(Component.translatable(
                        MODE_SPRINGS.equals(mode) ? "message.winterheart.compass_found_springs" : "message.winterheart.compass_found_shrine",
                        dist), true);
                player.getCooldowns().addCooldown(this, 40);
            } else {
                stack.remove(DataComponents.LODESTONE_TRACKER);
                player.displayClientMessage(Component.translatable("message.winterheart.compass_not_found"), true);
                player.getCooldowns().addCooldown(this, 80);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.winterheart.rime_compass").withStyle(ChatFormatting.AQUA));
        String mode = getMode(stack);
        tooltip.add(Component.translatable(
                MODE_SPRINGS.equals(mode) ? "message.winterheart.compass_mode_springs" : "message.winterheart.compass_mode_shrine")
                .withStyle(ChatFormatting.GRAY));
    }
}
