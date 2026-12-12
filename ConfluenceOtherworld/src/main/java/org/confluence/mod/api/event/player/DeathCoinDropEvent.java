package org.confluence.mod.api.event.player;

import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.PlayerEvent;

/**
 * 玩家死亡时，在计算难度和保留物品规则后触发。金额只包含随身携带的货币，单位为铜币。
 */
public final class DeathCoinDropEvent extends PlayerEvent {
    private final long balance;
    private long amount;

    public DeathCoinDropEvent(Player player, long balance, long amount) {
        super(player);
        this.balance = balance;
        this.amount = amount;
    }

    public long getBalance() {
        return balance;
    }

    public long getAmount() {
        return amount;
    }

    /**
     * @param amount 实际扣除并掉落的金额，限制在零与随身余额之间
     */
    public void setAmount(long amount) {
        this.amount = Math.min(balance, Math.max(0L, amount));
    }
}
