package com.winterheart.client.render.entity;

import com.winterheart.WinterheartMod;
import com.winterheart.entity.GlacierWardenEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

public class GlacierWardenModel extends HierarchicalModel<GlacierWardenEntity> {
    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(WinterheartMod.id("glacier_warden"), "main");

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart leftArm;
    private final ModelPart rightArm;
    private final ModelPart leftLeg;
    private final ModelPart rightLeg;

    public GlacierWardenModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("head");
        this.leftArm = root.getChild("left_arm");
        this.rightArm = root.getChild("right_arm");
        this.leftLeg = root.getChild("left_leg");
        this.rightLeg = root.getChild("right_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        root.addOrReplaceChild("head",
                CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.5F, -8.0F, -4.5F, 9.0F, 8.0F, 9.0F)
                        .texOffs(36, 0).addBox(-6.0F, -11.0F, -1.5F, 3.0F, 5.0F, 3.0F)
                        .texOffs(36, 8).addBox(3.0F, -11.0F, -1.5F, 3.0F, 5.0F, 3.0F),
                PartPose.offset(0.0F, -10.0F, 0.0F));

        root.addOrReplaceChild("torso",
                CubeListBuilder.create().texOffs(0, 17).addBox(-9.0F, -10.0F, -5.5F, 18.0F, 18.0F, 11.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));

        root.addOrReplaceChild("left_arm",
                CubeListBuilder.create().texOffs(0, 46).addBox(0.0F, -2.0F, -3.5F, 6.0F, 20.0F, 7.0F),
                PartPose.offset(9.5F, -7.0F, 0.0F));

        root.addOrReplaceChild("right_arm",
                CubeListBuilder.create().texOffs(26, 46).addBox(-6.0F, -2.0F, -3.5F, 6.0F, 20.0F, 7.0F),
                PartPose.offset(-9.5F, -7.0F, 0.0F));

        root.addOrReplaceChild("left_leg",
                CubeListBuilder.create().texOffs(0, 74).addBox(-3.5F, 0.0F, -3.5F, 7.0F, 16.0F, 7.0F),
                PartPose.offset(4.5F, 8.0F, 0.0F));

        root.addOrReplaceChild("right_leg",
                CubeListBuilder.create().texOffs(28, 74).addBox(-3.5F, 0.0F, -3.5F, 7.0F, 16.0F, 7.0F),
                PartPose.offset(-4.5F, 8.0F, 0.0F));

        return LayerDefinition.create(mesh, 64, 128);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(GlacierWardenEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        this.head.yRot = netHeadYaw * ((float) Math.PI / 180.0F) * 0.7F;
        this.head.xRot = headPitch * ((float) Math.PI / 180.0F) * 0.5F;

        float stride = Mth.cos(limbSwing * 0.5F) * 0.9F * limbSwingAmount;
        float swing = Mth.sin(this.attackTime * Mth.PI);
        this.leftLeg.xRot = stride;
        this.rightLeg.xRot = -stride;
        this.leftArm.xRot = -stride * 0.85F - swing * 1.4F;
        this.rightArm.xRot = stride * 0.85F - swing * 1.4F;
    }
}
