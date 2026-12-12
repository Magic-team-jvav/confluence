package org.confluence.mod.api.event.item;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import org.confluence.mod.common.component.prefix.ModPrefix;
import org.confluence.mod.common.component.prefix.PrefixType;

/**
 * 服务端处理玩家提交的重铸请求时触发。预览价格、初次生成词条和指令修改不会触发。
 * 调整价格请使用 {@link ReforgeCostEvent}，调整候选词条请使用 {@link PrefixPoolEvent}。
 */
public abstract class ReforgeEvent extends PlayerEvent {
    private final ItemStack stack;
    private final PrefixType type;
    private final ModPrefix prefix;
    private final int cost;

    protected ReforgeEvent(ServerPlayer player, ItemStack stack, PrefixType type, ModPrefix prefix, int cost) {
        super(player);
        this.stack = stack;
        this.type = type;
        this.prefix = prefix;
        this.cost = cost;
    }

    /**
     * 返回当前阶段的物品快照。修改快照不会改变重铸槽中的物品。
     */
    public ItemStack getStack() {
        return stack.copy();
    }

    /**
     * 返回本次重铸使用的词条类型。
     */
    public PrefixType getType() {
        return type;
    }

    /**
     * 返回本次抽中的词条。
     */
    public ModPrefix getPrefix() {
        return prefix;
    }

    /**
     * 返回本次重铸的铜币价格。
     */
    public int getCost() {
        return cost;
    }

    /**
     * 扣款前触发，此时尚未确认余额。取消后不扣款、不更换词条，也不重新抽取。
     */
    public static final class Pre extends ReforgeEvent implements ICancellableEvent {
        public Pre(ServerPlayer player, ItemStack stack, PrefixType type, ModPrefix prefix, int cost) {
            super(player, stack, type, prefix, cost);
        }
    }

    /**
     * 扣款成功且新词条已写入物品后触发，不能取消。
     */
    public static final class Post extends ReforgeEvent {
        public Post(ServerPlayer player, ItemStack stack, PrefixType type, ModPrefix prefix, int cost) {
            super(player, stack, type, prefix, cost);
        }
    }
}
