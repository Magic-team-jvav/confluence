package org.confluence.mod.api.event.item;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * 手持召唤物生成的 Boss 成功加入世界后，服务端在扣除物品前通过 {@link NeoForge#EVENT_BUS} 发布。
 * 取消事件会保留物品，同时继续召唤。拥有无限物品的玩家不会触发此事件。
 */
public final class BossSummonConsumeEvent extends PlayerEvent implements ICancellableEvent {
    private final InteractionHand hand;
    private final ItemStack stack;
    private final Mob boss;

    public BossSummonConsumeEvent(Player player, InteractionHand hand, ItemStack stack, Mob boss) {
        super(player);
        this.hand = hand;
        this.stack = stack;
        this.boss = boss;
    }

    /**
     * 返回使用召唤物的手。
     */
    public InteractionHand getHand() {
        return hand;
    }

    /**
     * 返回本次使用的召唤物。
     */
    public ItemStack getStack() {
        return stack;
    }

    /**
     * 返回已加入世界的 Boss。
     */
    public Mob getBoss() {
        return boss;
    }
}
