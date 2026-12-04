package com.winterheart.client.render.entity;

import com.winterheart.WinterheartMod;
import com.winterheart.entity.RimeSpriteEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class RimeSpriteRenderer extends MobRenderer<RimeSpriteEntity, RimeSpriteModel> {
    private static final ResourceLocation TEXTURE =
            WinterheartMod.id("textures/entity/rime_sprite.png");

    public RimeSpriteRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new RimeSpriteModel(ctx.bakeLayer(RimeSpriteModel.LAYER_LOCATION)), 0.35F);
    }

    @Override
    public ResourceLocation getTextureLocation(RimeSpriteEntity entity) {
        return TEXTURE;
    }
}
