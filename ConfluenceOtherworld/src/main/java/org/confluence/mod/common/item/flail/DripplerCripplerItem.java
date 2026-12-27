package org.confluence.mod.common.item.flail;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.confluence.lib.common.LibAttributes;
import org.confluence.lib.common.component.ModRarity;
import org.confluence.mod.common.entity.flail.BaseFlailEntity;
import org.confluence.mod.common.entity.projectile.flail.DripplerCripplerProjectile;
import org.confluence.mod.common.init.entity.ModEntities;

/// 滴滴怪致残者。
///
/// 每次投出链球时，都会沿投出方向额外抛出一枚血肉弹幕。
public class DripplerCripplerItem extends BaseFlailItem {
    public DripplerCripplerItem(Parameters parameters, ModRarity rarity) {
        super(parameters, rarity);
    }

    @Override
    public void onFlailLaunch(Player owner, BaseFlailEntity flail) {
        if (owner.level().isClientSide) return;

        DripplerCripplerProjectile projectile = ModEntities.DRIPPLER_CRIPPLER_PROJECTILE.get().create(owner.level());
        if (projectile == null) return;
        Vec3 velocity = flail.getDeltaMovement();
        if (velocity.lengthSqr() < 1.0E-6) {
            velocity = owner.getViewVector(1.0F);
        }
        projectile.initialize(flail, owner, velocity.normalize().scale(parameters().throwSpeed()),
                parameters().damageFactor() * (float) owner.getAttributeValue(LibAttributes.getAttackDamage()) * 0.5F, 200);
        owner.level().addFreshEntity(projectile);
    }
}
