package com.winterheart.registry;

import com.winterheart.WinterheartMod;
import com.winterheart.effect.ChilledEffect;
import com.winterheart.effect.CozyEffect;
import com.winterheart.effect.GuidesBlessingEffect;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

public final class WinterheartEffects {
    private WinterheartEffects() {
    }

    public static final Holder<MobEffect> CHILLED = register("chilled",
            new ChilledEffect()
                    .addAttributeModifier(
                            Attributes.MOVEMENT_SPEED,
                            WinterheartMod.id("effect.chilled"),
                            -0.08,
                            AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
                    ));

    public static final Holder<MobEffect> COZY = register("cozy",
            new CozyEffect()
                    .addAttributeModifier(
                            Attributes.MOVEMENT_SPEED,
                            WinterheartMod.id("effect.cozy"),
                            0.08,
                            AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
                    ));

    public static final Holder<MobEffect> GUIDES_BLESSING = register("guides_blessing",
            new GuidesBlessingEffect()
                    .addAttributeModifier(
                            Attributes.MOVEMENT_SPEED,
                            WinterheartMod.id("effect.guides_blessing"),
                            0.14,
                            AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
                    ));

    private static Holder<MobEffect> register(String path, MobEffect effect) {
        return Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT, WinterheartMod.id(path), effect);
    }

    public static void init() {
        // Static initialization triggers registration
    }
}
