package com.winterheart.world.biome;

import com.winterheart.WinterheartMod;
import com.winterheart.registry.WinterheartBlocks;
import net.minecraft.world.level.levelgen.SurfaceRules;
import terrablender.api.Regions;
import terrablender.api.SurfaceRuleManager;
import terrablender.api.TerraBlenderApi;

public class WinterheartTerraBlender implements TerraBlenderApi {
    @Override
    public void onTerraBlenderInitialized() {
        WinterheartBlocks.init();
        Regions.register(new WinterheartRegion(WinterheartMod.id("overworld_region"), 20));
        SurfaceRules.RuleSource rules = WinterheartSurfaceRules.makeRules();
        SurfaceRuleManager.addSurfaceRules(
                SurfaceRuleManager.RuleCategory.OVERWORLD,
                WinterheartMod.MOD_ID,
                rules
        );
        SurfaceRuleManager.addToDefaultSurfaceRulesAtStage(
                SurfaceRuleManager.RuleCategory.OVERWORLD,
                SurfaceRuleManager.RuleStage.AFTER_BEDROCK,
                0,
                rules
        );
    }
}
