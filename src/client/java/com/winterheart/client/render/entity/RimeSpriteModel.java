package com.winterheart.client.render.entity;

import com.winterheart.WinterheartMod;
import com.winterheart.entity.RimeSpriteEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

public class RimeSpriteModel extends HierarchicalModel<RimeSpriteEntity> {
    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(WinterheartMod.id("rime_sprite"), "main");

    private final ModelPart root;
    private final ModelPart core;
    private final ModelPart leftWisp;
    private final ModelPart rightWisp;

    public RimeSpriteModel(ModelPart root) {
        this.root = root;
        this.core = root.getChild("core");
        this.leftWisp = root.getChild("left_wisp");
        this.rightWisp = root.getChild("right_wisp");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        root.addOrReplaceChild("core",
                CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.5F, -7.0F, -3.5F, 7.0F, 8.0F, 7.0F)
                        .texOffs(0, 15).addBox(-2.5F, -10.0F, -1.5F, 2.0F, 3.0F, 2.0F)
                        .texOffs(8, 15).addBox(0.5F, -10.0F, -1.5F, 2.0F, 3.0F, 2.0F),
                PartPose.offset(0.0F, 16.0F, 0.0F));

        root.addOrReplaceChild("left_wisp",
                CubeListBuilder.create().texOffs(28, 0).addBox(0.0F, -2.0F, -1.0F, 2.0F, 5.0F, 2.0F),
                PartPose.offset(4.0F, 15.0F, 0.0F));

        root.addOrReplaceChild("right_wisp",
                CubeListBuilder.create().texOffs(28, 8).addBox(-2.0F, -2.0F, -1.0F, 2.0F, 5.0F, 2.0F),
                PartPose.offset(-4.0F, 15.0F, 0.0F));

        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(RimeSpriteEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        float bob = Mth.sin(ageInTicks * 0.22F) * 1.6F;
        this.core.y = 15.0F + bob;
        this.core.yRot = netHeadYaw * ((float) Math.PI / 180.0F) + Mth.sin(ageInTicks * 0.1F) * 0.12F;
        this.leftWisp.y = 14.5F + Mth.sin(ageInTicks * 0.25F + 1.0F) * 1.5F;
        this.rightWisp.y = 14.5F + Mth.cos(ageInTicks * 0.25F + 1.0F) * 1.5F;
    }
}
