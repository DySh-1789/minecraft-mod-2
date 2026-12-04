package com.winterheart.client.render.entity;

import com.winterheart.WinterheartMod;
import com.winterheart.entity.BlizzardLanternerEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class BlizzardLanternerRenderer extends MobRenderer<BlizzardLanternerEntity, BlizzardLanternerModel> {
    private static final ResourceLocation TEXTURE =
            WinterheartMod.id("textures/entity/blizzard_lanterner.png");

    public BlizzardLanternerRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new BlizzardLanternerModel(ctx.bakeLayer(BlizzardLanternerModel.LAYER_LOCATION)), 0.55F);
    }

    @Override
    public ResourceLocation getTextureLocation(BlizzardLanternerEntity entity) {
        return TEXTURE;
    }
}
