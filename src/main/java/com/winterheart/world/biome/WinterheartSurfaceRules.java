package com.winterheart.world.biome;

import com.winterheart.registry.WinterheartBlocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Noises;
import net.minecraft.world.level.levelgen.SurfaceRules;

public final class WinterheartSurfaceRules {
    private WinterheartSurfaceRules() {
    }

    public static SurfaceRules.RuleSource makeRules() {
        SurfaceRules.ConditionSource aboveWater = SurfaceRules.waterBlockCheck(-1, 0);
        SurfaceRules.ConditionSource frostPatch = SurfaceRules.noiseCondition(Noises.SURFACE, -0.15, 0.35);
        SurfaceRules.ConditionSource lushPatch = SurfaceRules.noiseCondition(Noises.SURFACE, 0.20, 0.85);

        SurfaceRules.RuleSource snowBlock = state(Blocks.SNOW_BLOCK);
        SurfaceRules.RuleSource frostSand = state(WinterheartBlocks.FROST_SAND);
        SurfaceRules.RuleSource sand = state(Blocks.SAND);
        SurfaceRules.RuleSource sandstone = state(Blocks.SANDSTONE);
        SurfaceRules.RuleSource grassBlock = state(Blocks.GRASS_BLOCK);
        SurfaceRules.RuleSource mossBlock = state(Blocks.MOSS_BLOCK);
        SurfaceRules.RuleSource dirt = state(Blocks.DIRT);
        SurfaceRules.RuleSource basalt = state(Blocks.BASALT);
        SurfaceRules.RuleSource smoothBasalt = state(Blocks.SMOOTH_BASALT);
        SurfaceRules.RuleSource calcite = state(Blocks.CALCITE);

        // Frost Dunes: drifted snow & frost_sand top layer over regular sand/sandstone so sand remains plentiful
        SurfaceRules.RuleSource frostDunesRule = SurfaceRules.ifTrue(
                SurfaceRules.isBiome(WinterheartBiomes.FROST_DUNES),
                SurfaceRules.sequence(
                        SurfaceRules.ifTrue(
                                SurfaceRules.ON_FLOOR,
                                SurfaceRules.ifTrue(
                                        aboveWater,
                                        SurfaceRules.ifTrue(frostPatch, snowBlock)
                                )
                        ),
                        SurfaceRules.ifTrue(SurfaceRules.ON_FLOOR, frostSand),
                        SurfaceRules.ifTrue(SurfaceRules.UNDER_FLOOR, sand),
                        SurfaceRules.ifTrue(SurfaceRules.DEEP_UNDER_FLOOR, sandstone)
                )
        );

        // Ancient Frostwood Forest: snowy moss & frost grass over dirt
        SurfaceRules.RuleSource frostwoodRule = SurfaceRules.ifTrue(
                SurfaceRules.isBiome(WinterheartBiomes.FROSTWOOD_FOREST),
                SurfaceRules.sequence(
                        SurfaceRules.ifTrue(
                                SurfaceRules.ON_FLOOR,
                                SurfaceRules.ifTrue(
                                        aboveWater,
                                        SurfaceRules.sequence(
                                                SurfaceRules.ifTrue(frostPatch, mossBlock),
                                                grassBlock
                                        )
                                )
                        ),
                        SurfaceRules.ifTrue(SurfaceRules.UNDER_FLOOR, dirt)
                )
        );

        // Geothermal Springs: moss/grass banks mixed with calcite & smooth basalt around warm pools
        SurfaceRules.RuleSource geothermalRule = SurfaceRules.ifTrue(
                SurfaceRules.isBiome(WinterheartBiomes.GEOTHERMAL_SPRINGS),
                SurfaceRules.sequence(
                        SurfaceRules.ifTrue(
                                SurfaceRules.ON_FLOOR,
                                SurfaceRules.ifTrue(
                                        aboveWater,
                                        SurfaceRules.sequence(
                                                SurfaceRules.ifTrue(lushPatch, grassBlock),
                                                SurfaceRules.ifTrue(frostPatch, calcite),
                                                mossBlock
                                        )
                                )
                        ),
                        SurfaceRules.ifTrue(SurfaceRules.ON_FLOOR, smoothBasalt),
                        SurfaceRules.ifTrue(SurfaceRules.UNDER_FLOOR, basalt)
                )
        );

        return SurfaceRules.sequence(
                SurfaceRules.ifTrue(SurfaceRules.abovePreliminarySurface(), SurfaceRules.sequence(
                        frostDunesRule,
                        frostwoodRule,
                        geothermalRule
                ))
        );
    }

    private static SurfaceRules.RuleSource state(Block block) {
        return SurfaceRules.state(block.defaultBlockState());
    }
}
