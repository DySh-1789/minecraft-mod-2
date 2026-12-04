package com.winterheart.world.biome;

import com.winterheart.WinterheartMod;
import com.winterheart.registry.WinterheartBlocks;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;

import java.util.Optional;

public final class WinterheartFeatures {
    private WinterheartFeatures() {
    }

    public static final ResourceKey<ConfiguredFeature<?, ?>> FROSTWOOD_TREE_CONFIGURED =
            ResourceKey.create(Registries.CONFIGURED_FEATURE, WinterheartMod.id("frostwood_tree"));

    public static final TreeGrower FROSTWOOD_TREE_GROWER = new TreeGrower(
            "winterheart_frostwood",
            Optional.empty(),
            Optional.of(FROSTWOOD_TREE_CONFIGURED),
            Optional.empty()
    );

    public static void init() {
        // Ensures static class load after WinterheartBlocks
        WinterheartBlocks.init();
    }
}
