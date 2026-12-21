package org.confluence.mod.common.entity.ai.bt.leaf;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import org.confluence.mod.common.entity.ai.bt.BTNode;
import org.confluence.mod.common.entity.ai.bt.BTStatus;
import org.confluence.mod.common.entity.monster.BaseMonster;

import java.util.function.Function;

/// 停下并瞄准目标；蓄力期间受伤或失去视线会取消本次远程攻击。
public final class RangedWindupAction extends BTNode {
    private final BaseMonster mob;
    private final int duration;
    private final int interval;
    private final Function<LivingEntity, Projectile> factory;
    private final GameTickCooldown cooldown = new GameTickCooldown();
    private int ticks;

    /// @param mob      负责瞄准的敌怪
    /// @param duration 发射前的蓄力刻数
    /// @param interval 成功发射到下一次蓄力的间隔刻数
    /// @param factory  依据当前目标创建射弹
    public RangedWindupAction(BaseMonster mob, int duration, int interval, Function<LivingEntity, Projectile> factory) {
        if (duration < 0)
            throw new IllegalArgumentException("Ranged windup duration must be non-negative");
        this.mob = mob;
        if (interval <= 0) throw new IllegalArgumentException("Shot interval must be positive");
        this.duration = duration;
        this.interval = interval;
        this.factory = factory;
    }

    @Override
    public void start() {
        ticks = 0;
        mob.stopInPlace();
    }

    @Override
    public BTStatus execute() {
        LivingEntity target = mob.getTarget();
        if (target == null || !target.isAlive() || mob.hurtTime > 0 || !mob.getSensing().hasLineOfSight(target)) {
            return BTStatus.FAILURE;
        }
        Vec3 movement = mob.getDeltaMovement();
        mob.setDeltaMovement(0.0, movement.y, 0.0);
        mob.aimAt(target, 30.0F, 30.0F);
        long now = mob.level().getGameTime();
        if (!cooldown.isReady(now) || ++ticks < duration || !mob.isAimingAt(target))
            return BTStatus.RUNNING;
        Projectile projectile = factory.apply(target);
        if (projectile == null) return BTStatus.FAILURE;
        if (!mob.level().addFreshEntity(projectile)) {
            projectile.discard();
            return BTStatus.FAILURE;
        }
        cooldown.restart(now, interval);
        return BTStatus.SUCCESS;
    }
}
