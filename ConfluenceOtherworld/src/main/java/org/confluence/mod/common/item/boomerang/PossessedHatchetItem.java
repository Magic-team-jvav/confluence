package org.confluence.mod.common.item.boomerang;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import org.confluence.lib.ConfluenceMagicLib;
import org.confluence.lib.common.component.ModRarity;
import org.confluence.mod.common.entity.projectile.BoomerangProjectile;
import org.confluence.mod.common.init.ModEffects;

/// 疯狂飞斧：高穿透，命中时施加与泰拉「出血」对应的流血效果。
public final class PossessedHatchetItem extends LogBreakingBoomerangItem {
    public PossessedHatchetItem(ModRarity rarity) {
        super(new Settings(33.5F, 1.71F, 1.71F, 11, 5, 1, 10, false,
                new Item.Properties().component(ConfluenceMagicLib.MOD_RARITY, rarity)));
    }

    @Override
    public void onProjectileHit(BoomerangProjectile projectile, LivingEntity owner, LivingEntity target) {
        int seconds = 2 + owner.getRandom().nextInt(3);
        target.addEffect(new MobEffectInstance(ModEffects.BLEEDING.get(), seconds * 20), owner);
    }
}
