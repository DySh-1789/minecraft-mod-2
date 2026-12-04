package com.winterheart.effect;

import com.winterheart.registry.WinterheartEffects;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

/**
 * Hearth warmth & comfort effect: gentle passive healing, speed boost, and chill suppression.
 * Uses entity.tickCount rather than remaining duration so periodic refreshes never freeze or accelerate healing.
 */
public class CozyEffect extends MobEffect {
    public CozyEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xF4A64A);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }

    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        if (!entity.level().isClientSide()) {
            if (entity.hasEffect(WinterheartEffects.CHILLED)) {
                entity.removeEffect(WinterheartEffects.CHILLED);
            }
            int interval = Math.max(40, 80 - amplifier * 20);
            if (entity.tickCount % interval == 0 && entity.getHealth() < entity.getMaxHealth() && entity.hurtTime == 0) {
                entity.heal(1.0F);
            }
        }
        return true;
    }
}
