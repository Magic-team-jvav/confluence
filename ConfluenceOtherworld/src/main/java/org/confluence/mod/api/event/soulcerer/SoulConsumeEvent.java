package org.confluence.mod.api.event.soulcerer;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * 服务端检查技能消耗前触发，创造模式也会触发。取消会中止本次消耗请求。
 */
public class SoulConsumeEvent extends PlayerEvent implements ICancellableEvent {
    private final float originalAmount;
    private float amount;
    private float healthPerSoul;

    public SoulConsumeEvent(ServerPlayer player, float amount, float healthPerSoul) {
        super(player);
        this.originalAmount = amount;
        this.amount = amount;
        this.healthPerSoul = healthPerSoul;
    }

    public float getOriginalAmount() {
        return originalAmount;
    }

    public float getAmount() {
        return amount;
    }

    /** 设置本次施法需要的灵魂点数，缺少的部分再按透支规则结算。 */
    public void setAmount(float amount) {
        this.amount = amount;
    }

    public float getHealthPerSoul() {
        return healthPerSoul;
    }

    /** @param healthPerSoul 每缺少一点灵魂需要代偿的生命值 */
    public void setHealthPerSoul(float healthPerSoul) {
        this.healthPerSoul = healthPerSoul;
    }
}
