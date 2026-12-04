package com.winterheart.item.relic;

import com.winterheart.entity.RimeSpriteEntity;
import com.winterheart.registry.WinterheartEffects;
import com.winterheart.registry.WinterheartParticles;
import com.winterheart.thermal.ThermalPlayerHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.List;

public class EternalHearthLanternItem extends Item {
    public EternalHearthLanternItem(Properties properties) {
        super(properties);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        if (!(entity instanceof Player player)) return;
        boolean held = isSelected || (player.getOffhandItem() == stack && !player.getMainHandItem().is(this));
        if (!held) return;

        if (level.isClientSide()) {
            if (level.random.nextFloat() < 0.25f) {
                level.addParticle(WinterheartParticles.HEARTH_EMBER,
                        player.getX() + (level.random.nextDouble() - 0.5) * 0.6,
                        player.getY() + 1.15,
                        player.getZ() + (level.random.nextDouble() - 0.5) * 0.6,
                        0.0, 0.025, 0.0);
            }
            return;
        }

        if (player.tickCount % 20 == 0 && level instanceof ServerLevel sl) {
            AABB aura = player.getBoundingBox().inflate(5.5);
            for (ServerPlayer ally : sl.getEntitiesOfClass(ServerPlayer.class, aura)) {
                if (ally.isSpectator()) continue;
                ally.removeEffect(WinterheartEffects.CHILLED);
                ally.addEffect(new MobEffectInstance(WinterheartEffects.COZY, 80, 0, true, false, true));
                ThermalPlayerHandler.boostCozy(ally, 3.0f);
            }
            for (RimeSpriteEntity sprite : sl.getEntitiesOfClass(RimeSpriteEntity.class, player.getBoundingBox().inflate(7.0))) {
                sprite.fleeFrom(player.getX(), player.getZ());
            }
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.winterheart.eternal_hearth_lantern").withStyle(ChatFormatting.GOLD));
    }
}
