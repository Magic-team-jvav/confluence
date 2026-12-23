package org.confluence.mod.common.item.boomerang;

import net.minecraft.world.item.Item;
import org.confluence.lib.ConfluenceMagicLib;
import org.confluence.lib.common.component.ModRarity;
import org.confluence.mod.common.entity.projectile.BoomerangProjectile;

/// 中士联盾命中后弹向下一个可见敌人，每次投掷最多命中 5 个不同目标。
public final class SergeantUnitedShieldItem extends BoomerangItem {
    public SergeantUnitedShieldItem(ModRarity rarity) {
        super(new Settings(40F, 1.6F, 1.6F, 14, 1, 5, false,
                new Item.Properties().component(ConfluenceMagicLib.MOD_RARITY, rarity)));
    }

    @Override
    public boolean seeksEnemies() {
        return true;
    }

    @Override
    public boolean sharesHitLimit() {
        return true;
    }

    @Override
    public void afterHit(BoomerangProjectile projectile, int remainingHits) {
        projectile.scaleDamage(0.8F);
        if (projectile.isReturning()) return;
        if (remainingHits <= 0 || !projectile.redirectToNextEnemy()) projectile.startReturning();
    }

    @Override
    public boolean bouncesOffBlocks() {
        return true;
    }
}
