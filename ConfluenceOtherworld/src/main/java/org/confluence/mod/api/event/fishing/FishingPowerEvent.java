package org.confluence.mod.api.event.fishing;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * 服务端计算完装备、鱼饵和环境加成后触发。渔力显示也会发起查询，
 * 此时玩家可能尚未抛竿，钓竿和鱼饵均可能为空。
 */
public final class FishingPowerEvent extends PlayerEvent {
    private final ItemStack rod;
    private final ItemStack bait;
    private float power;

    public FishingPowerEvent(ServerPlayer player, ItemStack rod, ItemStack bait, float power) {
        super(player);
        this.rod = rod;
        this.bait = bait;
        this.power = power;
    }

    public ItemStack getRod() {return rod;}

    public ItemStack getBait() {return bait;}

    public float getPower() {return power;}

    /**
     * 设置本次查询的最终渔力，负值按零计算。
     */
    public void setPower(float power) {
        this.power = Math.max(0, power);
    }
}
