package com.nahidwin.client;

import com.nahidwin.NahIdWin;
import com.nahidwin.entity.TotemAnim;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

public class TotemModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(NahIdWin.id("totem"), "main");

    private final ModelPart root, head, body, leftArm, rightArm;

    public TotemModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("head");
        this.body = root.getChild("body");
        this.leftArm = root.getChild("left_arm");
        this.rightArm = root.getChild("right_arm");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.addOrReplaceChild("head",
                CubeListBuilder.create().texOffs(0, 0).addBox(-5, -8, -3, 10, 8, 6), PartPose.offset(0, 11, 0));
        head.addOrReplaceChild("crown",
                CubeListBuilder.create().texOffs(0, 32).addBox(-4, -10, -2, 8, 2, 4), PartPose.ZERO);
        root.addOrReplaceChild("body",
                CubeListBuilder.create().texOffs(0, 16).addBox(-3, 0, -2, 6, 10, 4), PartPose.offset(0, 11, 0));
        root.addOrReplaceChild("left_arm",
                CubeListBuilder.create().texOffs(24, 16).addBox(0, -1, -1.5F, 3, 8, 3), PartPose.offset(3, 13, 0));
        root.addOrReplaceChild("right_arm",
                CubeListBuilder.create().texOffs(24, 16).mirror().addBox(-3, -1, -1.5F, 3, 8, 3), PartPose.offset(-3, 13, 0));
        root.addOrReplaceChild("base",
                CubeListBuilder.create().texOffs(0, 40).addBox(-4, 0, -2, 8, 3, 4), PartPose.offset(0, 21, 0));
        return LayerDefinition.create(mesh, 64, 64);
    }

    public ModelPart root() { return root; }

    /**
     * @param t ticks desde o inicio da animacao
     * @param age ticks desde que a entidade existe
     */
    public void animate(TotemAnim anim, float t, float age) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float breathe = Mth.sin(age * 0.1F);
        leftArm.zRot = -0.35F - breathe * 0.1F;
        rightArm.zRot = 0.35F + breathe * 0.1F;

        switch (anim) {
            case AWAKEN -> {
                float raise = Mth.clamp((t - 25) / 20, 0, 1);
                head.xRot = (1 - raise) * 0.7F; // cabeca baixa, depois encara
                leftArm.zRot = Mth.lerp(raise, -0.05F, -2.0F);
                rightArm.zRot = -leftArm.zRot;
            }
            case FLOAT -> head.zRot = Mth.sin(age * 0.05F) * 0.08F;
            case OBSERVE -> {
                head.yRot = Mth.sin(t * 0.09F) * 0.75F;
                head.xRot = 0.12F;
            }
            case ANNOYED -> {
                leftArm.xRot = rightArm.xRot = -1.25F;
                leftArm.zRot = 0.55F;
                rightArm.zRot = -0.55F;
                head.zRot = 0.22F;
                head.yRot = Mth.sin(t * 1.3F) * 0.18F;
            }
            case FURY -> {
                float jitter = Mth.sin(age * 2.9F) * 0.12F;
                leftArm.zRot = -2.3F + jitter;
                rightArm.zRot = 2.3F - jitter;
                head.xRot = -0.2F;
                head.zRot = jitter;
                body.yRot = jitter * 0.5F;
            }
            case ATTACK -> {
                float swing = Mth.sin(Mth.clamp(t / 10, 0, 1) * Mth.PI);
                rightArm.xRot = -2.6F * swing;
                leftArm.xRot = 0.7F * swing;
                body.yRot = -0.5F * swing;
                head.xRot = 0.3F * swing;
            }
            case CAST -> {
                float lift = Mth.clamp(t / 8, 0, 1);
                leftArm.xRot = rightArm.xRot = -2.9F * lift;
                head.xRot = -0.35F * lift;
            }
            case VICTORY -> {
                rightArm.zRot = 2.9F;
                leftArm.zRot = -0.8F;
                head.xRot = -0.3F;
            }
            case TAUNT -> {
                head.zRot = -0.35F;
                rightArm.xRot = -1.5F + Mth.sin(t * 0.8F) * 0.45F; // "pode vir"
                rightArm.zRot = 0;
                leftArm.zRot = -0.9F;
            }
            case RETURN -> {
                leftArm.zRot = -1.4F;
                rightArm.zRot = 1.4F;
            }
        }
    }
}
