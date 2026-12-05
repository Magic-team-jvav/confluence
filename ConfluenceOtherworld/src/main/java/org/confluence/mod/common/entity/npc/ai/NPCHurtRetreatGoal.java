package org.confluence.mod.common.entity.npc.ai;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.confluence.mod.common.entity.npc.BaseNPC;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

/// 无法反击的 NPC 受击后短暂撤离。低血量时，有威胁的 NPC 优先脱离交战。
public final class NPCHurtRetreatGoal extends Goal {
    private static final int MAX_RETREAT_TICKS = 60;
    private static final int RECENT_HURT_TICKS = 100;
    private static final int PATH_RETRY_TICKS = 10;
    private static final double START_DISTANCE_SQR = 10 * 10;
    private static final double SAFE_DISTANCE_SQR = 12 * 12;
    /// 分开撤退和恢复自卫的血量阈值，避免少量治疗引起反复切换。
    private static final float RETREAT_HEALTH_FRACTION = 0.30F;
    private static final float RECOVERED_HEALTH_FRACTION = 0.45F;

    private final BaseNPC npc;
    private @Nullable LivingEntity threat;
    private @Nullable Path retreatPath;
    private boolean lowHealthRetreat;
    private int handledHurtTimestamp = Integer.MIN_VALUE;
    private int retreatUntil;
    private int nextPathSearch;

    public NPCHurtRetreatGoal(BaseNPC npc) {
        this.npc = npc;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (npc.tickCount < nextPathSearch || npc.getInteractingPlayer() != null
                || (npc.isPassenger() && !npc.isSittingInChair())) return false;

        int timestamp = npc.getLastHurtByMobTimestamp();
        LivingEntity attacker = npc.getLastHurtByMob();
        boolean recentAttack = npc.tickCount - timestamp < RECENT_HURT_TICKS && isWithin(attacker, START_DISTANCE_SQR);
        boolean lowHealth = isLowHealth();
        LivingEntity candidate;
        if (lowHealth) {
            // 自卫目标被抢占时会清空 NPC 的目标，先保留当前威胁。
            candidate = recentAttack ? attacker : npc.getTarget();
            if (!isWithin(candidate, START_DISTANCE_SQR)) return false;
        } else {
            if (!recentAttack || timestamp == handledHurtTimestamp) return false;
            if (npc.canDefendSelf() && npc.getCombatProfile().values(npc).attackRange() > 0 && npc.canAttack(attacker)) {
                handledHurtTimestamp = timestamp;
                return false;
            }
            candidate = attacker;
        }

        Path path = findRetreatPath(candidate);
        // 有可走的路线才抢占自卫。寻路失败后留出时间让自卫继续执行。
        if (path == null) return false;

        if (recentAttack && candidate == attacker) handledHurtTimestamp = timestamp;
        threat = candidate;
        retreatPath = path;
        lowHealthRetreat = lowHealth;
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        if (retreatPath == null || npc.getInteractingPlayer() != null || npc.isPassenger())
            return false;
        if (lowHealthRetreat || isLowHealth()) {
            return npc.getHealth() < npc.getMaxHealth() * RECOVERED_HEALTH_FRACTION
                    && isWithin(threat, SAFE_DISTANCE_SQR);
        }
        return npc.tickCount < retreatUntil && isWithin(threat, START_DISTANCE_SQR);
    }

    @Override
    public void start() {
        npc.leaveNightRest();
        retreatUntil = npc.tickCount + MAX_RETREAT_TICKS;
        followRetreatPath();
    }

    @Override
    public void tick() {
        if (threat == null) return;
        lowHealthRetreat |= isLowHealth();
        if (!lowHealthRetreat) npc.getLookControl().setLookAt(threat, 30, 30);

        if (npc.tickCount >= nextPathSearch && npc.getNavigation().isDone()) {
            retreatPath = findRetreatPath(threat);
            followRetreatPath();
        }
    }

    @Override
    public void stop() {
        npc.getNavigation().stop();
        threat = null;
        retreatPath = null;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    private boolean isLowHealth() {
        return npc.getHealth() <= npc.getMaxHealth() * RETREAT_HEALTH_FRACTION;
    }

    /// 能否作为主动攻击目标与能否构成撤退威胁无关。
    private boolean isWithin(@Nullable LivingEntity entity, double distanceSqr) {
        return entity instanceof Enemy && entity.isAlive() && entity.canBeSeenAsEnemy()
                && npc.distanceToSqr(entity) < distanceSqr;
    }

    private @Nullable Path findRetreatPath(LivingEntity entity) {
        nextPathSearch = npc.tickCount + PATH_RETRY_TICKS;
        Vec3 from = entity.position();
        Vec3 destination = DefaultRandomPos.getPosAway(npc, 8, 4, from);
        if (destination == null) return null;

        BlockPos destinationBlock = BlockPos.containing(destination);
        if (Vec3.atBottomCenterOf(destinationBlock).distanceToSqr(from) <= npc.distanceToSqr(entity))
            return null;

        Path path = npc.getNavigation().createPath(destinationBlock, 0);
        return path != null && path.canReach() ? path : null;
    }

    private void followRetreatPath() {
        if (retreatPath != null && !npc.getNavigation().moveTo(retreatPath, 1.3))
            retreatPath = null;
    }
}
