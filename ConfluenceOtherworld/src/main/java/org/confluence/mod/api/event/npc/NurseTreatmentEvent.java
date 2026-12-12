package org.confluence.mod.api.event.npc;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import org.confluence.mod.common.entity.npc.NurseNPC;

/**
 * 服务端计算护士治疗费用后、扣款前触发。取消会跳过扣款、恢复生命和清除减益。
 */
public final class NurseTreatmentEvent extends PlayerEvent implements ICancellableEvent {
    private final NurseNPC nurse;
    private long cost;

    public NurseTreatmentEvent(ServerPlayer player, NurseNPC nurse, long cost) {
        super(player);
        this.nurse = nurse;
        this.cost = cost;
    }

    public NurseNPC getNurse() {
        return nurse;
    }

    public long getCost() {
        return cost;
    }

    /**
     * @param cost 本次治疗所需铜币，设为零时免费治疗
     */
    public void setCost(long cost) {
        this.cost = Math.max(0L, cost);
    }
}
