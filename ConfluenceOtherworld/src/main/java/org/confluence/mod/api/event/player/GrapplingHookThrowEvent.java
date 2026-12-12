package org.confluence.mod.api.event.player;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * 服务端确认抓钩可用后、收回旧钩前触发。取消后保留当前已抛出的抓钩。
 */
public final class GrapplingHookThrowEvent extends PlayerEvent implements ICancellableEvent {
    private final ItemStack stack;
    private float velocity;

    public GrapplingHookThrowEvent(ServerPlayer player, ItemStack stack, float velocity) {
        super(player);
        this.stack = stack;
        this.velocity = velocity;
    }

    public ItemStack getStack() {
        return stack;
    }

    public float getVelocity() {
        return velocity;
    }

    /**
     * @param velocity 抛出时的初速度，单位为格每刻
     */
    public void setVelocity(float velocity) {
        this.velocity = velocity;
    }
}
