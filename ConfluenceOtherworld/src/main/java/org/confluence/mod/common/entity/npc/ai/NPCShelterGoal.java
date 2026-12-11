package org.confluence.mod.common.entity.npc.ai;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.pathfinder.Path;
import org.confluence.lib.util.LibUtils;
import org.confluence.mod.common.entity.npc.BaseNPC;
import org.confluence.mod.common.entity.npc.house.House;
import org.confluence.mod.common.gameevent.GoblinArmyGameEvent;
import org.confluence.mod.common.gameevent.PirateInvasionGameEvent;
import org.confluence.mod.util.OverworldUtils;

import java.util.EnumSet;
import java.util.Set;

/// 躲雨和避难共用寻路，启动及结束条件由触发原因决定。
public final class NPCShelterGoal extends Goal {
    private static final int SHELTER_RADIUS = 8;
    private static final int PATH_TIMEOUT = 200;
    private static final int RETRY_TICKS = 60;

    private final BaseNPC npc;
    private final Trigger trigger;
    private Path path;
    private BlockPos shelter;
    private long nextSearch;
    private long deadline;
    private boolean reached;

    public NPCShelterGoal(BaseNPC npc, Trigger trigger) {
        this.npc = npc;
        this.trigger = trigger;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (!npc.canFollowDailyRoutine() || npc.isSleeping() || npc.isPassenger() && !npc.isSittingInChair())
            return false;
        long now = npc.level().getGameTime();
        if (now < nextSearch || !stillNeeded()) return false;
        if (trigger == Trigger.RAIN && !npc.level().isRainingAt(npc.blockPosition().above()))
            return false;

        nextSearch = now + RETRY_TICKS;
        House home = npc.getHouse();
        Set<BlockPos> candidates = NPCActivityPositions.nearby(npc, SHELTER_RADIUS, 3, this::covered);
        if (trigger == Trigger.INVASION && home.isValid()) {
            // 优先退进自己的住处，住处走不到时才考虑附近的遮挡。
            Set<BlockPos> homeStands = NPCActivityPositions.nearby(npc, 16, 4, pos -> home.contains(pos) && covered(pos));
            if (choose(homeStands)) return true;
        }
        return choose(candidates);
    }

    @Override
    public boolean canContinueToUse() {
        return shelter != null && npc.canFollowDailyRoutine() && stillNeeded() && covered(shelter)
                && (reached ? npc.blockPosition().equals(shelter) : npc.level().getGameTime() < deadline);
    }

    @Override
    public void start() {
        npc.getNavigation().stop();
        deadline = npc.level().getGameTime() + PATH_TIMEOUT;
        reached = npc.blockPosition().equals(shelter);
        if (path != null) npc.getNavigation().moveTo(path, trigger == Trigger.INVASION ? 1.2 : 1.0);
    }

    @Override
    public void tick() {
        if (!reached && npc.getNavigation().isDone()) {
            reached = npc.blockPosition().equals(shelter);
            if (!reached) deadline = npc.level().getGameTime();
        }
        if (reached && trigger == Trigger.RAIN) {
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockPos outside = shelter.relative(side, 2).above();
                if (npc.level().isRainingAt(outside)) {
                    npc.getLookControl().setLookAt(outside.getX() + 0.5, outside.getY(), outside.getZ() + 0.5);
                    break;
                }
            }
        }
    }

    @Override
    public void stop() {
        npc.getNavigation().stop();
        path = null;
        shelter = null;
    }

    private boolean choose(Set<BlockPos> positions) {
        if (positions.contains(npc.blockPosition())) {
            path = null;
            shelter = npc.blockPosition();
            return true;
        }
        path = NPCActivityPositions.findPath(npc, positions);
        shelter = path == null ? null : path.getTarget();
        return shelter != null;
    }

    private boolean covered(BlockPos stand) {
        return LibUtils.hasChunkAt(npc.level(), stand) && !npc.level().canSeeSky(stand.above());
    }

    private boolean stillNeeded() {
        Level level = npc.level();
        if (trigger == Trigger.RAIN) {
            if (!level.isRaining() || npc.getActiveNightRoutine() != NPCNightRoutine.OFF && npc.getHouse().isValid())
                return false;
            BlockPos columnTop = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, npc.blockPosition());
            return level.isRainingAt(columnTop);
        }
        return level.dimension() == OverworldUtils.dimension()
                && (GoblinArmyGameEvent.INSTANCE.started() || PirateInvasionGameEvent.INSTANCE.started())
                && (!npc.canDefendSelf() || !npc.getCombatProfile().reactsToEnemies(npc)
                || npc.getCombatProfile().values(npc).attackRange() <= 0);
    }

    public enum Trigger {RAIN, INVASION}
}
