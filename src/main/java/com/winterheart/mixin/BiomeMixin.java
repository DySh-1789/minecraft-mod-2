package com.winterheart.mixin;

import com.winterheart.config.WinterheartConfig;
import com.winterheart.world.HearthTracker;
import com.winterheart.world.biome.WinterheartBiomeDuck;
import com.winterheart.world.biome.WinterheartBiomes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Biome.class)
public abstract class BiomeMixin implements WinterheartBiomeDuck {
    @Unique
    private volatile boolean winterheart$exempt;

    @Override
    public boolean winterheart$isExempt() {
        return winterheart$exempt;
    }

    @Override
    public void winterheart$setExempt(boolean exempt) {
        this.winterheart$exempt = exempt;
    }

    @Inject(method = "hasPrecipitation", at = @At("HEAD"), cancellable = true)
    private void winterheart$alwaysHasPrecipitation(CallbackInfoReturnable<Boolean> cir) {
        if (!WinterheartConfig.get().eternalWinterEnabled) return;
        Biome self = (Biome) (Object) this;
        if (!WinterheartBiomes.isExempt(self)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "warmEnoughToRain", at = @At("HEAD"), cancellable = true)
    private void winterheart$neverWarmEnoughToRain(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (!WinterheartConfig.get().eternalWinterEnabled) return;
        Biome self = (Biome) (Object) this;
        if (!WinterheartBiomes.isExempt(self)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "getPrecipitationAt", at = @At("HEAD"), cancellable = true)
    private void winterheart$alwaysSnowPrecipitation(BlockPos pos, CallbackInfoReturnable<Biome.Precipitation> cir) {
        if (!WinterheartConfig.get().eternalWinterEnabled) return;
        Biome self = (Biome) (Object) this;
        if (!WinterheartBiomes.isExempt(self)) {
            cir.setReturnValue(Biome.Precipitation.SNOW);
        }
    }

    @Inject(method = "shouldSnow", at = @At("HEAD"), cancellable = true)
    private void winterheart$protectWarmAreasFromSnow(LevelReader level, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        Biome self = (Biome) (Object) this;
        if (WinterheartBiomes.isExempt(self) || HearthTracker.isProtectedFromSnowdrift(level, pos)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "shouldFreeze(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;Z)Z",
            at = @At("HEAD"), cancellable = true)
    private void winterheart$protectWarmHearthWater(LevelReader level, BlockPos pos, boolean mustBeAtEdge,
                                                    CallbackInfoReturnable<Boolean> cir) {
        if (HearthTracker.isNearLitHearth(level, pos, HearthTracker.HEARTH_MELT_RADIUS)) {
            cir.setReturnValue(false);
            return;
        }
        if (!WinterheartConfig.get().eternalWinterEnabled) return;
        Biome self = (Biome) (Object) this;
        if (WinterheartBiomes.isExempt(self)) {
            cir.setReturnValue(false);
        }
    }
}
