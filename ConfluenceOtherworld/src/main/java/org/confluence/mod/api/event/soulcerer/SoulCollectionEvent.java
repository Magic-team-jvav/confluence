package org.confluence.mod.api.event.soulcerer;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * 服务端结算击杀获得的灵魂前触发。取消后跳过本次收集。
 */
public class SoulCollectionEvent extends PlayerEvent implements ICancellableEvent {
    private final LivingEntity victim;
    private final float originalAmount;
    private float amount;

    public SoulCollectionEvent(ServerPlayer player, LivingEntity victim, float amount) {
        super(player);
        this.victim = victim;
        this.originalAmount = amount;
        this.amount = amount;
    }

    public LivingEntity getVictim() {
        return victim;
    }

    public float getOriginalAmount() {
        return originalAmount;
    }

    public float getAmount() {
        return amount;
    }

    /** 设置此次击败目标后获得的灵魂点数。 */
    public void setAmount(float amount) {
        this.amount = amount;
    }
}
