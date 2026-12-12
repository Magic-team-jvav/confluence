package org.confluence.mod.api.event.soulcerer;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * 服务端更新仪式次数、栏位及技能解锁记录后触发。次数增加和减少都会触发。
 */
public final class SoulRitualChangedEvent extends PlayerEvent {
    private final int previousCount;
    private final int currentCount;

    public SoulRitualChangedEvent(ServerPlayer player, int previousCount, int currentCount) {
        super(player);
        this.previousCount = previousCount;
        this.currentCount = currentCount;
    }

    public int getPreviousCount() {
        return previousCount;
    }

    public int getCurrentCount() {
        return currentCount;
    }
}
