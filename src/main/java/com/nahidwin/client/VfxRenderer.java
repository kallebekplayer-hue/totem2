package com.nahidwin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.nahidwin.NahIdWin;
import com.nahidwin.entity.VfxEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class VfxRenderer extends EntityRenderer<VfxEntity> {
    public static final ModelLayerLocation HAND_LAYER = new ModelLayerLocation(NahIdWin.id("hand"), "main");
    private static final ResourceLocation SIGIL = NahIdWin.id("textures/entity/sigil.png");
    private static final ResourceLocation MARK = NahIdWin.id("textures/entity/mark.png");
    private static final ResourceLocation RING = NahIdWin.id("textures/entity/ring.png");
    private static final ResourceLocation BEAM = NahIdWin.id("textures/entity/beam.png");
    private static final ResourceLocation HAND = NahIdWin.id("textures/entity/hand.png");
    private final ModelPart hand;

    public VfxRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.hand = context.bakeLayer(HAND_LAYER);
    }

    public static LayerDefinition createHandLayer() {
        MeshDefinition mesh = new MeshDefinition();
        CubeListBuilder cubes = CubeListBuilder.create()
                .texOffs(0, 0).addBox(-2, 0, -2, 4, 12, 4)   // braco
                .texOffs(0, 16).addBox(-4, 12, -1.5F, 8, 5, 3); // palma
        for (int i = 0; i < 4; i++) {
            cubes.texOffs(24, 0).addBox(-4 + i * 2.15F, 17, -1, 1.5F, 6, 2); // dedos
        }
        mesh.getRoot().addOrReplaceChild("hand", cubes, PartPose.ZERO);
        return LayerDefinition.create(mesh, 32, 32);
    }

    @Override
    public void render(VfxEntity fx, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float age = fx.tickCount + partial;
        float life = Math.max(1, fx.life());
        float fade = Mth.clamp(Math.min(age / 6, (life - age) / 8), 0, 1);
        float r = fx.radius();
        pose.pushPose();
        switch (fx.vfxType()) {
            case SIGIL -> {
                pose.mulPose(Axis.YP.rotationDegrees(age * 6));
                flat(pose, buffers, SIGIL, r * (0.4F + 0.6F * Mth.clamp(age / 8, 0, 1)), 0, fade);
            }
            case SKY_SIGIL -> {
                pose.mulPose(Axis.YP.rotationDegrees(age * (r > 10 ? 1.5F : -4)));
                flat(pose, buffers, SIGIL, r * Mth.clamp(age / 30, 0.05F, 1), 0, fade);
            }
            case MARK -> flat(pose, buffers, MARK, r, 0.04F, fade * 0.85F);
            case SHOCKRING -> {
                float p = Mth.clamp(age / life, 0, 1);
                flat(pose, buffers, RING, Math.max(0.1F, r * p), 0.1F, 1 - p * p);
            }
            case BEAM -> {
                float width = r * (0.6F + 0.4F * Mth.sin(age * 1.5F)) * fade;
                pose.mulPose(Axis.YP.rotationDegrees(age * 12));
                for (int i = 0; i < 4; i++) {
                    pose.mulPose(Axis.YP.rotationDegrees(45));
                    pillar(pose, buffers, width, 48, fade * 0.75F);
                }
            }
            case HAND -> {
                float rise = Mth.clamp(Math.min(age / 8, (life - age) / 8), 0, 1);
                float height = r * 1.45F; // altura do modelo = 23/16 blocos
                pose.translate(0, (rise - 1) * height, 0);
                pose.mulPose(Axis.YP.rotationDegrees((fx.getId() * 77) % 360 + Mth.sin(age * 0.2F) * 12));
                pose.mulPose(Axis.ZP.rotationDegrees(Mth.sin(age * 0.3F + fx.getId()) * 8));
                pose.scale(r, r, r);
                hand.render(pose, buffers.getBuffer(RenderType.entityTranslucentEmissive(HAND)),
                        0xF000F0, OverlayTexture.NO_OVERLAY);
            }
            case FLOATING_BLOCK -> {
                float p = age / life;
                pose.translate(0, Mth.sin(p * Mth.PI) * 1.8F, 0);
                pose.mulPose(Axis.YP.rotationDegrees(age * 9 + fx.getId() * 31));
                pose.mulPose(Axis.XP.rotationDegrees(age * 7));
                pose.scale(0.45F, 0.45F, 0.45F);
                pose.translate(-0.5F, -0.5F, -0.5F);
                Minecraft.getInstance().getBlockRenderer()
                        .renderSingleBlock(fx.block(), pose, buffers, light, OverlayTexture.NO_OVERLAY);
            }
        }
        pose.popPose();
    }

    private static void flat(PoseStack pose, MultiBufferSource buffers, ResourceLocation texture,
                             float r, float y, float alpha) {
        VertexConsumer c = buffers.getBuffer(RenderType.entityTranslucentEmissive(texture));
        PoseStack.Pose p = pose.last();
        vertex(c, p, -r, y, -r, 0, 0, alpha);
        vertex(c, p, -r, y, r, 0, 1, alpha);
        vertex(c, p, r, y, r, 1, 1, alpha);
        vertex(c, p, r, y, -r, 1, 0, alpha);
    }

    private static void pillar(PoseStack pose, MultiBufferSource buffers, float width, float height, float alpha) {
        VertexConsumer c = buffers.getBuffer(RenderType.entityTranslucentEmissive(BEAM));
        PoseStack.Pose p = pose.last();
        vertex(c, p, -width, 0, 0, 0, 1, alpha);
        vertex(c, p, width, 0, 0, 1, 1, alpha);
        vertex(c, p, width, height, 0, 1, 0, alpha);
        vertex(c, p, -width, height, 0, 0, 0, alpha);
    }

    private static void vertex(VertexConsumer c, PoseStack.Pose pose, float x, float y, float z,
                               float u, float v, float alpha) {
        c.addVertex(pose, x, y, z)
                .setColor(1.0F, 1.0F, 1.0F, alpha)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(0xF000F0)
                .setNormal(pose, 0, 1, 0);
    }

    @Override
    public ResourceLocation getTextureLocation(VfxEntity fx) {
        return SIGIL;
    }
}
