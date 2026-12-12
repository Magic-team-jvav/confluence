package org.confluence.mod.api.event;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.Cancelable;

/**
 * 灵魂不足时，在结算生命代偿前触发。取消仅免除这次伤害，已消耗的灵魂和技能冷却不会返还。
 */
@Cancelable
public class SoulOverdraftEvent extends PlayerEvent {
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
