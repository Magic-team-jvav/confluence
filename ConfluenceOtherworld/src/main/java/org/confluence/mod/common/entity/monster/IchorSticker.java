package org.confluence.mod.common.entity.monster;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.confluence.mod.common.entity.projectile.MonsterStreamProjectile;
import org.confluence.mod.common.init.entity.ModEntities;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;

public final class IchorSticker extends CrimsonHoverMonster {
    public enum AttackType {
        /// 喷射灵液的直接伤害。
        GOLDEN_SHOWER
    }

    /// 喷射计时以刻为单位，受击后额外延迟 15 刻。
    private int sprayTicks;

    public IchorSticker(EntityType<? extends IchorSticker> type, Level level) {
        super(type, level);
    }

    @Override
    protected int hoverHeight(LivingEntity target) {
        return target.getY(0.5) > getY(0.5) ? 12 : 6;
    }

    /// 水平距离保持在 7 至 11 格，给灵液留出抛射空间。
    @Override
    protected Vec3 hoverDirection(LivingEntity target) {
        Vec3 delta = target.position().subtract(position()).multiply(1, 0, 1);
        double distance = delta.horizontalDistance();
        if (distance < 1.0E-4) return Vec3.directionFromRotation(0, getYRot()).reverse();
        if (distance < 7) return delta.normalize().reverse();
        if (distance > 11 || !hasLineOfSight(target)) return delta.normalize();
        return Vec3.ZERO;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!super.hurt(source, amount)) return false;
        sprayTicks = -15;
        return true;
    }

    @Override
    protected void attackWhileHovering(LivingEntity target) {
        if (++sprayTicks < 20 || sprayTicks * 3 < 60 + random.nextInt(60)) return;
        if (target.position().subtract(position()).horizontalDistanceSqr() < 16 || !hasLineOfSight(target))
            return;
        var shot = ModEntities.HOSTILE_ICHOR_STREAM.get().create(level());
        if (shot == null) return;
        sprayTicks = 0;
        Vec3 origin = position().add(0, getBbHeight() * 0.3, 0);
        Vec3 offset = target.getBoundingBox().getCenter().subtract(origin);
        Vec3 velocity = MonsterStreamProjectile.ichorVelocity(offset);
        shot.configure(this, origin, velocity, specialAttackDamage(AttackType.GOLDEN_SHOWER), 55);
        level().addFreshEntity(shot);
        triggerAnim("spray", "attack");
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        RawAnimation hover = RawAnimation.begin().thenLoop("misc.idle");
        controllers.add(new AnimationController<>(this, "hover", 0, state -> state.setAndContinue(hover)));
        controllers.add(new AnimationController<>(this, "spray", 0, state -> PlayState.STOP)
                .triggerableAnim("attack", RawAnimation.begin().thenPlay("attack")));
    }
}
