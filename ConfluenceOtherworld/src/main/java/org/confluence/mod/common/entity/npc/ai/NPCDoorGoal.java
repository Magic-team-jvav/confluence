package org.confluence.mod.common.entity.npc.ai;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.DoorInteractGoal;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;
import org.confluence.mod.common.entity.npc.BaseNPC;

/// 只负责关闭本目标亲手打开的门。门口还有人通行时延后关门。
public final class NPCDoorGoal extends DoorInteractGoal {
    private static final int CLOSE_DELAY = 10;
    private static final int MAX_WAIT = 80;
    private final BaseNPC npc;
    private BlockPos lowerDoor;
    private DoorBlock openedDoor;
    private long closeAfter;
    private long giveUpAt;

    public NPCDoorGoal(BaseNPC npc) {
        super(npc);
        this.npc = npc;
    }

    @Override
    public boolean canUse() {
        if (!super.canUse() || isOpen()) return false;
        BlockState state = npc.level().getBlockState(doorPos);
        return state.getBlock() instanceof DoorBlock && !state.getValue(DoorBlock.POWERED);
    }

    @Override
    public void start() {
        super.start();
        BlockState state = npc.level().getBlockState(doorPos);
        lowerDoor = state.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER ? doorPos.below() : doorPos;
        openedDoor = (DoorBlock) state.getBlock();
        setOpen(true);
        long now = npc.level().getGameTime();
        closeAfter = now + CLOSE_DELAY;
        giveUpAt = now + MAX_WAIT;
    }

    @Override
    public boolean canContinueToUse() {
        long now = npc.level().getGameTime();
        return now < giveUpAt && isStillOurOpenDoor() && (now < closeAfter || doorwayOccupied());
    }

    @Override
    public void stop() {
        if (isStillOurOpenDoor() && !doorwayOccupied()) setOpen(false);
        openedDoor = null;
    }

    private boolean isStillOurOpenDoor() {
        if (openedDoor == null || !npc.level().hasChunkAt(lowerDoor)) return false;
        BlockState state = npc.level().getBlockState(lowerDoor);
        return state.is(openedDoor) && state.getValue(DoorBlock.OPEN) && !state.getValue(DoorBlock.POWERED);
    }

    private boolean doorwayOccupied() {
        AABB doorway = new AABB(lowerDoor).expandTowards(0, 1, 0).inflate(0.65, 0, 0.65);
        return !npc.level().getEntitiesOfClass(LivingEntity.class, doorway, LivingEntity::isAlive).isEmpty();
    }
}
