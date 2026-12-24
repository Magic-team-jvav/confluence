package org.confluence.mod.common.entity.npc.ai;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;

/// 传送门没有实体碰撞，只在 NPC 自主寻路时将其视作障碍。
public final class NPCWalkNodeEvaluator extends WalkNodeEvaluator {
    @Override
    public PathType getPathType(PathfindingContext context, int x, int y, int z) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, y, z);
        if (context.getBlockState(pos).is(BlockTags.PORTALS)) return PathType.BLOCKED;
        return getPathTypeStatic(context, pos);
    }
}
