package org.confluence.mod.common.entity.projectile.mana;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.confluence.lib.util.LibEntityUtils;
import org.confluence.lib.util.LibEntityUtils.TargetPolicy;
import org.confluence.lib.util.LibEntityUtils.WeaponTargeting;
import org.confluence.lib.util.LibMathUtils;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.init.entity.ModEntities;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.UUID;

public class SkullProjectile extends AbstractManaProjectile {
    private static final WeaponTargeting TARGETING = new WeaponTargeting(TargetPolicy.ENEMY_ONLY);
    private static final EntityDataAccessor<Integer> DATA_TARGET_ID = SynchedEntityData.defineId(SkullProjectile.class, EntityDataSerializers.INT);

    private @Nullable UUID targetUUID;
    private transient @Nullable Entity target;

    public SkullProjectile(EntityType<? extends SkullProjectile> entityType, Level level) {
        super(entityType, level);
        setNoGravity(true);
        withParticle(Confluence.asResource("skull_projectile_flame"));
    }

    public SkullProjectile(LivingEntity living) {
        this(ModEntities.SKULL.get(), living.level());
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (level().isClientSide && DATA_TARGET_ID.equals(key)) {
            this.target = LibEntityUtils.getEntityOrPart(level(), entityData.get(DATA_TARGET_ID));
        }
    }

    @Override
    public void baseTick() {
        super.baseTick();

        if (getTarget() == null) {
            if (!level().isClientSide) {
                LivingEntity nearest = LibEntityUtils.nearest(
                        level().getEntitiesOfClass(LivingEntity.class, new AABB(blockPosition()).inflate(12.5)),
                        living -> TARGETING.canAcquire(getOwner(), living),
                        Comparator.comparingDouble(living -> living.distanceToSqr(this))
                );
                if (nearest != null) setTarget(nearest);
            }
        } else if (!target.isRemoved()) {
            if (TARGETING.canKeep(getOwner(), target)) {
                Vec3 direction = target instanceof LivingEntity ? LibMathUtils.getVectorA2B(this, target)
                        : target.getBoundingBox().getCenter().subtract(position()).normalize();
                Vec3 vec3 = getDeltaMovement().add(direction.scale(0.4375));
                if (vec3.lengthSqr() > 0.4375 * 0.4375) {
                    setDeltaMovement(vec3.normalize().scale(0.4375));
                }
            }
        } else {
            setTarget(null);
        }

        doSimpleMove();
        updateRotation();
    }

    public void setTarget(@Nullable Entity target) {
        this.target = target;
        if (target == null) {
            this.targetUUID = null;
            entityData.set(DATA_TARGET_ID, -114514);
        } else {
            this.targetUUID = target.getUUID();
            entityData.set(DATA_TARGET_ID, target.getId());
        }
    }

    public @Nullable Entity getTarget() {
        if (target == null && targetUUID != null && level() instanceof ServerLevel level) {
            Entity entity = level.getEntity(targetUUID);
            if (entity instanceof LivingEntity living) {
                this.target = living;
            }
        }
        return target;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder.define(DATA_TARGET_ID, -114514));
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        if (!level().isClientSide) {
            discardInTicks(1);
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        Entity entity = result.getEntity();
        if (doPenetrateCheck(entity)) {
            doHurtAndKnockback(entity, 0.35, 0.1);
            doDiscardInMaxPenetrate(3);
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag compound) {
        super.readAdditionalSaveData(compound);
        if (compound.hasUUID("TargetUUID")) {
            this.targetUUID = compound.getUUID("TargetUUID");
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag compound) {
        super.addAdditionalSaveData(compound);
        if (targetUUID != null) {
            compound.putUUID("TargetUUID", targetUUID);
        }
    }
}
