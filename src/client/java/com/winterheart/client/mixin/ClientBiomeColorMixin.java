package com.winterheart.client.mixin;

import com.winterheart.config.WinterheartConfig;
import com.winterheart.world.biome.WinterheartBiomes;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BiomeColors.class)
public abstract class ClientBiomeColorMixin {
    @Inject(method = "getAverageGrassColor", at = @At("RETURN"), cancellable = true)
    private static void winterheart$frostGrassTint(BlockAndTintGetter getter, BlockPos pos,
                                                   CallbackInfoReturnable<Integer> cir) {
        if (!WinterheartConfig.get().eternalWinterEnabled) return;
        if (getter instanceof ClientLevel cl && cl.dimension().equals(Level.OVERWORLD)) {
            if (!WinterheartBiomes.isGeothermalSprings(cl.getBiome(pos))) {
                cir.setReturnValue(winterheart$blendFrost(cir.getReturnValue(), 0x8EB8BC, 0.45f));
            }
        }
    }

    @Inject(method = "getAverageFoliageColor", at = @At("RETURN"), cancellable = true)
    private static void winterheart$frostFoliageTint(BlockAndTintGetter getter, BlockPos pos,
                                                     CallbackInfoReturnable<Integer> cir) {
        if (!WinterheartConfig.get().eternalWinterEnabled) return;
        if (getter instanceof ClientLevel cl && cl.dimension().equals(Level.OVERWORLD)) {
            if (!WinterheartBiomes.isGeothermalSprings(cl.getBiome(pos))) {
                cir.setReturnValue(winterheart$blendFrost(cir.getReturnValue(), 0x7BA9AE, 0.50f));
            }
        }
    }

    @Unique
    private static int winterheart$blendFrost(int rgb, int targetRgb, float factor) {
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;

        int tr = (targetRgb >> 16) & 0xFF;
        int tg = (targetRgb >> 8) & 0xFF;
        int tb = targetRgb & 0xFF;

        int nr = Math.round(r + (tr - r) * factor);
        int ng = Math.round(g + (tg - g) * factor);
        int nb = Math.round(b + (tb - b) * factor);
        return (nr << 16) | (ng << 8) | nb;
    }
}
