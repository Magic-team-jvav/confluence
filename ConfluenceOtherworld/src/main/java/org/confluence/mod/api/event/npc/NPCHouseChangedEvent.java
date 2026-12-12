package org.confluence.mod.api.event.npc;

import net.minecraftforge.eventbus.api.Event;
import org.confluence.mod.common.entity.npc.BaseNPC;
import org.confluence.mod.common.entity.npc.house.House;

/**
 * 服务端更新 NPC 住房后触发。入住和迁出时，空缺的一侧用 {@link House#EMPTY} 表示。
 */
public final class NPCHouseChangedEvent extends Event {
    private final BaseNPC npc;
    private final House previousHouse;
    private final House currentHouse;

    public NPCHouseChangedEvent(BaseNPC npc, House previousHouse, House currentHouse) {
        this.npc = npc;
        this.previousHouse = previousHouse;
        this.currentHouse = currentHouse;
    }

    public BaseNPC getNpc() {
        return npc;
    }

    public House getPreviousHouse() {
        return previousHouse;
    }

    public House getCurrentHouse() {
        return currentHouse;
    }
}
