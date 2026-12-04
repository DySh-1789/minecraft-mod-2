package com.winterheart.world.biome;

import com.winterheart.WinterheartMod;
import com.winterheart.registry.WinterheartBlocks;
import terrablender.api.Regions;
import terrablender.api.SurfaceRuleManager;
import terrablender.api.TerraBlenderApi;

public class WinterheartTerraBlender implements TerraBlenderApi {
    @Override
    public void onTerraBlenderInitialized() {
        WinterheartBlocks.init();
        Regions.register(new WinterheartRegion(WinterheartMod.id("overworld_region"), 20));
        SurfaceRuleManager.addSurfaceRules(
                SurfaceRuleManager.RuleCategory.OVERWORLD,
                WinterheartMod.MOD_ID,
                WinterheartSurfaceRules.makeRules()
        );
    }
}
