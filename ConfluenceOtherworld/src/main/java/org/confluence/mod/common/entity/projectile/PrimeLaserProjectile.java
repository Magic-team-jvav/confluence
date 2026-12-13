package org.confluence.mod.common.entity.projectile;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.confluence.mod.common.entity.boss.SkeletronPrime;
import org.confluence.mod.common.entity.boss.SkeletronPrimeArm;

/// 激光弹离手后不再追踪目标，经过黑洞时沿引力弯曲。
public final class PrimeLaserProjectile extends StraightMonsterProjectile {
    /// 激光直线飞行速度，单位为格/刻。
    private static final double SPEED = 1.55;
    /// 激光的最大存活时间，单位为刻。
    private static final int LIFETIME = 80;


    private boolean reportsArmHit;
    private boolean absorbed;

    public PrimeLaserProjectile(EntityType<? extends PrimeLaserProjectile> type, Level level) {
        super(type, level);
    }

    /// 按当前目标位置配置弹道，不在后续 tick 中重新索敌。
    public void configure(Mob owner, Vec3 origin, Vec3 direction, float damage, float multiplier) {
        super.configure(owner, origin, direction.normalize().scale(SPEED), damage, LIFETIME, multiplier);
    }

    public void setReportsArmHit(boolean reportsArmHit) {
        this.reportsArmHit = reportsArmHit;
    }

    @Override
    public void tick() {
        super.tick();
        if (absorbed) discard();
    }

    @Override
    protected Vec3 modifyVelocity(Vec3 velocity) {
        if (level().isClientSide || !(getOwner() instanceof SkeletronPrime boss)) return velocity;
        PrimeVortexProjectile lens = boss.laserLens();
        if (lens == null) return velocity;
        double step = velocity.length();
        Vec3 direction = velocity.normalize();
        Vec3 bent = lens.bendLight(position(), direction, step);
        double travel = lens.lightTravel(position(), bent, step);
        this.absorbed = travel < step;
        if (bent == direction && !absorbed) return velocity;
        this.hasImpulse = true;
        return bent.scale(travel);
    }

    @Override
    protected void onSuccessfulHit(Mob owner, LivingEntity target) {
        if (reportsArmHit && owner instanceof SkeletronPrime prime)
            prime.reportArmHit(SkeletronPrimeArm.LASER, target);
    }
}
