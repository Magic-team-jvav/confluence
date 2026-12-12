package org.confluence.mod.common.entity.projectile;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.confluence.mod.common.entity.boss.SkeletronPrime;
import org.confluence.mod.common.entity.boss.SkeletronPrimeArm;

/// 机械骷髅王激光臂发射的直线弹幕。
///
/// 弹幕仅在生成时计算一次方向，之后保持匀速飞行并正常与方块、实体碰撞。
/// 目标后续移动不会改变弹道，因此玩家可以通过走位躲避，而不是承受无法规避的瞬时射线。
public final class PrimeLaserProjectile extends StraightMonsterProjectile {
    /// 激光直线飞行速度，单位为格/刻。
    private static final double SPEED = 1.55;
    /// 激光的最大存活时间，单位为刻。
    private static final int LIFETIME = 80;


    private boolean reportsArmHit;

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
    protected void onSuccessfulHit(Mob owner, LivingEntity target) {
        if (reportsArmHit && owner instanceof SkeletronPrime prime)
            prime.reportArmHit(SkeletronPrimeArm.LASER, target);
    }
}
