package org.confluence.mod.api.event.npc;

import net.minecraftforge.eventbus.api.Event;
import org.confluence.mod.common.entity.npc.BaseNPC;

/**
 * 服务端登记居民到达或离开时触发。解救居民另见 {@link NPCRescuedEvent}。
 */
public abstract class TownResidentEvent extends Event {
    private final BaseNPC npc;

    protected TownResidentEvent(BaseNPC npc) {
        this.npc = npc;
    }

    public BaseNPC getNpc() {
        return npc;
    }

    /**
     * 到达时没有住所且安排了离开时间的居民标记为临时居民。
     */
    public static final class Arrived extends TownResidentEvent {
        private final boolean temporary;

        public Arrived(BaseNPC npc, boolean temporary) {
            super(npc);
            this.temporary = temporary;
        }

        public boolean isTemporary() {
            return temporary;
        }
    }

    /**
     * 解除住房登记后触发，包括居民死亡。可用 {@link BaseNPC#isAlive()} 区分。
     */
    public static final class Departed extends TownResidentEvent {
        public Departed(BaseNPC npc) {
            super(npc);
        }
    }
}
