package com.nahidwin.entity;

import com.nahidwin.registry.ModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Efeito visual temporario (simbolo, coluna, maos, blocos flutuantes). Nunca e salvo. */
public class VfxEntity extends Entity {
    private static final EntityDataAccessor<Integer> TYPE = SynchedEntityData.defineId(VfxEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> LIFE = SynchedEntityData.defineId(VfxEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> RADIUS = SynchedEntityData.defineId(VfxEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> BLOCK = SynchedEntityData.defineId(VfxEntity.class, EntityDataSerializers.INT);

    public VfxEntity(EntityType<? extends VfxEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
        this.setNoGravity(true);
    }

    public static VfxEntity spawn(ServerLevel level, VfxType type, Vec3 pos, float radius, int life) {
        return spawn(level, type, pos, radius, life, null);
    }

    public static VfxEntity spawn(ServerLevel level, VfxType type, Vec3 pos, float radius, int life, BlockState block) {
        VfxEntity fx = new VfxEntity(ModEntities.VFX.get(), level);
        fx.setPos(pos);
        fx.entityData.set(TYPE, type.ordinal());
        fx.entityData.set(RADIUS, radius);
        fx.entityData.set(LIFE, life);
        if (block != null) fx.entityData.set(BLOCK, Block.getId(block));
        level.addFreshEntity(fx);
        return fx;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(TYPE, 0);
        builder.define(LIFE, 20);
        builder.define(RADIUS, 1.0F);
        builder.define(BLOCK, 0);
    }

    public VfxType vfxType() { return VfxType.byId(entityData.get(TYPE)); }
    public int life() { return entityData.get(LIFE); }
    public float radius() { return entityData.get(RADIUS); }
    public BlockState block() { return Block.stateById(entityData.get(BLOCK)); }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && tickCount >= life()) discard();
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(Math.max(8, radius()), 64, Math.max(8, radius()));
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) { return distance < 128 * 128; }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
