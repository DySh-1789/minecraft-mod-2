package com.winterheart.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

/**
 * Soft chill effect: slows movement slightly and shows light frost vignette.
 * By design, NEVER deals damage and can NEVER kill the player.
 */
public class ChilledEffect extends MobEffect {
    public ChilledEffect() {
        super(MobEffectCategory.HARMFUL, 0x89C4E8);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return false;
    }

    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        return true;
    }
}
