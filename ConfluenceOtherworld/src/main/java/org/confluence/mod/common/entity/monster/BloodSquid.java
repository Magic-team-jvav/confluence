package org.confluence.mod.common.entity.monster;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.confluence.mod.common.entity.projectile.CreatureShot;
import org.confluence.mod.common.init.entity.ModEntities;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;

/// 血乌贼从侧上方靠近目标，发射一枚血弹并反冲。
public final class BloodSquid extends CombatMonster {
    private static final RawAnimation ATTACK = RawAnimation.begin().thenPlay("attack");

    public BloodSquid(EntityType<? extends BloodSquid> type, Level level) {
        super(type, level, Movement.FLY);
        cooldown = 40;
    }

    @Override
    public boolean isNoGravity() {
        return true;
    }

    @Override
    protected boolean hasEntityContactAttack() {
        return true;
    }

    @Override
    protected void fight(LivingEntity target) {
        aimAt(target, 30, 30);
        Vec3 away = position().subtract(target.position()).multiply(1, 0, 1).normalize();
        flyTo(target.position().add(away.scale(5)).add(0, 4, 0), 0.35);
        if (!hasLineOfSight(target) || distanceToSqr(target) > 625) {
            cooldown = Math.max(cooldown, 17);
            return;
        }
        if (cooldown == 10) triggerAnim("attack", "attack");
        if (cooldown == 0 && isAimingAt(target)) {
            CreatureShot.shoot(ModEntities.BLOOD_SHOT.get(), this, target, 1.1);
            setDeltaMovement(getViewVector(1).scale(-0.52));
            cooldown = 40;
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!super.hurt(source, amount)) return false;
        if (cooldown > 10) cooldown = Math.max(10, cooldown - 3);
        return true;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        super.registerControllers(controllers);
        controllers.add(new AnimationController<>(this, "attack", 0, state -> PlayState.STOP).triggerableAnim("attack", ATTACK));
    }
}
