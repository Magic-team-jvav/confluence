package org.confluence.mod.api.event.soulcerer;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * 服务端切换资源模式并完成资源结算后触发。进入灵魂模式时 soulMode 为 true，切回魔力模式时为 false。
 */
public final class SoulModeChangedEvent extends PlayerEvent {
    private final boolean soulMode;

    public SoulModeChangedEvent(ServerPlayer player, boolean soulMode) {
        super(player);
        this.soulMode = soulMode;
    }

    public boolean isSoulMode() {
        return soulMode;
    }
}
