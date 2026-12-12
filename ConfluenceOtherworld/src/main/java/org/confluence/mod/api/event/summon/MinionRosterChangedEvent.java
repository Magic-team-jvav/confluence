package org.confluence.mod.api.event.summon;

import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import org.confluence.mod.common.summoner.minion.Minion;

import java.util.List;

/**
 * 服务端完成栏位检查和移除操作后，每位玩家每刻最多触发一次。同一刻加入又移除的召唤物不计入变化。
 */
public final class MinionRosterChangedEvent extends PlayerEvent {
    private final List<Minion> added;
    private final List<Minion> removed;

    public MinionRosterChangedEvent(Player player, List<Minion> added, List<Minion> removed) {
        super(player);
        this.added = List.copyOf(added);
        this.removed = List.copyOf(removed);
    }

    public List<Minion> getAdded() {
        return added;
    }

    public List<Minion> getRemoved() {
        return removed;
    }
}
