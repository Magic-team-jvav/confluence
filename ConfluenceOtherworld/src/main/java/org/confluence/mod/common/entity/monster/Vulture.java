package org.confluence.mod.common.entity.monster;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.confluence.mod.common.init.ModSoundEvents;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;

public final class Vulture extends CombatMonster {
    /// 栖息时只在近处警戒，惊飞后沿用正常索敌范围。
    private static final double ALERT_RANGE = 6.25;
    private static final RawAnimation PERCH = RawAnimation.begin().thenLoop("misc.idle");
    private static final RawAnimation FLY = RawAnimation.begin().thenLoop("move.fly");
    private static final RawAnimation DIVE = RawAnimation.begin().thenLoop("fly-down");

    public Vulture(EntityType<? extends Vulture> type, Level level) {
        super(type, level);
    }

    @Override
    protected boolean canTargetPlayer(LivingEntity target) {
        return isNoGravity() || getHealth() < getMaxHealth() || getBoundingBox().inflate(ALERT_RANGE).intersects(target.getBoundingBox());
    }

    @Override
    protected boolean hasEntityContactAttack() {
        return true;
    }

    @Override
    protected void idle() {
        super.idle();
        setNoGravity(false);
    }

    @Override
    protected boolean canWander() {
        return false;
    }

    @Override
    protected void fight(LivingEntity target) {
        Vec3 speed = getDeltaMovement();
        if (!isNoGravity()) {
            setNoGravity(true);
            setDeltaMovement(speed.x, 0.62, speed.z);
            return;
        }
        Vec3 delta = target.position().subtract(position());
        double distance = delta.horizontalDistance();
        Vec3 heading = delta.multiply(1, 0, 1).normalize();
        Vec3 horizontal = speed.multiply(1, 0, 1);
        if (horizontalCollision) horizontal = heading.scale(-0.3);
        horizontal = horizontal.add(heading.scale(0.065));
        if (horizontal.lengthSqr() > 0.36) horizontal = horizontal.normalize().scale(0.6);

        // 远处向目标上方爬升，进入俯冲范围后保留惯性，越过目标再回转。
        double height = target.getY(0.5) + (distance > 3.125 ? 6.25 : 0);
        double vertical = speed.y + Math.signum(height - getY(0.5)) * 0.035;
        if (verticalCollision) vertical = onGround() ? 0.28 : -0.22;
        if (isInWater()) vertical = 0.65;
        setDeltaMovement(horizontal.add(0, net.minecraft.util.Mth.clamp(vertical, -0.6, 0.65), 0));
        faceCombatMovement(25, 15);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "flight", 3, state -> {
            if (!isNoGravity() && onGround()) return state.setAndContinue(PERCH);
            return state.setAndContinue(getDeltaMovement().y < -0.08 ? DIVE : FLY);
        }));
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSoundEvents.VULTURE_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSoundEvents.VULTURE_DEATH.get();
    }
}
