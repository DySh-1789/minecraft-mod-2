package com.winterheart.mixin;

import com.winterheart.config.WinterheartConfig;
import com.winterheart.world.biome.WarmBiomeRemapper;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Mixin(MultiNoiseBiomeSource.class)
public abstract class MultiNoiseBiomeSourceMixin {
    @Unique
    private volatile Map<String, Holder<Biome>> winterheart$biomeCache;

    @Inject(method = "getNoiseBiome(IIILnet/minecraft/world/level/biome/Climate$Sampler;)Lnet/minecraft/core/Holder;",
            at = @At("RETURN"), cancellable = true)
    private void winterheart$remapWarmBiomes(int x, int y, int z, Climate.Sampler sampler,
                                             CallbackInfoReturnable<Holder<Biome>> cir) {
        if (!WinterheartConfig.get().replaceWarmBiomes) return;

        Holder<Biome> original = cir.getReturnValue();
        if (original == null) return;

        ResourceLocation origKey = original.unwrapKey().map(k -> k.location()).orElse(null);
        if (origKey == null) return;

        String origId = origKey.toString();
        if (!WarmBiomeRemapper.isWarmBiomeId(origId)) return;

        Map<String, Holder<Biome>> cache = winterheart$getOrBuildCache();
        String targetId = WarmBiomeRemapper.remapId(origId);
        Holder<Biome> replacement = cache.get(targetId);
        if (replacement != null) {
            cir.setReturnValue(replacement);
        }
    }

    @Unique
    private Map<String, Holder<Biome>> winterheart$getOrBuildCache() {
        Map<String, Holder<Biome>> local = winterheart$biomeCache;
        if (local != null) return local;

        Map<String, Holder<Biome>> built = new ConcurrentHashMap<>();
        BiomeSource self = (BiomeSource) (Object) this;
        for (Holder<Biome> holder : self.possibleBiomes()) {
            holder.unwrapKey().ifPresent(k -> built.put(k.location().toString(), holder));
        }
        winterheart$biomeCache = built;
        return built;
    }
}
