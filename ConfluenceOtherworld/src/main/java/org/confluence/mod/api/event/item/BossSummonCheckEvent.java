package org.confluence.mod.api.event.item;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * 服务端检查召唤物的使用条件时触发。允许使用后仍会检查同类 Boss 是否已存在。
 */
public final class BossSummonCheckEvent extends PlayerEvent {
    private final InteractionHand hand;
    private final ItemStack stack;
    private boolean allowed;

    public BossSummonCheckEvent(Player player, InteractionHand hand, ItemStack stack, boolean allowed) {
        super(player);
        this.hand = hand;
        this.stack = stack;
        this.allowed = allowed;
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
     * 初值由召唤物的时间、群系等使用条件决定。
     */
    public boolean isAllowed() {
        return allowed;
    }

    /**
     * @param allowed 是否继续检查同类 Boss 并尝试生成。
     */
    public void setAllowed(boolean allowed) {
        this.allowed = allowed;
    }
}
