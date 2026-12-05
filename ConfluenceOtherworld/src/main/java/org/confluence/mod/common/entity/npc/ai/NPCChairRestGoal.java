package org.confluence.mod.common.entity.npc.ai;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import org.confluence.mod.common.ModCommonConfigs;
import org.confluence.mod.common.data.saved.HouseHandler;
import org.confluence.mod.common.entity.npc.BaseNPC;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

/// 闲逛间隙的小憩。只管理自己的椅子、计时和被打断后剩余的时间。
public final class NPCChairRestGoal extends Goal {
    private static final int SEARCH_RADIUS = 8;
    private static final int SEARCH_HEIGHT = 2;
    private static final int APPROACH_TIMEOUT = 160;
    private static final int MIN_INTERVAL = 400;
    private static final int EXTRA_INTERVAL = 400;
    private static final int RESUME_WINDOW = 200;

    private final BaseNPC npc;
    private @Nullable NPCRestSpot spot;
    private @Nullable BlockPos previousChair;
    private long nextSearch = Long.MIN_VALUE;
    private long deadline;
    private long resumeUntil;
    private int remainingTicks;
    private boolean seated;

    public NPCChairRestGoal(BaseNPC npc) {
        this.npc = npc;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (!npc.canFollowDailyRoutine() || npc.isTownPet() || npc.isPassenger() || npc.isSleeping())
            return false;

        long now = npc.level().getGameTime();
        BlockPos origin = npc.blockPosition();
        if (previousChair != null) {
            if (now < resumeUntil && origin.distSqr(previousChair) <= SEARCH_RADIUS * SEARCH_RADIUS) {
                spot = NPCRestSpot.find(npc, previousChair, previousChair, NPCRestSpot.Kind.CHAIR, this::mayVisit);
            }
            previousChair = null;
            if (spot != null) return true;
            remainingTicks = 0;
        }
        if (nextSearch == Long.MIN_VALUE) scheduleNextRest(now);
        if (now < nextSearch) return false;

        scheduleNextRest(now);
        spot = NPCRestSpot.find(npc, origin.offset(-SEARCH_RADIUS, -SEARCH_HEIGHT, -SEARCH_RADIUS),
                origin.offset(SEARCH_RADIUS, SEARCH_HEIGHT, SEARCH_RADIUS), NPCRestSpot.Kind.CHAIR, this::mayVisit);
        return spot != null;
    }

    @Override
    public boolean canContinueToUse() {
        return spot != null && npc.canFollowDailyRoutine() && npc.level().getGameTime() < deadline
                && (seated ? npc.isSittingInChair() : !npc.isPassenger());
    }

    @Override
    public void start() {
        npc.getNavigation().stop();
        deadline = npc.level().getGameTime() + APPROACH_TIMEOUT;
        if (spot != null) spot.approach(npc);
    }

    @Override
    public void tick() {
        if (seated || spot == null || !npc.getNavigation().isDone()) return;
        if (!spot.enter(npc)) {
            spot = null;
            return;
        }

        int min = ModCommonConfigs.NPC_DAYTIME_REST_MIN_SECONDS.get() * 20;
        int max = ModCommonConfigs.NPC_DAYTIME_REST_MAX_SECONDS.get() * 20;
        int duration = remainingTicks > 0 ? remainingTicks
                : npc.getRandom().nextIntBetweenInclusive(Math.min(min, max), Math.max(min, max));
        deadline = npc.level().getGameTime() + duration;
        remainingTicks = 0;
        seated = true;
    }

    @Override
    public void stop() {
        npc.getNavigation().stop();
        long now = npc.level().getGameTime();
        // 只有实际坐下过、且中途因交互或危险起身，才允许回来继续。
        if (seated && spot != null && now < deadline && (npc.isSittingInChair() || !npc.canFollowDailyRoutine())) {
            previousChair = spot.furniture();
            remainingTicks = (int) (deadline - now);
            resumeUntil = now + RESUME_WINDOW;
        } else {
            remainingTicks = 0;
        }
        npc.leaveChair();
        spot = null;
        seated = false;
        scheduleNextRest(now);
    }

    private void scheduleNextRest(long now) {
        nextSearch = now + MIN_INTERVAL + npc.getRandom().nextInt(EXTRA_INTERVAL + 1);
    }

    private boolean mayVisit(BlockPos pos) {
        var home = npc.getHouse();
        return (home.isValid() && home.contains(pos))
                || HouseHandler.INSTANCE.findHouseAt(npc.level().dimension(), pos) == null;
    }
}
