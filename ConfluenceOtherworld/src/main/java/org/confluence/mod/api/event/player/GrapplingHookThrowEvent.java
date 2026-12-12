package org.confluence.mod.api.event.player;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.Cancelable;

/**
 * 服务端确认抓钩可用后、收回旧钩前触发。取消后保留当前已抛出的抓钩。
 */
@Cancelable
public final class GrapplingHookThrowEvent extends PlayerEvent {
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
