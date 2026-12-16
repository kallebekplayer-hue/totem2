package com.nahidwin.entity;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;

/**
 * Corpo do totem. A inteligencia roda no servidor (TotemSession/TotemBrain);
 * a entidade apenas sincroniza posicao, humor e animacao.
 */
public class TotemEntity extends Entity {
    private static final EntityDataAccessor<Integer> MOOD = SynchedEntityData.defineId(TotemEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ANIM = SynchedEntityData.defineId(TotemEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ANIM_SEQ = SynchedEntityData.defineId(TotemEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> GLOW = SynchedEntityData.defineId(TotemEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> HIDDEN = SynchedEntityData.defineId(TotemEntity.class, EntityDataSerializers.BOOLEAN);

    private int clientAnimStart;
    private int lerpSteps;
    private double lerpX, lerpY, lerpZ;
    private float lerpYaw;

    public TotemEntity(EntityType<? extends TotemEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(MOOD, 0);
        builder.define(ANIM, TotemAnim.FLOAT.ordinal());
        builder.define(ANIM_SEQ, 0);
        builder.define(GLOW, false);
        builder.define(HIDDEN, false);
    }

    public Mood getMood() { return Mood.byId(entityData.get(MOOD)); }
    public void setMood(Mood mood) { entityData.set(MOOD, mood.ordinal()); }
    public TotemAnim getAnim() { return TotemAnim.byId(entityData.get(ANIM)); }
    public boolean isGlowingEyes() { return entityData.get(GLOW); }
    public void setGlowingEyes(boolean value) { entityData.set(GLOW, value); }
    public boolean isHidden() { return entityData.get(HIDDEN); }
    public void setHidden(boolean value) { entityData.set(HIDDEN, value); }

    public void playAnim(TotemAnim anim) {
        entityData.set(ANIM, anim.ordinal());
        entityData.set(ANIM_SEQ, entityData.get(ANIM_SEQ) + 1);
    }

    /** Ticks desde o inicio da animacao atual (somente cliente). */
    public float animTime(float partialTick) {
        return tickCount - clientAnimStart + partialTick;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (ANIM_SEQ.equals(key)) clientAnimStart = tickCount;
    }

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps) {
        lerpX = x;
        lerpY = y;
        lerpZ = z;
        lerpYaw = yaw;
        lerpSteps = Math.max(1, steps);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) return;
        if (lerpSteps > 0) {
            double f = 1.0 / lerpSteps;
            setPos(getX() + (lerpX - getX()) * f, getY() + (lerpY - getY()) * f, getZ() + (lerpZ - getZ()) * f);
            setYRot(getYRot() + net.minecraft.util.Mth.wrapDegrees(lerpYaw - getYRot()) * (float) f);
            lerpSteps--;
        }
        if (!isHidden()) spawnMoodParticles();
    }

    private void spawnMoodParticles() {
        Mood mood = getMood();
        Vector3f color = new Vector3f((mood.color >> 16 & 255) / 255F, (mood.color >> 8 & 255) / 255F, (mood.color & 255) / 255F);
        int amount = mood == Mood.FURIOUS ? 5 : mood == Mood.ANGRY ? 3 : 1;
        for (int i = 0; i < amount; i++) {
            level().addParticle(new DustParticleOptions(color, 1.0F),
                    getRandomX(0.9), getY() + random.nextDouble() * 1.3, getRandomZ(0.9), 0, 0.02, 0);
        }
        if (mood == Mood.FURIOUS && random.nextBoolean()) {
            level().addParticle(ParticleTypes.SOUL_FIRE_FLAME, getRandomX(0.6), getY(), getRandomZ(0.6), 0, 0.06, 0);
        }
        if (mood == Mood.ANNOYED && tickCount % 15 == 0) {
            level().addParticle(ParticleTypes.ANGRY_VILLAGER, getRandomX(0.5), getY() + 1.3, getRandomZ(0.5), 0, 0, 0);
        }
        if (isGlowingEyes() && tickCount % 3 == 0) {
            level().addParticle(ParticleTypes.END_ROD, getRandomX(0.4), getY() + 0.9, getRandomZ(0.4), 0, 0.01, 0);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) { return false; }

    @Override
    public boolean ignoreExplosion(net.minecraft.world.level.Explosion explosion) { return true; }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
