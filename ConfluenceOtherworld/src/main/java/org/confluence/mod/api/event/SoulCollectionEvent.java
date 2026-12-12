package org.confluence.mod.api.event;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.Cancelable;

/**
 * 服务端结算击杀获得的灵魂前触发。取消后跳过本次收集。
 */
@Cancelable
public class SoulCollectionEvent extends PlayerEvent {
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
