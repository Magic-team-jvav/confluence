package org.confluence.mod.api.event.npc;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import org.confluence.mod.common.entity.npc.BaseNPC;

/**
 * 服务端计算普通货币交易价格时触发。显示报价与成交时均会查询，原价退款、回购及以物易物沿用各自的结算规则。
 */
public final class NPCTradePriceEvent extends PlayerEvent {
    private final BaseNPC npc;
    private final ItemStack stack;
    private final boolean buying;
    private long price;

    public NPCTradePriceEvent(ServerPlayer player, BaseNPC npc, ItemStack stack, boolean buying, long price) {
        super(player);
        this.npc = npc;
        this.stack = stack;
        this.buying = buying;
        this.price = price;
    }

    public BaseNPC getNpc() {
        return npc;
    }

    public ItemStack getStack() {
        return stack;
    }

    /**
     * @return 玩家向 NPC 购买时为 true，向 NPC 出售时为 false
     */
    public boolean isBuying() {
        return buying;
    }

    public long getPrice() {
        return price;
    }

    /**
     * @param price 当前整组物品的铜币价格。设为零会阻止这笔普通交易。
     */
    public void setPrice(long price) {
        this.price = Math.max(0, price);
    }
}
