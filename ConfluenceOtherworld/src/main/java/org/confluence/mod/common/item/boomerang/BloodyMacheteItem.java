package org.confluence.mod.common.item.boomerang;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import org.confluence.lib.ConfluenceMagicLib;
import org.confluence.lib.common.component.ModRarity;
import org.confluence.mod.common.entity.projectile.BoomerangProjectile;
import org.confluence.mod.common.init.ModEffects;

/// 血腥砍刀：命中时施加与泰拉「流血」对应的效果。
public final class BloodyMacheteItem extends BoomerangItem {
    public BloodyMacheteItem(ModRarity rarity) {
        super(new Settings(8.0F, 1.87F, 1.87F, 12, 10, 1, 1, false,
                new Item.Properties().component(ConfluenceMagicLib.MOD_RARITY, rarity)));
    }

    @Override
    public void onProjectileHit(BoomerangProjectile projectile, LivingEntity owner, LivingEntity target) {
        int seconds = 3 + owner.getRandom().nextInt(3);
        target.addEffect(new MobEffectInstance(ModEffects.BLEEDING.get(), seconds * 20), owner);
    }
}
