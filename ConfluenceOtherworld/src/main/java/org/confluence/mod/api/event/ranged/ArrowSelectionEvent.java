package org.confluence.mod.api.event.ranged;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * 汇流查完额外物品栏后、判定是否节省弹药前触发。查询可能重复发生，
 * 成功发射后才应执行的操作请监听 {@link ArrowVolleyEvent}。
 */
public final class ArrowSelectionEvent extends PlayerEvent {
    private final ItemStack weapon;
    private ItemStack ammo;

    public ArrowSelectionEvent(Player player, ItemStack weapon, ItemStack ammo) {
        super(player);
        this.weapon = weapon;
        this.ammo = ammo;
    }

    public ItemStack getWeapon() {return weapon;}

    public ItemStack getAmmo() {return ammo;}

    /**
     * @param ammo 本次查询返回的弹药。传入的堆叠可能在发射或装填时被扣减。
     */
    public void setAmmo(ItemStack ammo) {this.ammo = ammo;}
}
