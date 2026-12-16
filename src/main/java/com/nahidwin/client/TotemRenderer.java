package com.nahidwin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.nahidwin.NahIdWin;
import com.nahidwin.entity.Mood;
import com.nahidwin.entity.TotemAnim;
import com.nahidwin.entity.TotemEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class TotemRenderer extends EntityRenderer<TotemEntity> {
    private static final ResourceLocation BODY = NahIdWin.id("textures/entity/totem.png");
    private static final ResourceLocation EYES = NahIdWin.id("textures/entity/totem_eyes.png");
    private final TotemModel model;

    public TotemRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new TotemModel(context.bakeLayer(TotemModel.LAYER));
    }

    @Override
    public void render(TotemEntity totem, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        if (totem.isHidden()) return;
        TotemAnim anim = totem.getAnim();
        float t = totem.animTime(partial);
        float age = totem.tickCount + partial;
        float scale = 0.85F, spin = 0, lift = Mth.sin(age * 0.09F) * 0.08F, lean = 0;

        switch (anim) {
            case AWAKEN -> {
                float p = Mth.clamp(t / 40, 0, 1);
                float ease = 1 - (1 - p) * (1 - p) * (1 - p);
                scale *= 0.3F + 1.0F * ease;
                spin = 1080 * ease;
                lift += (ease - 1) * 0.9F;
            }
            case FURY -> scale *= 1.18F;
            case ATTACK -> lean = 35 * Mth.sin(Mth.clamp(t / 10, 0, 1) * Mth.PI);
            case CAST -> lift += Mth.clamp(t / 10, 0, 1) * 0.35F;
            case VICTORY -> {
                float p = Mth.clamp(t / 20, 0, 1);
                spin = 360 * p;
                lift += Mth.sin(p * Mth.PI) * 0.7F;
            }
            case TAUNT -> lean = Mth.sin(t * 0.4F) * 8;
            case RETURN -> {
                scale *= Mth.clamp(1 - t / 34, 0.1F, 1);
                spin = t * 30;
            }
            default -> {}
        }
        if (totem.getMood() == Mood.FURIOUS) {
            pose.translate(Mth.sin(age * 7) * 0.015F, 0, Mth.cos(age * 9) * 0.015F);
        }

        pose.pushPose();
        pose.translate(0, lift, 0);
        pose.mulPose(Axis.YP.rotationDegrees(180 - Mth.rotLerp(partial, totem.yRotO, totem.getYRot()) + spin));
        pose.scale(-scale, -scale, scale);
        pose.translate(0, -1.5F, 0);
        pose.mulPose(Axis.XP.rotationDegrees(lean));
        model.animate(anim, t, age);
        model.root().render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(BODY)), light, OverlayTexture.NO_OVERLAY);
        if (totem.isGlowingEyes()) {
            model.root().render(pose, buffers.getBuffer(RenderType.eyes(EYES)), 0xF000F0, OverlayTexture.NO_OVERLAY);
        }
        pose.popPose();
        super.render(totem, yaw, partial, pose, buffers, light);
    }

    @Override
    protected int getBlockLightLevel(TotemEntity totem, BlockPos pos) {
        return totem.isGlowingEyes() ? 15 : Math.max(7, super.getBlockLightLevel(totem, pos));
    }

    @Override
    public ResourceLocation getTextureLocation(TotemEntity totem) {
        return BODY;
    }
}
