package org.confluence.mod.common.entity.npc.ai;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StainedGlassBlock;
import net.minecraft.world.level.block.StainedGlassPaneBlock;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.confluence.lib.util.LibUtils;
import org.confluence.mod.common.data.saved.HouseHandler;
import org.confluence.mod.common.entity.npc.AnglerNPC;
import org.confluence.mod.common.entity.npc.BaseNPC;
import org.confluence.mod.common.entity.npc.house.House;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/// 以实际存在的花、灯笼、窗户和水边作为停留点。出门时也可在屋外短暂停步。
public final class NPCObserveSurroundingsGoal extends Goal {
    private static final int SEARCH_INTERVAL = 220;
    private static final int WALK_TIMEOUT = 160;
    private static final int WATCH_TICKS = 50;
    private static final int RESUME_WINDOW = 200;

    private final BaseNPC npc;
    private @Nullable Path path;
    private @Nullable BlockPos standing;
    private @Nullable Vec3 view;
    private @Nullable BlockPos lastPlace;
    private @Nullable BlockPos interruptedPlace;
    private long resumeUntil;
    private long nextSearch;
    private long deadline;
    private boolean watching;
    private boolean lookedAfterLeaving;

    public NPCObserveSurroundingsGoal(BaseNPC npc) {
        this.npc = npc;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (!npc.canFollowDailyRoutine() || npc.isSittingInChair() || npc.isSleeping() || npc.isPassenger())
            return false;
        long now = npc.level().getGameTime();
        if (interruptedPlace != null) {
            BlockPos previous = interruptedPlace;
            interruptedPlace = null;
            House home = npc.getHouse();
            if (now < resumeUntil && npc.blockPosition().distSqr(previous) <= 64
                    && NPCActivityPositions.canStand(npc.level(), previous) && allowed(previous, home)) {
                Vec3 focus = scenery(previous, home);
                if (focus != null && walkTo(previous, focus)) return true;
            }
        }
        boolean morning = NPCNightRoutine.isMorning(npc.level());
        if (!morning) lookedAfterLeaving = false;
        boolean leaving = morning && !lookedAfterLeaving && npc.getHouse().isValid()
                && npc.getHouse().contains(npc.blockPosition());
        if (now < nextSearch && !leaving) return false;
        if (leaving) lookedAfterLeaving = true;
        nextSearch = now + SEARCH_INTERVAL + npc.getRandom().nextInt(SEARCH_INTERVAL);
        return choose(leaving);
    }

    @Override
    public boolean canContinueToUse() {
        return standing != null && npc.canFollowDailyRoutine() && npc.level().getGameTime() < deadline
                && (!watching || npc.blockPosition().equals(standing));
    }

    @Override
    public void start() {
        npc.getNavigation().stop();
        watching = false;
        deadline = npc.level().getGameTime() + WALK_TIMEOUT;
        if (path != null) npc.getNavigation().moveTo(path, 0.9);
    }

    @Override
    public void tick() {
        if (standing == null || view == null) return;
        if (!watching && npc.getNavigation().isDone()) {
            if (!npc.blockPosition().equals(standing)) {
                standing = null;
                return;
            }
            watching = true;
            lastPlace = standing;
            deadline = npc.level().getGameTime() + WATCH_TICKS + npc.getRandom().nextInt(WATCH_TICKS);
        }
        if (watching) npc.getLookControl().setLookAt(view.x, view.y, view.z);
    }

    @Override
    public void stop() {
        long now = npc.level().getGameTime();
        if (watching && standing != null && now < deadline && !npc.canFollowDailyRoutine()) {
            interruptedPlace = standing;
            resumeUntil = now + RESUME_WINDOW;
        }
        npc.getNavigation().stop();
        path = null;
        standing = null;
        view = null;
    }

    private boolean choose(boolean leavingHome) {
        House home = npc.getHouse();
        Map<BlockPos, Vec3> views = new HashMap<>();
        var positions = NPCActivityPositions.nearby(npc, 8, 2, pos -> {
            if (pos.equals(lastPlace) || !allowed(pos, home)) return false;
            Vec3 focus = leavingHome && !home.contains(pos) && npc.level().canSeeSky(pos.above())
                    ? Vec3.atCenterOf(pos).add(Vec3.atCenterOf(pos).subtract(Vec3.atCenterOf(home.center())).normalize().scale(3))
                    : leavingHome ? null : scenery(pos, home);
            if (focus == null) return false;
            views.put(pos.immutable(), focus);
            return true;
        });
        BlockPos origin = npc.blockPosition();
        path = NPCActivityPositions.findPath(npc, positions);
        standing = path == null ? positions.contains(origin) ? origin : null : path.getTarget();
        view = standing == null ? null : views.get(standing);
        return view != null;
    }

    private boolean walkTo(BlockPos pos, Vec3 focus) {
        path = NPCActivityPositions.findPath(npc, Set.of(pos));
        if (path == null && !npc.blockPosition().equals(pos)) return false;
        standing = pos;
        view = focus;
        return true;
    }

    private boolean allowed(BlockPos pos, House home) {
        return home.isValid() && home.contains(pos)
                || HouseHandler.INSTANCE.findHouseAt(npc.level().dimension(), pos) == null;
    }

    private @Nullable Vec3 scenery(BlockPos pos, House home) {
        Level level = npc.level();
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos adjacent = pos.relative(side);
            if (!LibUtils.hasChunkAt(level, adjacent)) continue;
            if (level.getFluidState(adjacent.below()).is(FluidTags.WATER)
                    && (npc instanceof AnglerNPC || !home.isValid() || !home.contains(pos))) {
                return Vec3.atCenterOf(adjacent.below());
            }
            var state = level.getBlockState(adjacent);
            var eyeLevel = level.getBlockState(adjacent.above());
            if (state.is(BlockTags.FLOWERS) || state.is(Blocks.LANTERN) || state.is(Blocks.SOUL_LANTERN))
                return Vec3.atCenterOf(adjacent);
            if (home.isValid() && home.contains(pos)
                    && (eyeLevel.is(Blocks.GLASS) || eyeLevel.is(Blocks.GLASS_PANE) || eyeLevel.is(Blocks.TINTED_GLASS)
                    || eyeLevel.getBlock() instanceof StainedGlassBlock || eyeLevel.getBlock() instanceof StainedGlassPaneBlock))
                return Vec3.atCenterOf(adjacent.above());
        }
        return null;
    }
}
