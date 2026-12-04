package com.winterheart.item;

import com.winterheart.registry.WinterheartEffects;
import com.winterheart.thermal.ThermalPlayerHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

import java.util.List;

public class WinterDrinkItem extends Item {
    private final UseAnim useAnim;
    private final float cozyBoost;
    private final int cozyDurationTicks;
    private final int cozyAmplifier;
    private final String tooltipKey;

    public WinterDrinkItem(Properties properties, UseAnim useAnim, float cozyBoost,
                           int cozyDurationTicks, int cozyAmplifier, String tooltipKey) {
        super(properties);
        this.useAnim = useAnim;
        this.cozyBoost = cozyBoost;
        this.cozyDurationTicks = cozyDurationTicks;
        this.cozyAmplifier = cozyAmplifier;
        this.tooltipKey = tooltipKey;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return useAnim;
    }

    @Override
    public net.minecraft.sounds.SoundEvent getEatingSound() {
        return useAnim == UseAnim.DRINK
                ? net.minecraft.sounds.SoundEvents.GENERIC_DRINK
                : super.getEatingSound();
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        ItemStack result = super.finishUsingItem(stack, level, entity);
        if (!level.isClientSide() && entity instanceof ServerPlayer sp) {
            sp.removeEffect(WinterheartEffects.CHILLED);
            sp.addEffect(new MobEffectInstance(WinterheartEffects.COZY, cozyDurationTicks, cozyAmplifier, false, true));
            ThermalPlayerHandler.boostCozy(sp, cozyBoost);
        }
        return result;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (tooltipKey != null) {
            tooltip.add(Component.translatable(tooltipKey).withStyle(ChatFormatting.GOLD));
        }
    }
}
