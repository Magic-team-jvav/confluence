package org.confluence.mod.common.entity.npc.ai;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import org.confluence.lib.util.LibUtils;
import org.confluence.mod.common.entity.npc.BaseNPC;
import org.confluence.mod.common.entity.npc.house.House;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;

public final class NPCReturnHomeGoal extends Goal {
    private static final int RETRY_INTERVAL = 40;

    private final BaseNPC npc;
    private House home = House.EMPTY;
    private @Nullable Path path;
    private long nextSearch;

    public NPCReturnHomeGoal(BaseNPC npc) {
        this.npc = npc;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        House house = npc.getHouse();
        if (!shouldGoHome(house)) return false;
        long now = npc.level().getGameTime();
        if (home.equals(house) && now < nextSearch) return false;

        home = house;
        nextSearch = now + RETRY_INTERVAL;
        path = findPath(house);
        return path != null;
    }

    @Override
    public boolean canContinueToUse() {
        return home.equals(npc.getHouse()) && shouldGoHome(home) && !npc.getNavigation().isDone();
    }

    @Override
    public void start() {
        npc.leaveChair();
        npc.getNavigation().moveTo(path, 1.0);
    }

    @Override
    public void stop() {
        npc.getNavigation().stop();
        path = null;
    }

    private boolean shouldGoHome(House house) {
        if (!house.isValid() || !npc.canFollowDailyRoutine()) return false;
        if (npc.getActiveNightRoutine() != NPCNightRoutine.OFF) {
            return !house.contains(npc.blockPosition()) && (!npc.isPassenger() || npc.isSittingInChair());
        }
        return !npc.isPassenger() && npc.blockPosition().distSqr(house.center()) > 400;
    }

    private @Nullable Path findPath(House house) {
        var level = npc.level();
        var dimensions = npc.getDimensions(Pose.STANDING);
        Set<BlockPos> destinations = new HashSet<>();
        for (BlockPos pos : BlockPos.betweenClosed(house.min(), house.max())) {
            if (!LibUtils.hasChunkAt(level, pos)) continue;
            BlockPos below = pos.below();
            if (level.getBlockState(below).getCollisionShape(level, below).isEmpty()) continue;

            double floor = WalkNodeEvaluator.getFloorLevel(level, pos);
            var bounds = dimensions.makeBoundingBox(pos.getX() + 0.5, floor, pos.getZ() + 0.5);
            if (!level.getBlockCollisions(npc, bounds).iterator().hasNext()) {
                destinations.add(pos.immutable());
            }
        }
        if (destinations.isEmpty()) return null;

        Path route = npc.getNavigation().createPath(destinations, 0);
        if (route == null || route.canReach()) return route;

        // 住所超出寻路范围时，先沿能接近住处的路线前进。
        double range = npc.getAttributeValue(Attributes.FOLLOW_RANGE);
        var end = route.getEndNode();
        if (end != null && route.getNodeCount() > 1
                && npc.blockPosition().distSqr(route.getTarget()) > range * range
                && end.asBlockPos().distSqr(route.getTarget()) < npc.blockPosition().distSqr(route.getTarget())) {
            return route;
        }
        return null;
    }
}
