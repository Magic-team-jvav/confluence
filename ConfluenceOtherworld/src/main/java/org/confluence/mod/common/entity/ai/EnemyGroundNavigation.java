package org.confluence.mod.common.entity.ai;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/// 地面敌怪追击活动目标时持续跟踪，巡游、后撤和指定路径沿用原版导航。
public final class EnemyGroundNavigation extends GroundPathNavigation {
    private static final int REPATH_TICKS = 10;
    private @Nullable LivingEntity pursuit;
    private boolean direct;
    private long nextPathTick;

    public EnemyGroundNavigation(Mob mob, Level level) {
        super(mob, level);
    }

    @Override
    protected PathFinder createPathFinder(int maxVisitedNodes) {
        nodeEvaluator = new EnemyWalkNodeEvaluator();
        return new PathFinder(nodeEvaluator, maxVisitedNodes);
    }

    /// @param entity 当前攻击目标会持续跟踪，其他实体按原版执行一次寻路
    /// @param speed  导航速度倍率
    /// @return 是否已接受追击请求或找到通往普通实体的路径
    @Override
    public boolean moveTo(Entity entity, double speed) {
        if (!(entity instanceof LivingEntity target) || target != mob.getTarget()) {
            if (pursuit != null) stop();
            return super.moveTo(entity, speed);
        }
        if (pursuit != target) {
            stop();
            pursuit = target;
            nextPathTick = 0;
        }
        speedModifier = speed;
        return true;
    }

    @Override
    public boolean moveTo(@Nullable Path path, double speed) {
        pursuit = null;
        direct = false;
        return super.moveTo(path, speed);
    }

    @Override
    public boolean isDone() {
        return !direct && super.isDone();
    }

    @Override
    public void stop() {
        pursuit = null;
        direct = false;
        super.stop();
    }

    @Override
    public void tick() {
        LivingEntity target = pursuit;
        if (target == null) {
            super.tick();
            return;
        }
        if (target != mob.getTarget() || !target.isAlive() || target.isRemoved()) {
            stop();
            return;
        }
        if (mob.distanceToSqr(target) <= 16 * 16 && mob.getSensing().hasLineOfSight(target) && canWalkStraight(target)) {
            super.stop();
            direct = true;
            mob.getMoveControl().setWantedPosition(target.getX(), target.getY(), target.getZ(), speedModifier);
            return;
        }
        long now = level.getGameTime();
        if (direct || now >= nextPathTick) {
            direct = false;
            nextPathTick = now + REPATH_TICKS;
            super.moveTo(createPath(target, 1), speedModifier);
        }
        if (!super.isDone()) super.tick();
    }

    /// 只在同层短程追击时检查直线路段。按半格采样脚下路径类型，按身体宽度检查扫过的空间。
    private boolean canWalkStraight(LivingEntity target) {
        if (!mob.onGround() || mob.horizontalCollision
                || mob.getBlockY() != target.getBlockY()) return false;
        Vec3 delta = target.position().subtract(mob.position());
        int steps = (int) Math.ceil(delta.horizontalDistance() * 2);
        if (steps == 0) return false;
        Vec3 step = delta.scale(1.0 / steps);
        var pos = new BlockPos.MutableBlockPos();
        var bounds = mob.getBoundingBox().expandTowards(step);
        for (int i = 1; i <= steps; i++) {
            pos.set(mob.getX() + step.x * i, mob.getY(), mob.getZ() + step.z * i);
            if (WalkNodeEvaluator.getBlockPathTypeStatic(mob.level(), pos) != BlockPathTypes.WALKABLE
                    || mob.level().getBlockCollisions(mob, bounds).iterator().hasNext())
                return false;
            bounds = bounds.move(step);
        }
        return true;
    }
}
