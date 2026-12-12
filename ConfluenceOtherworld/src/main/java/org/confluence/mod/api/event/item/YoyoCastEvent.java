package org.confluence.mod.api.event.item;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import org.confluence.mod.common.item.yoyo.YoyoEquipment;

/**
 * 服务端生成主悠悠球前触发。装备效果和旋转时长只影响本次抛出。取消后需重新按下使用键。
 */
public final class YoyoCastEvent extends PlayerEvent implements ICancellableEvent {
    private final ItemStack stack;
    private final YoyoEquipment equipment;
    private int lifetimeTicks;

    public YoyoCastEvent(ServerPlayer player, ItemStack stack, YoyoEquipment equipment, int lifetimeTicks) {
        super(player);
        this.stack = stack;
        this.equipment = equipment;
        this.lifetimeTicks = lifetimeTicks;
    }

    public ItemStack getStack() {
        return stack;
    }

    public YoyoEquipment getEquipment() {
        return equipment;
    }

    public int getLifetimeTicks() {
        return lifetimeTicks;
    }

    /**
     * @param lifetimeTicks 计入装备加成后的旋转时长，单位为刻，零表示不限时
     */
    public void setLifetimeTicks(int lifetimeTicks) {
        this.lifetimeTicks = Math.max(0, lifetimeTicks);
    }
}
