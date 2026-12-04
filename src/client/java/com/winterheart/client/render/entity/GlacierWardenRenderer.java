package com.winterheart.client.render.entity;

import com.winterheart.WinterheartMod;
import com.winterheart.entity.GlacierWardenEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class GlacierWardenRenderer extends MobRenderer<GlacierWardenEntity, GlacierWardenModel> {
    private static final ResourceLocation TEXTURE =
            WinterheartMod.id("textures/entity/glacier_warden.png");

    public GlacierWardenRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new GlacierWardenModel(ctx.bakeLayer(GlacierWardenModel.LAYER_LOCATION)), 0.95F);
    }

    @Override
    public ResourceLocation getTextureLocation(GlacierWardenEntity entity) {
        return TEXTURE;
    }
}
