package org.confluence.mod.api.event.mana;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;

/**
 * 魔力存储接受恢复或消耗请求时触发。消耗量已计入减免，尚未检查自动补蓝。
 * 取消会使本次请求返回失败。直接赋值和读取存档时不会触发。
 */
public final class ManaChangeEvent extends LivingEvent implements ICancellableEvent {
    private final Action action;
    private final ItemStack sourceStack;
    private float amount;

    public ManaChangeEvent(LivingEntity owner, Action action, float amount) {
        this(owner, action, amount, ItemStack.EMPTY);
    }

    public ManaChangeEvent(LivingEntity owner, Action action, float amount, ItemStack sourceStack) {
        super(owner);
        this.sourceStack = sourceStack;
        this.action = action;
        this.amount = amount;
    }

    /**
     * 返回发起本次消耗的物品，仅供读取。恢复魔力或未指定来源时返回 {@link ItemStack#EMPTY}。
     */
    public ItemStack getSourceStack() {
        return sourceStack;
    }

    /**
     * 返回本次请求的操作类型。
     */
    public Action getAction() {return action;}

    /**
     * 返回当前请求的魔力点数。
     */
    public float getAmount() {return amount;}

    /**
     * @param amount 请求恢复或消耗的魔力点数，方向由 {@link #getAction()} 决定
     */
    public void setAmount(float amount) {
        this.amount = Math.max(0, amount);
    }

    /**
     * 区分恢复、普通消耗和直接扣除魔力的请求。
     */
    public enum Action {
        RESTORE,
        CONSUME,
        /**
         * 只使用现有魔力，不触发自动补蓝。
         */
        DIRECT_CONSUME
    }
}
