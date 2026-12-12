package org.confluence.mod.api.event.npc;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import org.confluence.mod.common.entity.npc.BaseNPC;

/**
 * 服务端首次解救该职业的 NPC 后触发。此时已解锁并安排迁居，实际入住另见 {@link NPCHouseChangedEvent}。
 */
public final class NPCRescuedEvent extends PlayerEvent {
    private final BaseNPC npc;
    private final BlockPos destination;

    public NPCRescuedEvent(ServerPlayer player, BaseNPC npc, BlockPos destination) {
        super(player);
        this.npc = npc;
        this.destination = destination;
    }

    public BaseNPC getNpc() {
        return npc;
    }

    public BlockPos getDestination() {
        return destination;
    }
}
