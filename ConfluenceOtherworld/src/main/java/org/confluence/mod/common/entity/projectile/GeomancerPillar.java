package org.confluence.mod.common.entity.projectile;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

/// 临时石柱由实体提供碰撞，消失时无需还原地形。
public final class GeomancerPillar extends Entity implements GeoEntity {
    private static final EntityDataAccessor<Boolean> ARMED = SynchedEntityData.defineId(GeomancerPillar.class, EntityDataSerializers.BOOLEAN);
    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
    @Nullable
    private Mob caster;

    public boolean isArmed() {
        return entityData.get(ARMED);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {}

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animationCache;
    }

    public void arm(Mob caster) {
        this.caster = caster;
        entityData.set(ARMED, true);
    }

    public GeomancerPillar(EntityType<? extends GeomancerPillar> type, Level level) {
        super(type, level);
    }

    @Override
    public boolean canBeCollidedWith() {
        return isAlive();
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server)) return;
        if (caster == null) {
            if (tickCount >= 80) discard();
            return;
        }
        server.sendParticles(ParticleTypes.FLAME, getX(), getY(1), getZ(), 4, 0.3, 0.2, 0.3, 0.01);
        if (tickCount >= 30) {
            discard();
            server.explode(caster, getX(), getY(0.5), getZ(), 2, Level.ExplosionInteraction.NONE);
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(ARMED, false);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
