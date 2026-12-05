package org.confluence.mod.common.entity.npc.ai;

import net.minecraft.world.entity.ai.goal.Goal;
import org.confluence.mod.common.entity.npc.BaseNPC;

import java.util.EnumSet;

public final class NPCReturnHomeGoal extends Goal {
    private final BaseNPC npc;

    public NPCReturnHomeGoal(BaseNPC npc) {
        this.npc = npc;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        var house = npc.getHouse();
        if (!house.isValid() || !npc.canFollowDailyRoutine()) return false;
        if (npc.getActiveNightRoutine() != NPCNightRoutine.OFF) {
            return !house.contains(npc.blockPosition()) && (!npc.isPassenger() || npc.isSittingInChair());
        }
        return !npc.isPassenger() && npc.blockPosition().distSqr(house.center()) > 400;
    }

    @Override
    public void start() {
        npc.leaveChair();
        moveHome();
    }

    @Override
    public void tick() {
        if (npc.tickCount % 20 == 0) moveHome();
    }

    @Override
    public void stop() {
        npc.getNavigation().stop();
    }

    private void moveHome() {
        var pos = npc.getHouse().center();
        npc.getNavigation().moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 1.0);
    }
}
