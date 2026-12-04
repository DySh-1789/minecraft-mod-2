package com.winterheart.client.render.entity;

import com.winterheart.WinterheartMod;
import com.winterheart.entity.BlizzardLanternerEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

public class BlizzardLanternerModel extends HierarchicalModel<BlizzardLanternerEntity> {
    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(WinterheartMod.id("blizzard_lanterner"), "main");

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart lanternArm;
    private final ModelPart leftArm;

    public BlizzardLanternerModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("head");
        this.lanternArm = root.getChild("right_arm");
        this.leftArm = root.getChild("left_arm");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        root.addOrReplaceChild("head",
                CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));

        root.addOrReplaceChild("cloak",
                CubeListBuilder.create().texOffs(0, 16).addBox(-4.5F, 0.0F, -3.0F, 9.0F, 18.0F, 6.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));

        root.addOrReplaceChild("left_arm",
                CubeListBuilder.create().texOffs(32, 0).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 11.0F, 3.0F),
                PartPose.offset(5.5F, 1.0F, 0.0F));

        PartDefinition rightArm = root.addOrReplaceChild("right_arm",
                CubeListBuilder.create().texOffs(32, 14).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 11.0F, 3.0F),
                PartPose.offsetAndRotation(-5.5F, 1.0F, 0.0F, -0.9F, 0.0F, 0.0F));

        // Warm lantern carried in outstretched right arm
        rightArm.addOrReplaceChild("lantern",
                CubeListBuilder.create().texOffs(44, 0).addBox(-2.0F, 9.0F, -5.0F, 4.0F, 6.0F, 4.0F),
                PartPose.ZERO);

        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(BlizzardLanternerEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        this.root.y = Mth.sin(ageInTicks * 0.08F) * 1.4F;
        this.head.yRot = netHeadYaw * ((float) Math.PI / 180.0F);
        this.head.xRot = headPitch * ((float) Math.PI / 180.0F);
        this.lanternArm.xRot = -0.95F + Mth.sin(ageInTicks * 0.1F) * 0.08F;
        this.leftArm.xRot = Mth.cos(limbSwing * 0.5F) * 0.35F * limbSwingAmount;
    }
}
