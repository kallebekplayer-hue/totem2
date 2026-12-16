package com.nahidwin.client;

import com.nahidwin.NahIdWin;
import com.nahidwin.config.ClientConfig;
import com.nahidwin.network.FxPacket;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Efeitos cinematograficos no cliente. Nada aqui altera o jogo, so o que se ve e ouve. */
@Mod.EventBusSubscriber(modid = NahIdWin.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ClientFx {

    /** Um efeito com duracao; envelope() sobe e desce suavemente. */
    private static final class Timer {
        int left, total;
        float power;
        int focus = -1;
        String text = "";

        void start(int ticks, float value) {
            left = total = Math.max(1, ticks);
            power = value;
        }

        void tick() { if (left > 0) left--; }
        void stop() { left = 0; }
        boolean active() { return left > 0; }

        float envelope(float partial) {
            if (!active()) return 0;
            float elapsed = total - left + partial;
            float fade = Math.min(8, total / 3.0F) + 0.001F;
            return Mth.clamp(Math.min(elapsed / fade, (left - partial) / fade), 0, 1) * power;
        }
    }

    private static final Timer SHAKE = new Timer(), DARK = new Timer(), AWAKEN = new Timer(),
            SILENCE = new Timer(), DISTORT = new Timer(), FLASH = new Timer(), TITLE = new Timer();
    private static final Timer[] ALL = {SHAKE, DARK, AWAKEN, SILENCE, DISTORT, FLASH, TITLE};

    public static void handle(FxPacket p) {
        Minecraft mc = Minecraft.getInstance();
        switch (p.kind()) {
            case SOUND -> mc.getSoundManager().play(new SimpleSoundInstance(ResourceLocation.parse(p.sound()),
                    SoundSource.PLAYERS, ClientConfig.SOUND_VOLUME.get().floatValue(), p.intensity(),
                    SoundInstance.createUnseededRandom(), false, 0, SoundInstance.Attenuation.LINEAR,
                    p.x(), p.y(), p.z(), false));
            case SHAKE -> SHAKE.start(p.duration(), p.intensity());
            case DARKEN -> DARK.start(p.duration(), p.intensity());
            case AWAKEN -> {
                AWAKEN.start(p.duration(), p.intensity());
                AWAKEN.focus = p.entityId();
            }
            case SILENCE -> {
                SILENCE.start(p.duration(), p.intensity());
                mc.getSoundManager().stop(null, SoundSource.MUSIC);
                mc.getSoundManager().stop(null, SoundSource.AMBIENT);
                mc.getSoundManager().stop(null, SoundSource.RECORDS);
                mc.getSoundManager().stop(null, SoundSource.WEATHER);
            }
            case DISTORT -> DISTORT.start(p.duration(), p.intensity());
            case FLASH -> FLASH.start(p.duration(), p.intensity());
            case TITLE -> {
                TITLE.start(p.duration(), p.intensity());
                TITLE.text = p.sound();
            }
            case RESET -> reset();
        }
    }

    private static void reset() {
        for (Timer t : ALL) t.stop();
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent.Post event) {
        if (Minecraft.getInstance().isPaused()) return;
        for (Timer t : ALL) t.tick();
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        reset();
    }

    @SubscribeEvent
    public static void onSound(PlaySoundEvent event) {
        SoundInstance sound = event.getSound();
        if (SILENCE.active() && sound != null && !sound.getLocation().getNamespace().equals(NahIdWin.MODID)) {
            event.setSound(null);
        }
    }

    @SubscribeEvent
    public static void onCamera(ViewportEvent.ComputeCameraAngles event) {
        if (!ClientConfig.CAMERA_EFFECTS.get()) return;
        float partial = (float) event.getPartialTick();
        Minecraft mc = Minecraft.getInstance();

        if (AWAKEN.active() && mc.level != null) {
            Entity totem = mc.level.getEntity(AWAKEN.focus);
            if (totem != null) {
                Vec3 d = totem.getPosition(partial).add(0, 0.7, 0).subtract(event.getCamera().getPosition());
                float yaw = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90;
                float pitch = (float) -(Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG);
                float w = AWAKEN.envelope(partial) * 0.9F;
                event.setYaw(event.getYaw() + Mth.wrapDegrees(yaw - event.getYaw()) * w);
                event.setPitch(Mth.lerp(w, event.getPitch(), pitch));
                event.setRoll(event.getRoll() + 6 * w);
            }
        }
        float t = mc.level == null ? 0 : (mc.level.getGameTime() % 24000) + partial;
        float shake = SHAKE.envelope(partial) * ClientConfig.SHAKE_INTENSITY.get().floatValue();
        if (shake > 0) {
            event.setYaw(event.getYaw() + Mth.sin(t * 2.7F) * shake);
            event.setPitch(event.getPitch() + Mth.cos(t * 3.3F) * shake);
            event.setRoll(event.getRoll() + Mth.sin(t * 4.1F) * shake * 0.8F);
        }
        float warp = DISTORT.envelope(partial);
        if (warp > 0) event.setRoll(event.getRoll() + Mth.sin(t * 0.18F) * 2.5F * warp);
    }

    @SubscribeEvent
    public static void onFov(ViewportEvent.ComputeFov event) {
        if (!ClientConfig.CAMERA_EFFECTS.get()) return;
        float partial = (float) event.getPartialTick();
        double fov = event.getFOV();
        fov *= 1 - 0.22 * AWAKEN.envelope(partial);
        float warp = DISTORT.envelope(partial);
        if (warp > 0) fov *= 1 + 0.04 * warp * Math.sin(System.currentTimeMillis() / 120.0);
        event.setFOV(fov);
    }

    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        if (!ClientConfig.SCREEN_EFFECTS.get()) return;
        float partial = (float) event.getPartialTick();
        float dark = DARK.envelope(partial);
        float rage = DISTORT.envelope(partial);
        event.setRed(Mth.lerp(rage * 0.6F, event.getRed() * (1 - dark * 0.9F), 0.35F));
        event.setGreen(event.getGreen() * (1 - dark * 0.9F) * (1 - rage * 0.6F));
        event.setBlue(event.getBlue() * (1 - dark * 0.8F) * (1 - rage * 0.6F));
    }

    @SubscribeEvent
    public static void onFog(ViewportEvent.RenderFog event) {
        if (!ClientConfig.SCREEN_EFFECTS.get()) return;
        float dark = DARK.envelope((float) event.getPartialTick());
        if (dark <= 0) return;
        event.setNearPlaneDistance(Mth.lerp(dark, event.getNearPlaneDistance(), 4));
        event.setFarPlaneDistance(Mth.lerp(dark, event.getFarPlaneDistance(), 32));
        event.setCanceled(true); // o Forge so aplica as distancias se o evento for cancelado
    }

    public static void renderOverlay(GuiGraphics g, DeltaTracker delta) {
        float partial = delta.getGameTimeDeltaPartialTick(false);
        int w = g.guiWidth(), h = g.guiHeight();
        if (ClientConfig.SCREEN_EFFECTS.get()) {
            float dark = DARK.envelope(partial);
            if (dark > 0) {
                g.fill(0, 0, w, h, argb(dark * 0.45F, 0x000008));
                g.fillGradient(0, 0, w, h / 3, argb(dark * 0.85F, 0), 0);
                g.fillGradient(0, h * 2 / 3, w, h, 0, argb(dark * 0.85F, 0));
            }
            float rage = DISTORT.envelope(partial);
            if (rage > 0) {
                float pulse = 0.35F + 0.15F * (float) Math.sin(System.currentTimeMillis() / 90.0);
                g.fillGradient(0, 0, w, h / 4, argb(rage * pulse, 0x90000C), 0x0090000C);
                g.fillGradient(0, h * 3 / 4, w, h, 0x0090000C, argb(rage * pulse, 0x90000C));
            }
            float flash = FLASH.envelope(partial);
            if (flash > 0) g.fill(0, 0, w, h, argb(flash * 0.75F, 0xFFF3C0));
        }
        float title = TITLE.envelope(partial);
        if (title > 0.05F) {
            Component text = Component.translatable(TITLE.text);
            float scale = Math.min(4.0F, (w - 20) / (float) Math.max(1, Minecraft.getInstance().font.width(text)));
            g.pose().pushPose();
            g.pose().translate(w / 2.0F, h * 0.28F, 0);
            g.pose().scale(scale, scale, 1);
            g.drawCenteredString(Minecraft.getInstance().font, text, 0, 0, argb(Math.min(1, title), 0xFFD54A));
            g.pose().popPose();
        }
    }

    private static int argb(float alpha, int rgb) {
        return (Mth.clamp((int) (alpha * 255), 0, 255) << 24) | rgb;
    }

    private ClientFx() {}
}
