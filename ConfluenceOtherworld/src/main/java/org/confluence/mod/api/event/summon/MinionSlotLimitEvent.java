package org.confluence.mod.api.event.summon;

import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import org.confluence.mod.common.summoner.minion.MinionSlotType;

/**
 * 查询仆从或哨兵栏位上限时触发。召唤检查和超限清理共用此值。
 * 在监听器中使用 {@link #getLimit()} 读取当前上限，重新查询玩家栏位会再次触发此事件。
 */
public final class MinionSlotLimitEvent extends PlayerEvent {
    private final MinionSlotType slotType;
    private int limit;

    public MinionSlotLimitEvent(Player player, MinionSlotType slotType, int limit) {
        super(player);
        this.slotType = slotType;
        this.limit = limit;
    }

    public MinionSlotType getSlotType() {return slotType;}

    public int getLimit() {return limit;}

    /**
     * 设置此类召唤物可用的栏位数，负值按零计算。
     */
    public void setLimit(int limit) {this.limit = Math.max(0, limit);}
}
