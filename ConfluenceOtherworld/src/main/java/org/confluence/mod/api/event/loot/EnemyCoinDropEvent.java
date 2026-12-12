package org.confluence.mod.api.event.loot;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.event.entity.living.LivingEvent;

/**
 * 服务端结算敌怪掉落的货币时触发。金额已包含世界进度与状态加成，自动存款和地面掉落共用同一笔金额。
 */
public final class EnemyCoinDropEvent extends LivingEvent {
    private final DamageSource damageSource;
    private int amount;

    public EnemyCoinDropEvent(LivingEntity entity, DamageSource damageSource, int amount) {
        super(entity);
        this.damageSource = damageSource;
        this.amount = amount;
    }

    public DamageSource getDamageSource() {
        return damageSource;
    }

    public int getAmount() {
        return amount;
    }

    /**
     * @param amount 铜币总数，设为零时跳过本次货币结算
     */
    public void setAmount(int amount) {
        this.amount = Math.max(0, amount);
    }
}
