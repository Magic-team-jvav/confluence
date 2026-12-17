package org.confluence.mod.common.entity.projectile;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class SkeletronSkullProjectile extends StraightMonsterProjectile {
    private static final double INITIAL_SPEED = 0.001;
    private static final double TRACKING_STRENGTH = 0.025;
    private static final double ACCELERATION = 0.03;

    private LivingEntity target;

    public SkeletronSkullProjectile(EntityType<? extends SkeletronSkullProjectile> type, Level level) {
        super(type, level);
    }

    // 发射后只追踪原目标，目标失效后沿原方向飞行。
    public void configure(Mob owner, LivingEntity target, float damage) {
        this.target = target;
        Vec3 origin = owner.getBoundingBox().getCenter();
        Vec3 direction = target.getBoundingBox().getCenter().subtract(origin).normalize();
        super.configure(owner, origin, direction.scale(INITIAL_SPEED), damage, 100);
    }

    @Override
    protected Vec3 modifyVelocity(Vec3 velocity) {
        if (level().isClientSide || target == null || !target.isAlive() || target.level() != level() || velocity.lengthSqr() <= 1.0E-12) {
            return velocity;
        }

        Vec3 toTarget = target.getBoundingBox().getCenter().subtract(position());
        double projection = velocity.dot(toTarget) / velocity.lengthSqr();
        Vec3 lateralCorrection = toTarget.subtract(velocity.scale(projection));
        if (lateralCorrection.lengthSqr() <= 1.0E-12) {
            return velocity;
        }
        return velocity.add(lateralCorrection.normalize().scale(TRACKING_STRENGTH));
    }

    /// 1.21 在完成本刻位移后沿当前方向线性加速，下一刻再以新速度继续追踪。
    @Override
    public void tick() {
        super.tick();
        if (isRemoved()) {
            return;
        }
        Vec3 velocity = getDeltaMovement();
        if (velocity.lengthSqr() > 1.0E-12) {
            setDeltaMovement(velocity.add(velocity.normalize().scale(ACCELERATION)));
        }
    }
}
