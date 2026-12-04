package com.winterheart.item.relic;

import com.winterheart.entity.RimeSpriteEntity;
import com.winterheart.registry.WinterheartAdvancements;
import com.winterheart.registry.WinterheartEffects;
import com.winterheart.registry.WinterheartParticles;
import com.winterheart.registry.WinterheartSounds;
import com.winterheart.thermal.ThermalPlayerHandler;
import com.winterheart.weather.BlizzardManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.List;

public class HornOfCalmItem extends Item {
    public static final int COOLDOWN_TICKS = 12000; // 10 minutes
    public static final int CALM_DURATION_TICKS = 8400; // 7 minutes (strictly less than cooldown)

    public HornOfCalmItem(Properties properties) {
        super(properties);
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.TOOT_HORN;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 30;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        player.startUsingItem(hand);
        if (!level.isClientSide() && level instanceof ServerLevel sl) {
            sl.playSound(null, player.blockPosition(), WinterheartSounds.ITEM_HORN_OF_CALM, SoundSource.RECORDS, 2.5F, 1.0F);
            if (sl.dimension().equals(Level.OVERWORLD)) {
                BlizzardManager.calmByHorn(sl, CALM_DURATION_TICKS);
            }

            AABB area = player.getBoundingBox().inflate(24.0);
            for (ServerPlayer ally : sl.getEntitiesOfClass(ServerPlayer.class, area)) {
                if (ally.isSpectator()) continue;
                ally.removeEffect(WinterheartEffects.CHILLED);
                ally.addEffect(new MobEffectInstance(WinterheartEffects.COZY, 3600, 1, false, true));
                ThermalPlayerHandler.boostCozy(ally, 50.0f);
                WinterheartAdvancements.award(ally, "horn_of_calm");
            }
            for (RimeSpriteEntity sprite : sl.getEntitiesOfClass(RimeSpriteEntity.class, area)) {
                sprite.fleeFrom(player.getX(), player.getZ());
            }

            sl.sendParticles(WinterheartParticles.HEARTH_EMBER,
                    player.getX(), player.getY() + 1.2, player.getZ(), 32, 1.6, 0.8, 1.6, 0.06);
            player.displayClientMessage(Component.translatable("message.winterheart.horn_of_calm"), true);
            player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
        }
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.winterheart.horn_of_calm").withStyle(ChatFormatting.AQUA));
    }
}
