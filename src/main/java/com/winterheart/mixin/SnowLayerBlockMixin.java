package com.winterheart.mixin;

import com.winterheart.entity.BlizzardLanternerEntity;
import com.winterheart.entity.FrostStagEntity;
import com.winterheart.entity.GlacierWardenEntity;
import com.winterheart.entity.RimeSpriteEntity;
import com.winterheart.registry.WinterheartEffects;
import com.winterheart.registry.WinterheartItems;
import com.winterheart.registry.WinterheartSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BlockBehaviour.class)
public abstract class SnowLayerBlockMixin {
    @Inject(method = "entityInside", at = @At("HEAD"))
    private void winterheart$deepSnowTraction(BlockState state, Level level, BlockPos pos, Entity entity, CallbackInfo ci) {
        if (!(state.getBlock() instanceof SnowLayerBlock)) return;
        int layers = state.getValue(SnowLayerBlock.LAYERS);
        if (layers < 3 || !(entity instanceof LivingEntity living)) return;

        if (living instanceof Player p && p.getAbilities().flying) return;
        if (living instanceof FrostStagEntity || living instanceof BlizzardLanternerEntity
                || living instanceof RimeSpriteEntity || living instanceof GlacierWardenEntity) {
            return;
        }
        if (living.getItemBySlot(EquipmentSlot.FEET).is(WinterheartItems.WINTER_BOOTS)
                || living.hasEffect(WinterheartEffects.GUIDES_BLESSING)) {
            return;
        }
        if (living.getControllingPassenger() instanceof LivingEntity rider) {
            if ((rider instanceof Player rp && rp.getAbilities().flying)
                    || rider.getItemBySlot(EquipmentSlot.FEET).is(WinterheartItems.WINTER_BOOTS)
                    || rider.hasEffect(WinterheartEffects.GUIDES_BLESSING)) {
                return;
            }
        }

        // Idempotent per-tick slowdown avoids compounding across block corners and preserves SMP prediction
        double slow = Math.max(0.68, 0.90 - (layers - 3) * 0.05);
        entity.makeStuckInBlock(state, new Vec3(slow, 1.0, slow));

        double dx = entity.getX() - entity.xo;
        double dz = entity.getZ() - entity.zo;
        if (!level.isClientSide() && entity.tickCount % 16 == 0
                && pos.getX() == entity.getBlockX() && pos.getZ() == entity.getBlockZ()
                && (dx * dx + dz * dz) > 0.002) {
            level.playSound(null, pos, WinterheartSounds.STEP_DEEP_SNOW, SoundSource.PLAYERS, 0.35F,
                    0.9F + level.random.nextFloat() * 0.2F);
        }
    }
}
