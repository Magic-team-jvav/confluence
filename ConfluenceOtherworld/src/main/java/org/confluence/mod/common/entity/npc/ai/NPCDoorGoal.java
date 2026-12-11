package org.confluence.mod.common.entity.npc.ai;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.DoorInteractGoal;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;
import org.confluence.lib.util.LibUtils;
import org.confluence.mod.common.entity.npc.BaseNPC;

import java.util.HashMap;
import java.util.Map;

/// 记住 NPC 打开的门，等门口腾空后再关。
public final class NPCDoorGoal extends DoorInteractGoal {
    private static final int CLOSE_DELAY = 20;
    private final Map<BlockPos, OpenDoor> pendingDoors = new HashMap<>();

    public NPCDoorGoal(BaseNPC npc) {
        super(npc);
    }

    @Override
    public boolean canUse() {
        return !pendingDoors.isEmpty() || findClosedDoor();
    }

    @Override
    public boolean canContinueToUse() {
        return !pendingDoors.isEmpty();
    }

    @Override
    public void tick() {
        if (findClosedDoor()) {
            BlockState state = mob.level().getBlockState(doorPos);
            BlockPos lower = state.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER ? doorPos.below() : doorPos;
            setOpen(true);
            pendingDoors.put(lower, new OpenDoor((DoorBlock) state.getBlock(), mob.level().getGameTime() + CLOSE_DELAY));
        }

        pendingDoors.entrySet().removeIf(entry -> closeWhenClear(entry.getKey(), entry.getValue()));
    }

    private boolean findClosedDoor() {
        if (!super.canUse() || isOpen()) return false;
        BlockState state = mob.level().getBlockState(doorPos);
        return state.getBlock() instanceof DoorBlock && !state.getValue(DoorBlock.POWERED);
    }

    private boolean closeWhenClear(BlockPos lower, OpenDoor opened) {
        var level = mob.level();
        if (!LibUtils.hasChunkAt(level, lower)) return true;
        BlockState state = level.getBlockState(lower);
        if (!state.is(opened.block()) || state.getValue(DoorBlock.HALF) != DoubleBlockHalf.LOWER
                || !state.getValue(DoorBlock.OPEN) || state.getValue(DoorBlock.POWERED)) {
            return true;
        }
        if (level.getGameTime() < opened.closeAfter()) return false;

        AABB doorway = new AABB(lower).expandTowards(0, 1, 0).inflate(0.15, 0, 0.15);
        if (!level.getEntitiesOfClass(LivingEntity.class, doorway, LivingEntity::isAlive).isEmpty()) {
            return false;
        }
        opened.block().setOpen(mob, level, state, lower, false);
        return true;
    }

    private record OpenDoor(DoorBlock block, long closeAfter) {}
}
