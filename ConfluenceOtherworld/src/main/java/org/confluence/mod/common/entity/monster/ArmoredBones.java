package org.confluence.mod.common.entity.monster;

import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.level.Level;
import org.confluence.lib.util.LibUtils;
import org.confluence.mod.common.entity.flail.SkeletonFlailEntity;
import org.confluence.mod.common.init.ModEffects;
import org.confluence.mod.common.init.entity.ModEntities;
import org.jetbrains.annotations.Nullable;

public final class ArmoredBones extends BaseWarriorMonster {
    private final Armor armor;
    private SkeletonFlailEntity flail;
    public static final int RAISE_TICKS = 5;
    private int armLift;
    private int previousArmLift;

    public @Nullable SkeletonFlailEntity activeFlail() {
        return flail;
    }

    public boolean carriesFlail() {
        return armor == Armor.RUSTY_FLAIL;
    }

    /// 手臂骨骼和链条起点以同一肩关节为轴，起手和回收期间同步抬落。
    public float flailArmAngle(float partialTick) {
        float progress = Mth.lerp(partialTick, previousArmLift, armLift) / RAISE_TICKS;
        return Mth.lerp(progress, Mth.PI / 6, Mth.HALF_PI);
    }

    @Override
    public void tick() {
        super.tick();
        if (!carriesFlail() || !isAlive()) return;
        previousArmLift = armLift;
        armLift = Mth.clamp(armLift + (isAggressive() ? 1 : -1), 0, RAISE_TICKS);
        if (level().isClientSide || flail != null && !flail.isRemoved()) return;
        var weapon = ModEntities.SKELETON_FLAIL.get().create(level());
        if (weapon == null) return;
        weapon.equip(this);
        if (level().addFreshEntity(weapon)) flail = weapon;
    }

    @Override
    protected MeleeAttackGoal createMeleeGoal(double speed) {
        return armor == Armor.RUSTY_FLAIL ? new FlailGoal(speed) : super.createMeleeGoal(speed);
    }


    public ArmoredBones(EntityType<? extends ArmoredBones> type, Level level, Armor armor) {
        super(type, level, 0, LandAnimationProfile.NONE, LandSoundProfile.ROUTINE, 1, true, DoorBehavior.OPEN);
        this.armor = armor;
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        if (!super.doHurtTarget(target)) return false;
        if (!(target instanceof LivingEntity victim) || level().isClientSide) return true;
        int duration = LibUtils.isMaster(level()) ? 500 : LibUtils.isAtLeastExpert(level()) ? 400 : 200;
        switch (armor) {
            case RUSTY, RUSTY_FLAIL -> {
                // 流血与缓慢互斥，只有流血未触发时才进行第二次判定。
                if (random.nextInt(3) == 0) {
                    victim.addEffect(new MobEffectInstance(ModEffects.BLEEDING.get(), duration * 2), this);
                } else if (random.nextInt(3) == 0) {
                    victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, duration / 2), this);
                }
            }
            case BLUE -> {
                if (random.nextBoolean())
                    victim.addEffect(new MobEffectInstance(ModEffects.BROKEN_ARMOR.get(), duration), this);
            }
            case HELL -> victim.igniteForTicks(duration);
        }
        return true;
    }

    /// 进入链长范围后原地旋转蓄力，链锤回到手中前不能开始下一轮。
    private final class FlailGoal extends MeleeAttackGoal {
        private final double speed;

        private FlailGoal(double speed) {
            super(ArmoredBones.this, speed, true);
            this.speed = speed;
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            return target != null && target.isAlive() && canAttack(target);
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public void start() {
            getNavigation().stop();
        }

        @Override
        public void stop() {
            if (flail != null && flail.getPhase() != SkeletonFlailEntity.PHASE_HELD)
                flail.forceRetract();
            getNavigation().stop();
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (target == null) return;
            if (flail == null || flail.isRemoved()) return;
            if (distanceTo(target) > SkeletonFlailEntity.reach() || !hasLineOfSight(target)) {
                if (flail.getPhase() == SkeletonFlailEntity.PHASE_SPIN) flail.forceRetract();
                getLookControl().setLookAt(target);
                getNavigation().moveTo(target, speed);
                return;
            }
            getNavigation().stop();
            aimAt(target, 30, 30);
            if (flail.readyToSpin() && isAimingAt(target)) {
                flail.beginSpin();
                setAggressive(true);
            } else if (flail.getPhase() == SkeletonFlailEntity.PHASE_SPIN && flail.spinAngle >= Math.PI * 4 && isAimingAt(target)) {
                swing(InteractionHand.MAIN_HAND);
                flail.throwAt(target);
            }
        }
    }

    public enum Armor {
        RUSTY, RUSTY_FLAIL, BLUE, HELL
    }
}
