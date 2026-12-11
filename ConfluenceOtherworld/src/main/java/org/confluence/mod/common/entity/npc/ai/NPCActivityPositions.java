package org.confluence.mod.common.entity.npc.ai;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Path;
import org.confluence.lib.util.LibUtils;
import org.confluence.mod.common.entity.npc.BaseNPC;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Predicate;

/// 只在加载中的区块找站位，由原版导航判断目的地是否可达。
final class NPCActivityPositions {
    private NPCActivityPositions() {}

    static Set<BlockPos> nearby(BaseNPC npc, int radius, int height, Predicate<BlockPos> filter) {
        BlockPos origin = npc.blockPosition();
        Set<BlockPos> stands = new HashSet<>();
        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-radius, -height, -radius),
                origin.offset(radius, height, radius))) {
            if (canStand(npc.level(), pos) && filter.test(pos)) stands.add(pos.immutable());
        }
        return stands;
    }

    static boolean canStand(Level level, BlockPos pos) {
        if (!LibUtils.hasChunkAt(level, pos) || level.isOutsideBuildHeight(pos.above())) return false;
        BlockPos floor = pos.below();
        return level.getBlockState(floor).isFaceSturdy(level, floor, Direction.UP)
                && level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
                && level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()
                && level.getFluidState(pos).isEmpty();
    }

    static @Nullable Path findPath(BaseNPC npc, Set<BlockPos> destinations) {
        if (destinations.isEmpty()) return null;
        Path path = npc.getNavigation().createPath(destinations, 0);
        return path != null && path.canReach() ? path : null;
    }
}
