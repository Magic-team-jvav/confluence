package org.confluence.mod.api.event.player;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * 服务端确认目标和虫洞药水有效后触发。取消会阻止传送并保留药水。
 */
public final class WormholeTeleportEvent extends PlayerEvent implements ICancellableEvent {
    private final ServerPlayer target;

    public WormholeTeleportEvent(ServerPlayer player, ServerPlayer target) {
        super(player);
        this.target = target;
    }

    public ServerPlayer getTarget() {
        return target;
    }
}
