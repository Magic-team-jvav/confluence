package org.confluence.mod.common.entity.ai.bt.leaf;

import net.minecraft.world.entity.PathfinderMob;
import org.confluence.mod.common.entity.ai.bt.BTNode;
import org.confluence.mod.common.entity.ai.bt.BTStatus;

/// 保持追击直至进入射程且可见。路径重算与直线移动由实体的导航器处理。
public final class MoveToTargetAction extends BTNode {
    private final PathfinderMob mob;
    private final double speed;
    private final double rangeSquared;

    /// @param mob         执行追击的生物
    /// @param speed       导航速度倍率
    /// @param closeEnough 可停止追击的距离，单位为格
    public MoveToTargetAction(PathfinderMob mob, double speed, double closeEnough) {
        if (speed <= 0 || closeEnough < 0)
            throw new IllegalArgumentException("Invalid pursuit speed or range");
        this.mob = mob;
        this.speed = speed;
        rangeSquared = closeEnough * closeEnough;
    }

    @Override
    public boolean canStart() {
        var target = mob.getTarget();
        return target != null && target.isAlive() && mob.canAttack(target);
    }

    @Override
    public BTStatus execute() {
        if (!canStart()) return BTStatus.FAILURE;
        var target = mob.getTarget();
        mob.getLookControl().setLookAt(target);
        if (mob.distanceToSqr(target) <= rangeSquared && mob.getSensing().hasLineOfSight(target))
            return BTStatus.SUCCESS;
        mob.getNavigation().moveTo(target, speed);
        return BTStatus.RUNNING;
    }

    @Override
    public void stop() {
        mob.getNavigation().stop();
    }
}
