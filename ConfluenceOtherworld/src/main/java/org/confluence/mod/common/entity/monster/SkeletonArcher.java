package org.confluence.mod.common.entity.monster;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.confluence.mod.common.init.ModSoundEvents;
import org.confluence.mod.common.init.entity.ModEntities;

public final class SkeletonArcher extends CombatMonster {
    public enum AttackType {
        /// 烈焰箭的直接命中伤害，不含后续燃烧。
        FLAMING_ARROW
    }

    private static final double RANGE_SQUARED_LIMIT = 43.75 * 43.75;
    /// 以三分之一刻计时。首次拉弓 35 个单位，随后每 70 个单位射击。
    private int drawFrames;
    private int recoveryFrames;
    private boolean drawing;

    public SkeletonArcher(EntityType<? extends SkeletonArcher> type, Level level) {
        super(type, level);
        equipWeapon(Items.BOW);
    }

    private void cancelDraw() {
        drawing = false;
        lowerWeapon();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!super.hurt(source, amount)) return false;
        cancelDraw();
        recoveryFrames = 30;
        return true;
    }

    @Override
    protected void stopCombat() {
        super.stopCombat();
        cancelDraw();
    }

    @Override
    protected void idle() {
        super.idle();
        recoveryFrames = Math.max(0, recoveryFrames - 3);
    }

    @Override
    protected void fight(LivingEntity target) {
        if (recoveryFrames > 0) recoveryFrames -= 3;
        if (!onGround() || distanceToSqr(target) > RANGE_SQUARED_LIMIT || !hasLineOfSight(target)) {
            cancelDraw();
            approach(target, 0);
            return;
        }
        getNavigation().stop();
        aimAt(target, 30, 30);
        if (recoveryFrames > 0) return;
        if (!drawing) {
            lowerWeapon();
            drawing = true;
            drawFrames = Math.max(drawFrames, 35);
        }
        // 每轮最后 35 个计时单位拉弓，松弦与生成烈焰箭在同一刻完成。
        if (drawFrames <= 35 && !isUsingItem()) {
            setAggressive(true);
            startUsingItem(InteractionHand.MAIN_HAND);
        }
        if (drawFrames > 0) drawFrames -= 3;
        if (drawFrames > 0 || !isAimingAt(target)) return;
        lowerWeapon();
        drawFrames += 70;
        Vec3 origin = getEyePosition();
        Vec3 offset = target.getBoundingBox().getCenter().subtract(origin);
        double speed = 2.05;
        double flightTicks = offset.length() / speed;
        Vec3 velocity = offset.add(0, 0.0125 * flightTicks * (flightTicks + 1), 0).normalize().scale(speed);
        var arrow = ModEntities.PIRATE_FLAMING_ARROW.get().create(level());
        if (arrow == null) return;
        arrow.configure(this, origin, velocity, specialAttackDamage(AttackType.FLAMING_ARROW), 100);
        level().addFreshEntity(arrow);
        playSound(SoundEvents.SKELETON_SHOOT, 1, 1);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSoundEvents.TR_SKELETON_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSoundEvents.TR_ZOMBIE_DEATH.get();
    }
}
