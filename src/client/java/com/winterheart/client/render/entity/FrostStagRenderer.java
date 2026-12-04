package com.winterheart.client.render.entity;

import com.winterheart.WinterheartMod;
import com.winterheart.entity.FrostStagEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class FrostStagRenderer extends MobRenderer<FrostStagEntity, FrostStagModel> {
    private static final ResourceLocation TEXTURE =
            WinterheartMod.id("textures/entity/frost_stag.png");

    public FrostStagRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new FrostStagModel(ctx.bakeLayer(FrostStagModel.LAYER_LOCATION)), 0.75F);
    }

    @Override
    public ResourceLocation getTextureLocation(FrostStagEntity entity) {
        return TEXTURE;
    }
}
