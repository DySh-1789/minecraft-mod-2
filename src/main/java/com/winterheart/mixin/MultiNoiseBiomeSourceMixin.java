package com.winterheart.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.winterheart.config.WinterheartConfig;
import com.winterheart.world.biome.WarmBiomeRemapper;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;

@Mixin(value = MultiNoiseBiomeSource.class, priority = 900)
public abstract class MultiNoiseBiomeSourceMixin {
    @Unique
    private volatile IdentityHashMap<Holder<Biome>, Holder<Biome>> winterheart$remapCache;
    @Unique
    private volatile int winterheart$builtEpoch = -1;

    @WrapMethod(method = "getNoiseBiome(IIILnet/minecraft/world/level/biome/Climate$Sampler;)Lnet/minecraft/core/Holder;")
    private Holder<Biome> winterheart$wrapGetNoiseBiome(int x, int y, int z, Climate.Sampler sampler,
                                                        Operation<Holder<Biome>> original) {
        Holder<Biome> result = original.call(x, y, z, sampler);
        if (!WinterheartConfig.get().replaceWarmBiomes || result == null) {
            return result;
        }
        IdentityHashMap<Holder<Biome>, Holder<Biome>> remap = winterheart$getOrBuildCache();
        if (remap.isEmpty()) {
            return result;
        }
        Holder<Biome> mapped = remap.get(result);
        return mapped != null ? mapped : result;
    }

    @Unique
    private IdentityHashMap<Holder<Biome>, Holder<Biome>> winterheart$getOrBuildCache() {
        int epoch = WarmBiomeRemapper.getCacheEpoch();
        IdentityHashMap<Holder<Biome>, Holder<Biome>> local = winterheart$remapCache;
        if (local != null && winterheart$builtEpoch == epoch) {
            return local;
        }

        synchronized (this) {
            epoch = WarmBiomeRemapper.getCacheEpoch();
            if (winterheart$remapCache != null && winterheart$builtEpoch == epoch) {
                return winterheart$remapCache;
            }

            BiomeSource self = (BiomeSource) (Object) this;
            Set<Holder<Biome>> possible = self.possibleBiomes();
            int currentSize = possible.size();

            Map<String, Holder<Biome>> byId = new HashMap<>(currentSize * 2);
            for (Holder<Biome> holder : possible) {
                holder.unwrapKey().ifPresent(k -> byId.put(k.location().toString(), holder));
            }

            boolean isOverworld = byId.containsKey("minecraft:plains") && byId.containsKey("minecraft:snowy_plains");
            IdentityHashMap<Holder<Biome>, Holder<Biome>> built = new IdentityHashMap<>();
            if (isOverworld) {
                for (Map.Entry<String, String> entry : WarmBiomeRemapper.getAllMappings().entrySet()) {
                    Holder<Biome> from = byId.get(entry.getKey());
                    Holder<Biome> to = byId.get(entry.getValue());
                    if (from != null && to != null && from != to) {
                        built.put(from, to);
                    }
                }
            }

            winterheart$remapCache = built;
            winterheart$builtEpoch = epoch;
            return built;
        }
    }
}
