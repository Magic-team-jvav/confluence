package org.confluence.mod.api.event.ranged;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.living.LivingEvent;

/**
 * 汇流弓或连弩在服务端完成一次齐射后触发。至少一枚投射物成功加入世界才会发布。
 * 连射的每一轮分别结算，多重射击只结算一次。
 */
public final class ArrowVolleyEvent extends LivingEvent {
    private final ItemStack weapon;
    private final ItemStack ammo;

    public ArrowVolleyEvent(LivingEntity shooter, ItemStack weapon, ItemStack ammo) {
        super(shooter);
        this.weapon = weapon;
        this.ammo = ammo.copyWithCount(1);
    }

    /**
     * @return 扣除耐久前的武器副本，即使本次射击损坏了武器也能读取
     */
    public ItemStack getWeapon() {return weapon.copy();}

    /**
     * @return 本轮首枚成功发射的投射物所用的弹药样本
     */
    public ItemStack getAmmo() {return ammo.copy();}
}
