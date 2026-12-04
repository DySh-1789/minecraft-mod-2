package com.winterheart.client.render.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.winterheart.WinterheartMod;
import com.winterheart.entity.RimeShardProjectile;
import com.winterheart.registry.WinterheartItems;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public class RimeShardRenderer extends EntityRenderer<RimeShardProjectile> {
    private static final ResourceLocation TEXTURE =
            WinterheartMod.id("textures/item/ancient_rime_shard.png");
    private final ItemRenderer itemRenderer;
    private final ItemStack shardStack = new ItemStack(WinterheartItems.ANCIENT_RIME_SHARD);

    public RimeShardRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.itemRenderer = ctx.getItemRenderer();
    }

    @Override
    public void render(RimeShardProjectile entity, float entityYaw, float partialTicks,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
        poseStack.mulPose(Axis.ZP.rotationDegrees((entity.tickCount + partialTicks) * 18.0F));
        poseStack.scale(0.85F, 0.85F, 0.85F);
        this.itemRenderer.renderStatic(
                shardStack,
                ItemDisplayContext.FIXED,
                LightTexture.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY,
                poseStack,
                buffer,
                entity.level(),
                entity.getId()
        );
        poseStack.popPose();
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(RimeShardProjectile entity) {
        return TEXTURE;
    }
}
