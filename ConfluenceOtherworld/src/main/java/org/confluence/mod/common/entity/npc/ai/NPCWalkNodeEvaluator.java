package org.confluence.mod.common.entity.npc.ai;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;

/// 传送门没有实体碰撞，只在 NPC 自主寻路时将其视作障碍。
public final class NPCWalkNodeEvaluator extends WalkNodeEvaluator {
    @Override
    public BlockPathTypes getBlockPathType(BlockGetter level, int x, int y, int z) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, y, z);
        if (level.getBlockState(pos).is(BlockTags.PORTALS)) return BlockPathTypes.BLOCKED;
        return getBlockPathTypeStatic(level, pos);
    }
}
