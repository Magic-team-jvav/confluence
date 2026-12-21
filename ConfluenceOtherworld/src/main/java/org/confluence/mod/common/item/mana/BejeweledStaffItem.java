package org.confluence.mod.common.item.mana;

import org.confluence.lib.common.component.ModRarity;
import org.confluence.mod.common.entity.projectile.mana.BaseManaStaffProjectileEntity;
import org.confluence.mod.common.entity.projectile.mana.BaseManaStaffProjectileEntity.Variant;

/**
 * 宝石法杖（6171）独立法杖实现。
 */
public class BejeweledStaffItem extends ManaStaffItem<BaseManaStaffProjectileEntity> {
    public BejeweledStaffItem(ModRarity rarity, float damage, int manaCost, float rawVelocity, int cooldown, double critChance) {
        super(rarity, player -> new BaseManaStaffProjectileEntity(player, Variant.DIAMOND), damage, manaCost, rawVelocity, cooldown, critChance);
    }
}
