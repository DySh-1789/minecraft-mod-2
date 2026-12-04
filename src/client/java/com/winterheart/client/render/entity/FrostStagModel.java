package com.winterheart.client.render.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.winterheart.WinterheartMod;
import com.winterheart.entity.FrostStagEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

public class FrostStagModel extends HierarchicalModel<FrostStagEntity> {
    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(WinterheartMod.id("frost_stag"), "main");

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart leftAntler;
    private final ModelPart rightAntler;
    private final ModelPart frontLeftLeg;
    private final ModelPart frontRightLeg;
    private final ModelPart backLeftLeg;
    private final ModelPart backRightLeg;

    public FrostStagModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("neck").getChild("head");
        this.leftAntler = this.head.getChild("left_antler");
        this.rightAntler = this.head.getChild("right_antler");
        this.frontLeftLeg = root.getChild("front_left_leg");
        this.frontRightLeg = root.getChild("front_right_leg");
        this.backLeftLeg = root.getChild("back_left_leg");
        this.backRightLeg = root.getChild("back_right_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        root.addOrReplaceChild("body",
                CubeListBuilder.create().texOffs(0, 0).addBox(-4.5F, -4.0F, -8.0F, 9.0F, 8.0F, 16.0F),
                PartPose.offset(0.0F, 10.0F, 0.0F));

        PartDefinition neck = root.addOrReplaceChild("neck",
                CubeListBuilder.create().texOffs(0, 24).addBox(-2.5F, -7.0F, -2.5F, 5.0F, 8.0F, 5.0F),
                PartPose.offsetAndRotation(0.0F, 8.0F, -6.5F, 0.28F, 0.0F, 0.0F));

        PartDefinition head = neck.addOrReplaceChild("head",
                CubeListBuilder.create()
                        .texOffs(20, 24).addBox(-3.0F, -4.5F, -5.0F, 6.0F, 5.0F, 7.0F)
                        .texOffs(34, 0).addBox(-2.0F, -3.0F, -8.0F, 4.0F, 3.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, -7.0F, -0.5F, -0.25F, 0.0F, 0.0F));

        head.addOrReplaceChild("left_antler",
                CubeListBuilder.create()
                        .texOffs(50, 0).addBox(-0.5F, -7.0F, -0.5F, 1.0F, 7.0F, 1.0F)
                        .texOffs(50, 8).addBox(0.5F, -5.0F, -2.5F, 1.0F, 1.0F, 3.0F)
                        .texOffs(50, 12).addBox(0.5F, -7.5F, 0.5F, 1.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(2.0F, -4.5F, 0.0F, -0.15F, 0.0F, 0.35F));

        head.addOrReplaceChild("right_antler",
                CubeListBuilder.create()
                        .texOffs(50, 0).addBox(-0.5F, -7.0F, -0.5F, 1.0F, 7.0F, 1.0F)
                        .texOffs(50, 8).addBox(-1.5F, -5.0F, -2.5F, 1.0F, 1.0F, 3.0F)
                        .texOffs(50, 12).addBox(-1.5F, -7.5F, 0.5F, 1.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(-2.0F, -4.5F, 0.0F, -0.15F, 0.0F, -0.35F));

        CubeListBuilder leg = CubeListBuilder.create().texOffs(0, 38).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 10.0F, 3.0F);
        root.addOrReplaceChild("front_left_leg", leg, PartPose.offset(2.6F, 14.0F, -5.5F));
        root.addOrReplaceChild("front_right_leg", leg, PartPose.offset(-2.6F, 14.0F, -5.5F));
        root.addOrReplaceChild("back_left_leg", leg, PartPose.offset(2.6F, 14.0F, 5.5F));
        root.addOrReplaceChild("back_right_leg", leg, PartPose.offset(-2.6F, 14.0F, 5.5F));

        root.addOrReplaceChild("tail",
                CubeListBuilder.create().texOffs(14, 38).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 3.0F),
                PartPose.offset(0.0F, 8.0F, 7.5F));

        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(FrostStagEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        this.leftAntler.visible = !this.young;
        this.rightAntler.visible = !this.young;

        this.head.yRot = netHeadYaw * ((float) Math.PI / 180.0F) * 0.55F;
        this.head.xRot = -0.25F + headPitch * ((float) Math.PI / 180.0F) * 0.55F;

        float stride = Mth.cos(limbSwing * 0.6662F) * 1.15F * limbSwingAmount;
        this.frontLeftLeg.xRot = stride;
        this.backRightLeg.xRot = stride;
        this.frontRightLeg.xRot = -stride;
        this.backLeftLeg.xRot = -stride;
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, int color) {
        if (this.young) {
            poseStack.pushPose();
            poseStack.translate(0.0F, 0.675F, 0.0F);
            poseStack.scale(0.55F, 0.55F, 0.55F);
            super.renderToBuffer(poseStack, buffer, packedLight, packedOverlay, color);
            poseStack.popPose();
        } else {
            super.renderToBuffer(poseStack, buffer, packedLight, packedOverlay, color);
        }
    }
}
