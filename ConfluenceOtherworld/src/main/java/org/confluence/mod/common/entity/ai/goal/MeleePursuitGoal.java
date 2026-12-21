package org.confluence.mod.common.entity.ai.goal;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import org.confluence.mod.common.entity.ai.EnemyGroundNavigation;

/// 近战敌怪进入可攻击范围后结束追击路径，保留原版攻击冷却和视线检查。
public class MeleePursuitGoal extends MeleeAttackGoal {
    private final double speed;
    private long nextAttackTick;

    /// 原版 Goal 每次启动都会清零内部计数，越障或更换目标不应提前获得下一击。
    @Override
    protected void resetAttackCooldown() {
        nextAttackTick = mob.level().getGameTime() + getAttackInterval();
    }

    @Override
    protected boolean isTimeToAttack() {
        return mob.level().getGameTime() >= nextAttackTick;
    }

    /// @param mob        主动近战攻击的生物
    /// @param speed      寻路速度倍率
    /// @param longMemory 目标暂时不可见时是否继续追击
    public MeleePursuitGoal(PathfinderMob mob, double speed, boolean longMemory) {
        super(mob, speed, longMemory);
        this.speed = speed;
    }

    @Override
    public boolean canContinueToUse() {
        LivingEntity target = mob.getTarget();
        if (target == null || !target.isAlive() || !mob.canAttack(target)) return false;
        return super.canContinueToUse() || (mob.isWithinRestriction(target.blockPosition())
                && mob.isWithinMeleeAttackRange(target) && mob.getSensing().hasLineOfSight(target));
    }

    @Override
    public void tick() {
        if (!(mob.getNavigation() instanceof EnemyGroundNavigation navigation)) {
            super.tick();
            return;
        }
        LivingEntity target = mob.getTarget();
        if (target == null) return;
        mob.getLookControl().setLookAt(target, 30, 30);
        if (mob.isWithinMeleeAttackRange(target) && mob.getSensing().hasLineOfSight(target)) {
            navigation.stop();
            checkAndPerformAttack(target, mob.distanceToSqr(target));
        } else navigation.moveTo(target, pursuitSpeed());
    }

    protected double pursuitSpeed() {
        return speed;
    }
}
