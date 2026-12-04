package com.winterheart.client.mixin;

import com.winterheart.config.WinterheartConfig;
import com.winterheart.world.biome.WinterheartBiomes;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientLevel.class)
public abstract class ClientBiomeColorMixin {
    @Inject(method = "calculateBlockTint", at = @At("RETURN"), cancellable = true)
    private void winterheart$frostBlockTint(BlockPos pos, ColorResolver colorResolver,
                                            CallbackInfoReturnable<Integer> cir) {
        if (!WinterheartConfig.get().eternalWinterEnabled) return;
        ClientLevel level = (ClientLevel) (Object) this;
        if (!level.dimension().equals(Level.OVERWORLD)) return;

        if (colorResolver != BiomeColors.GRASS_COLOR_RESOLVER
                && colorResolver != BiomeColors.FOLIAGE_COLOR_RESOLVER) {
            return;
        }
        if (WinterheartBiomes.isGeothermalSprings(level.getBiome(pos))) return;

        if (colorResolver == BiomeColors.GRASS_COLOR_RESOLVER) {
            cir.setReturnValue(winterheart$blendFrost(cir.getReturnValue(), 0x8EB8BC, 0.45f));
        } else {
            cir.setReturnValue(winterheart$blendFrost(cir.getReturnValue(), 0x7BA9AE, 0.50f));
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
