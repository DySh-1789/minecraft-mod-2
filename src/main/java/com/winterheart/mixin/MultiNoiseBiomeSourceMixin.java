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
    private int winterheart$buildAttempts = 0;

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
        IdentityHashMap<Holder<Biome>, Holder<Biome>> local = winterheart$remapCache;
        if (local != null) {
            return local;
        }

        synchronized (this) {
            if (winterheart$remapCache != null) {
                return winterheart$remapCache;
            }

            BiomeSource self = (BiomeSource) (Object) this;
            Set<Holder<Biome>> possible = self.possibleBiomes();
            int currentSize = possible.size();

            Map<String, Holder<Biome>> byId = new HashMap<>(currentSize * 2);
            for (Holder<Biome> holder : possible) {
                holder.unwrapKey().ifPresent(k -> byId.put(k.location().toString(), holder));
            }

            IdentityHashMap<Holder<Biome>, Holder<Biome>> built = new IdentityHashMap<>();
            for (Map.Entry<String, String> entry : WarmBiomeRemapper.getAllMappings().entrySet()) {
                Holder<Biome> from = byId.get(entry.getKey());
                Holder<Biome> to = byId.get(entry.getValue());
                if (from != null && to != null && from != to) {
                    built.put(from, to);
                }
            }

            boolean isOverworld = byId.containsKey("minecraft:plains");
            boolean ready = !isOverworld || byId.containsKey("winterheart:frostwood_forest") || ++winterheart$buildAttempts >= 4;
            if (ready) {
                winterheart$remapCache = built;
            }
            return built;
        }
    }
}
