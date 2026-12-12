package org.confluence.mod.api.event.item;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * 计算重铸价格时触发。初始价格已包含饰品折扣，服务端在扣款前会重新询价。
 */
public final class ReforgeCostEvent extends PlayerEvent {
    private final ItemStack stack;
    private int cost;

    public ReforgeCostEvent(Player player, ItemStack stack, int cost) {
        super(player);
        this.stack = stack;
        this.cost = cost;
    }

    /**
     * 返回询价物品的副本。修改副本不会影响重铸槽。
     */
    public ItemStack getStack() {
        return stack.copy();
    }

    /**
     * 返回当前整组物品的重铸价格，单位为铜币。
     */
    public int getCost() {
        return cost;
    }

    /**
     * @param cost 以铜币为单位的总价，负数按零处理
     */
    public void setCost(int cost) {
        this.cost = Math.max(0, cost);
    }
}
