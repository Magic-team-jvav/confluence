package org.confluence.mod.common.entity.projectile.mana;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.confluence.lib.common.LibDamageTypes;
import org.confluence.lib.util.LibEntityUtils.TargetPolicy;
import org.confluence.lib.util.LibEntityUtils.WeaponTargeting;
import org.confluence.lib.util.LibMathUtils;
import org.confluence.mod.api.ITrackType;
import org.confluence.mod.common.init.entity.ModEntities;
import org.confluence.mod.util.track.variant.BasisTrack;
import org.confluence.mod.util.track.variant.SimpleTrack;
import org.confluence.terra_curio.common.entity.BeeProjectile;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

public class BeeGunBullet extends BeeProjectile {
    private static final WeaponTargeting TARGETING = new WeaponTargeting(TargetPolicy.ENEMY_ONLY);
    private ITrackType trackType = new BasisTrack(90, 0.3);

    public BeeGunBullet(Level level, @Nullable LivingEntity owner, boolean isGiant) {
        super(ModEntities.BEE_GUN_BULLET.get(), level, owner, isGiant);
    }

    public BeeGunBullet(EntityType<? extends BeeProjectile> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    protected boolean canHitEntity(Entity candidate) {
        // 蜜蜂只碰撞可追踪的敌怪，避免飞过友方时造成伤害或击退。
        return canAcquireTarget(candidate);
    }

    @Override
    protected void trackTarget() {
        Entity target = TARGETING.angleHitTarget(
                position(), position().add(getDeltaMovement().normalize()), level(), getOwner(), getOwner(), 10, 180, this::canHitEntity
        );
        if (target == null) {
            setDeltaMovement(getDeltaMovement().normalize().scale(isGiant() ? 0.5 : 0.25));
        } else {
            Vec3 motion = getDeltaMovement();
            Vec3 dir = target.getBoundingBox().getCenter().subtract(position());
            double angle = LibMathUtils.angleBetween(motion, dir);
            if (angle < 90 && !(trackType instanceof SimpleTrack)) {
                this.trackType = new SimpleTrack(90, 0.5, isGiant() ? 0.5 : 0.25, Optional.of(0.5), 0.5);
            }
            setDeltaMovement(trackType.calDeltaMovement(getDeltaMovement(), dir, angle));
        }
    }

    @Override
    protected DamageSource getDamageSource() {
        return LibDamageTypes.of(level(), LibDamageTypes.MAGICAL_PROJECTILE, this, getOwner());
    }
}
