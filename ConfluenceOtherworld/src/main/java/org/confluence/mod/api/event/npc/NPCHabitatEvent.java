package org.confluence.mod.api.event.npc;

import net.minecraft.core.BlockPos;
import net.minecraftforge.eventbus.api.Event;
import org.confluence.mod.common.entity.npc.BaseNPC;

/**
 * 查询 NPC 能否在指定位置居住时触发。房屋结构、占用情况和出生空间由调用方另行检查。
 */
public final class NPCHabitatEvent extends Event {
    private final BaseNPC npc;
    private final BlockPos pos;
    private boolean allowed;

    public NPCHabitatEvent(BaseNPC npc, BlockPos pos, boolean allowed) {
        this.npc = npc;
        this.pos = pos;
        this.allowed = allowed;
    }

    public BaseNPC getNpc() {
        return npc;
    }

    public BlockPos getPos() {
        return pos;
    }

    public boolean isAllowed() {
        return allowed;
    }

    /**
     * 设置当前地点是否满足该 NPC 的居住条件。
     */
    public void setAllowed(boolean allowed) {
        this.allowed = allowed;
    }
}
