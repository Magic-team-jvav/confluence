package org.confluence.mod.common.entity.projectile.flail;

import net.minecraft.core.Direction;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

/// 滴滴怪致残者达到射程或主动垂落时从球头抛出的血肉射弹。
///
/// 弹幕承受额外重力，可反弹三次并穿透两个有效目标。
public final class DripplerCripplerProjectile extends FlailAuxiliaryProjectile implements GeoAnimatable {
    private static final double EXTRA_GRAVITY = 0.08;
    private static final double BOUNCE_DAMPING = 0.6;
    private final AnimatableInstanceCache geckolibCache = GeckoLibUtil.createInstanceCache(this);
    private int bouncesLeft = 3;
    private int hitsLeft = 2;

    public DripplerCripplerProjectile(EntityType<? extends DripplerCripplerProjectile> type, Level level) {
        super(type, level);
    }

    @Override
    protected void afterMove() {
        setDeltaMovement(getDeltaMovement().add(0.0, -EXTRA_GRAVITY, 0.0));
    }

    @Override
    protected boolean onHitBlockAndContinue(BlockHitResult hit) {
        Vec3 velocity = getDeltaMovement();
        if (velocity.lengthSqr() < 1.0E-8) {
            return false;
        }
        Direction direction = hit.getDirection();
        if (direction.getAxis() == Direction.Axis.Y && --bouncesLeft <= 0) {
            return false;
        }
        switch (direction.getAxis()) {
            case X -> setDeltaMovement(-velocity.x * BOUNCE_DAMPING, velocity.y, velocity.z);
            case Y -> setDeltaMovement(velocity.x, -velocity.y * BOUNCE_DAMPING, velocity.z);
            case Z -> setDeltaMovement(velocity.x, velocity.y, -velocity.z * BOUNCE_DAMPING);
        }
        return true;
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        hurtTarget(hit.getEntity(), 0.15F, 0.08F);
        if (--hitsLeft <= 0) {
            discard();
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geckolibCache;
    }

    @Override
    public double getTick(Object animatable) {
        return tickCount;
    }
}
