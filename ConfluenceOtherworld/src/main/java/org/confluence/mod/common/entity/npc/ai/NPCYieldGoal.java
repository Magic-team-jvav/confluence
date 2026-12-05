package org.confluence.mod.common.entity.npc.ai;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.confluence.mod.common.entity.npc.BaseNPC;

import java.util.EnumSet;
import java.util.Set;

/// 路线上有人且前进受阻时，往可达的侧面让一步。同一对居民只由一方让路。
public final class NPCYieldGoal extends Goal {
    private static final int RETRY_INTERVAL = 40;
    private static final int STEP_TIMEOUT = 20;

    private final BaseNPC npc;
    private Path path;
    private long nextCheck;
    private long deadline;

    public NPCYieldGoal(BaseNPC npc) {
        this.npc = npc;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (!npc.canFollowDailyRoutine() || npc.isPassenger() || npc.isSleeping()) return false;
        Path current = npc.getNavigation().getPath();
        if (current == null || current.isDone() || npc.getDeltaMovement().horizontalDistanceSqr() > 0.025)
            return false;
        long now = npc.level().getGameTime();
        if (now < nextCheck) return false;
        nextCheck = now + RETRY_INTERVAL;

        Vec3 delta = Vec3.atBottomCenterOf(current.getNextNodePos()).subtract(npc.position()).multiply(1, 0, 1);
        if (delta.horizontalDistanceSqr() < 0.01) return false;
        Vec3 forward = delta.normalize();
        boolean blocked = !npc.level().getEntitiesOfClass(LivingEntity.class, npc.getBoundingBox().inflate(0.75, 0.2, 0.75),
                entity -> blocksPath(entity, forward)).isEmpty();
        if (!blocked) return false;

        Vec3 side = new Vec3(-forward.z, 0, forward.x).scale(1.1);
        path = stepAside(side);
        if (path == null) path = stepAside(side.reverse());
        return path != null;
    }

    @Override
    public boolean canContinueToUse() {
        return npc.canFollowDailyRoutine() && npc.level().getGameTime() < deadline && !npc.getNavigation().isDone();
    }

    @Override
    public void start() {
        deadline = npc.level().getGameTime() + STEP_TIMEOUT;
        npc.getNavigation().moveTo(path, 0.85);
    }

    @Override
    public void stop() {
        npc.getNavigation().stop();
        path = null;
    }

    private boolean blocksPath(LivingEntity other, Vec3 forward) {
        if (!other.isAlive() || other.isSpectator() || other == npc) return false;
        if (!(other instanceof Player) && !(other instanceof BaseNPC)) return false;
        if (other instanceof BaseNPC resident
                && !resident.getNavigation().isDone() && resident.getId() > npc.getId())
            return false;
        return other.position().subtract(npc.position()).dot(forward) > 0.15;
    }

    private Path stepAside(Vec3 side) {
        BlockPos pos = BlockPos.containing(npc.position().add(side));
        if (pos.equals(npc.blockPosition()) || !NPCActivityPositions.canStand(npc.level(), pos))
            return null;
        return NPCActivityPositions.findPath(npc, Set.of(pos));
    }
}
