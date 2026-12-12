package org.confluence.mod.api.event.soulcerer;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * 灵魂不足时，在结算生命代偿前触发。取消仅免除这次伤害，已消耗的灵魂和技能冷却不会返还。
 */
public class SoulOverdraftEvent extends PlayerEvent implements ICancellableEvent {
    private float amount;

    public SoulOverdraftEvent(ServerPlayer player, float amount) {
        super(player);
        this.amount = amount;
    }

    public float getAmount() {
        return amount;
    }

    /** 调整透支灵魂时扣除的生命值。 */
    public void setAmount(float amount) {
        this.amount = amount;
    }
}
