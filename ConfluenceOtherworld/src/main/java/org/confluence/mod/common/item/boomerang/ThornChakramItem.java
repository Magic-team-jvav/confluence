package org.confluence.mod.common.item.boomerang;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import org.confluence.lib.ConfluenceMagicLib;
import org.confluence.lib.common.component.ModRarity;
import org.confluence.mod.common.entity.projectile.BoomerangProjectile;

public final class ThornChakramItem extends BoomerangItem {
    public ThornChakramItem(ModRarity rarity) {
        super(new Settings(12.0F, 1.55F, 2.0F, 10, 5, 1, 1, false, EntityDimensions.fixed(1.25F, 0.0625F),
                new Item.Properties().component(ConfluenceMagicLib.MOD_RARITY, rarity)));
    }

    @Override
    public boolean bouncesOffBlocks() {
        return true;
    }

    @Override
    public void onProjectileHit(BoomerangProjectile projectile, LivingEntity owner, LivingEntity target) {
        if (owner.getRandom().nextInt(target instanceof Player ? 5 : 2) == 0) {
            target.addEffect(new MobEffectInstance(MobEffects.POISON, 140), owner);
        }
    }
}
