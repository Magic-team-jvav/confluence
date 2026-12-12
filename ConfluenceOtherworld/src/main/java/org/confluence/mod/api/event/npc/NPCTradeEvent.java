package org.confluence.mod.api.event.npc;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import org.confluence.mod.common.entity.npc.BaseNPC;

import java.util.List;

/**
 * 服务端处理 NPC 商店交易时触发。一次批量购买只发送一组事件，打开商店和刷新报价不会触发。
 * 修改报价请使用 {@link NPCTradePriceEvent}，调整商品列表请使用 {@link NPCTradeOffersEvent}。
 */
public abstract class NPCTradeEvent extends PlayerEvent {
    private final BaseNPC npc;
    private final Transaction transaction;

    protected NPCTradeEvent(ServerPlayer player, BaseNPC npc, Transaction transaction) {
        super(player);
        this.npc = npc;
        this.transaction = transaction;
    }

    /**
     * 返回与玩家交易的 NPC。
     */
    public BaseNPC getNpc() {
        return npc;
    }

    /**
     * 返回本次结算的快照。成功交易的前后事件共享同一份快照。
     */
    public Transaction getTransaction() {
        return transaction;
    }

    /**
     * 从玩家视角区分交易方向和支付方式。
     */
    public enum Action {
        /**
         * 用钱币购买商店商品。
         */
        BUY,
        /**
         * 向商店出售物品，包含原价退货。
         */
        SELL,
        /**
         * 买回本次打开商店后卖出的物品。
         */
        BUYBACK,
        /**
         * 用材料换取商品。
         */
        BARTER
    }

    /**
     * @param action  交易类型。
     * @param stack   整笔交易中玩家获得或售出的物品，数量已包含全部批次。
     * @param batches 购买的商品组数，出售和回购均为一组。
     * @param price   玩家支付或收到的铜币总数，以物易物时为零。
     * @param costs   每组商品消耗的材料，钱币交易时为空。同种材料可分多项列出。
     */
    public record Transaction(Action action, ItemStack stack, int batches, long price,
                              List<ItemStack> costs) {
        public Transaction {
            stack = stack.copy();
            costs = costs.stream().map(ItemStack::copy).toList();
        }

        /**
         * 返回整笔交易的物品副本。
         */
        @Override
        public ItemStack stack() {
            return stack.copy();
        }

        /**
         * 返回单组材料的副本。每项数量乘以 {@link #batches()} 即为该项的总消耗。
         */
        @Override
        public List<ItemStack> costs() {
            return costs.stream().map(ItemStack::copy).toList();
        }
    }

    /**
     * 确定数量和价格后、转移钱币和物品前触发。取消会终止整笔交易。
     * 此时扣款或扣除材料仍可能失败，确认成交请监听 {@link Post}。
     */
    public static final class Pre extends NPCTradeEvent implements ICancellableEvent {
        public Pre(ServerPlayer player, BaseNPC npc, Transaction transaction) {
            super(player, npc, transaction);
        }
    }

    /**
     * 钱币、物品及回购记录均已结算后触发。失败或取消的交易不会触发。
     */
    public static final class Post extends NPCTradeEvent {
        public Post(ServerPlayer player, BaseNPC npc, Transaction transaction) {
            super(player, npc, transaction);
        }
    }
}
