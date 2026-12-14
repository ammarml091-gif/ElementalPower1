package com.elementalpower.entities;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/** A short-lived animated 3D spell model (magic circle, ice spike, vine, lightning pillar). */
public class EffectEntity extends Entity implements GeoEntity {
    private static final RawAnimation PLAY = RawAnimation.begin().thenPlay("spawn").thenLoop("loop");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    protected int lifetime = 20;

    public EffectEntity(EntityType<? extends EffectEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public static EffectEntity spawn(ServerLevel level, EntityType<? extends EffectEntity> type, Vec3 at, int lifetime) {
        EffectEntity e = new EffectEntity(type, level);
        e.lifetime = lifetime;
        e.setPos(at);
        level.addFreshEntity(e);
        return e;
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && tickCount >= lifetime) discard();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 0, state -> state.setAndContinue(PLAY)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
