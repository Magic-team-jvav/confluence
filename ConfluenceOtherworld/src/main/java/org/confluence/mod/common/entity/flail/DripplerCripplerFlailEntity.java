package org.confluence.mod.common.entity.flail;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.confluence.lib.common.LibAttributes;
import org.confluence.mod.common.entity.projectile.flail.DripplerCripplerProjectile;
import org.confluence.mod.common.init.entity.ModEntities;

/// 滴滴怪致残者链锤实体。
public final class DripplerCripplerFlailEntity extends BaseFlailEntity {
    public DripplerCripplerFlailEntity(EntityType<? extends DripplerCripplerFlailEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public boolean usesSpriteHead() {
        return true;
    }

    @Override
    protected void onThrowFinished(Player player, boolean dropped) {
        DripplerCripplerProjectile projectile = ModEntities.DRIPPLER_CRIPPLER_PROJECTILE.get().create(level());
        if (projectile == null) {
            return;
        }
        // 泰拉先将球头减速，再以减速后速度的 1.3 倍抛出刺球。
        Vec3 velocity = getDeltaMovement().scale((dropped ? 0.2 : 0.3) * 1.3);
        float damage = (float) player.getAttributeValue(LibAttributes.getAttackDamage()) * 0.5F;
        projectile.initialize(this, player, velocity, damage, 200);
        projectile.setPos(getBoundingBox().getCenter());
        level().addFreshEntity(projectile);
    }
}
