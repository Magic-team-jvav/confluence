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

/// 血浆哥布林鲨鱼用跳跃追赶目标，无法贴近时向上喷出一组血弹。
public final class HemogoblinShark extends CombatMonster {
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation JUMP = RawAnimation.begin().thenLoop("jump");
    private static final RawAnimation SWIM = RawAnimation.begin().thenLoop("swim");

    private int jumpDelay;
    private int volleyTicks;

    public HemogoblinShark(EntityType<? extends HemogoblinShark> type, Level level) {
        super(type, level, Movement.NONE);
        cooldown = 20;
    }

    @Override
    protected boolean hasEntityContactAttack() {
        return true;
    }

    @Override
    protected void fight(LivingEntity target) {
        aimAt(target, 30, 30);
        Vec3 direction = target.position().subtract(position()).multiply(1, 0, 1).normalize();
        if (cooldown == 0 && hasLineOfSight(target) && isAimingAt(target) && (onGround() || isInWater())) {
            volleyTicks = 20;
            cooldown = 70;
        }
        if (volleyTicks > 0) {
            getNavigation().stop();
            // 喷吐动画在第 3 刻张口，第 13 刻收口，对齐剩余 14 到 4 刻的六发血弹。
            if (volleyTicks == 17) triggerAnim("movement", "spit");
            if (volleyTicks <= 14 && volleyTicks >= 4 && volleyTicks % 2 == 0 && hasLineOfSight(target) && isAimingAt(target)) {
                Vec3 aim = target.getEyePosition().subtract(getEyePosition()).normalize().offsetRandom(random, 0.15F);
                CreatureShot.launch(ModEntities.BLOOD_SHOT.get(), this, target, getEyePosition(), aim.scale(1.1));
            }
            volleyTicks--;
            return;
        }
        if (isInWater()) {
            Vec3 toward = target.getEyePosition().subtract(getEyePosition()).normalize();
            setDeltaMovement(getDeltaMovement().lerp(toward.scale(0.64), 0.3));
        } else if (--jumpDelay <= 0 && onGround() && distanceToSqr(target) > 4) {
            setDeltaMovement(direction.scale(0.56).add(0, target.getY() > getY() + 2 ? 0.94 : 0.55, 0));
            jumpDelay = 20;
        } else if (onGround()) approach(target, 1);
    }

    @Override
    protected void stopCombat() {
        super.stopCombat();
        volleyTicks = 0;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "movement", 0, state -> {
            if (isInWater()) return state.setAndContinue(SWIM);
            if (!onGround()) return state.setAndContinue(JUMP);
            return state.isMoving() ? state.setAndContinue(WALK) : PlayState.STOP;
        }).triggerableAnim("spit", RawAnimation.begin().thenPlay("spit")));
    }
}
