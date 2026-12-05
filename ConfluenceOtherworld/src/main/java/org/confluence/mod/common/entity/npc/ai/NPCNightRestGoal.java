package org.confluence.mod.common.entity.npc.ai;

import net.minecraft.world.entity.ai.goal.Goal;
import org.confluence.mod.common.entity.npc.BaseNPC;
import org.confluence.mod.common.entity.npc.house.House;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

/// 居民回到住所后，按配置留在屋内或选择床、椅子。游戏时钟决定何时结束。
public final class NPCNightRestGoal extends Goal {
    private static final int SEARCH_INTERVAL = 200;
    private static final int APPROACH_TIMEOUT = 160;

    private final BaseNPC npc;
    private House home = House.EMPTY;
    private NPCNightRoutine routine = NPCNightRoutine.OFF;
    private @Nullable NPCRestSpot spot;
    private long nextSearch;
    private long approachDeadline;

    public NPCNightRestGoal(BaseNPC npc) {
        this.npc = npc;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        return npc.getActiveNightRoutine() != NPCNightRoutine.OFF && canStayAt(npc.getHouse());
    }

    @Override
    public boolean canContinueToUse() {
        return routine == npc.getActiveNightRoutine() && home.equals(npc.getHouse()) && canStayAt(home);
    }

    @Override
    public void start() {
        routine = npc.getActiveNightRoutine();
        home = npc.getHouse();
        npc.getNavigation().stop();
        nextSearch = npc.level().getGameTime();
    }

    @Override
    public void tick() {
        if (routine != NPCNightRoutine.REST_AT_HOME || npc.isTownPet()
                || npc.isSleeping() || npc.isSittingInChair()) return;
        long now = npc.level().getGameTime();
        if (spot != null && (npc.getNavigation().isDone() || now >= approachDeadline)) {
            npc.getNavigation().stop();
            boolean entered = now < approachDeadline && spot.enter(npc);
            spot = null;
            if (entered) return;
        }
        if (spot != null || now < nextSearch) return;

        nextSearch = now + SEARCH_INTERVAL;
        spot = NPCRestSpot.find(npc, home.min(), home.max(), NPCRestSpot.Kind.BED, home::contains);
        if (spot == null)
            spot = NPCRestSpot.find(npc, home.min(), home.max(), NPCRestSpot.Kind.CHAIR, home::contains);
        if (spot != null) {
            approachDeadline = now + APPROACH_TIMEOUT;
            spot.approach(npc);
        }
    }

    @Override
    public void stop() {
        npc.getNavigation().stop();
        npc.leaveNightRest();
        spot = null;
    }

    private boolean canStayAt(House house) {
        return npc.canFollowDailyRoutine() && house.isValid()
                && house.contains(npc.getSleepingPos().orElseGet(npc::blockPosition))
                && (!npc.isPassenger() || npc.isSittingInChair());
    }
}
