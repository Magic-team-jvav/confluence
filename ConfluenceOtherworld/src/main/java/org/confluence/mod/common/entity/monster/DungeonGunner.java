package org.confluence.mod.common.entity.monster;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.confluence.mod.common.entity.projectile.DungeonShot;
import org.confluence.mod.common.init.entity.ModEntities;

public final class DungeonGunner extends CombatMonster {
    private final Weapon weapon;
    private int aimingTicks;

    public DungeonGunner(EntityType<? extends DungeonGunner> type, Level level, Weapon weapon) {
        super(type, level, Movement.NONE);
        this.weapon = weapon;
    }

    @Override
    protected boolean mustSeePlayerTarget() {
        return true;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean accepted = super.hurt(source, amount);
        if (accepted && !level().isClientSide && isAlive()) {
            resetAim();
            // 受击后先停顿半秒，再重新走完瞄准阶段。
            waitBeforeAiming(10);
        }
        return accepted;
    }

    @Override
    protected void stopCombat() {
        resetAim();
        super.stopCombat();
    }

    private void waitBeforeAiming(int ticks) {
        // CombatMonster 在本刻行为执行前已递减计时器。
        cooldown = ticks + 1;
    }

    private void resetAim() {
        aimingTicks = 0;
        setAggressive(false);
    }

    @Override
    protected void fight(LivingEntity target) {
        if (!onGround() || !hasLineOfSight(target) || distanceToSqr(target) > weapon.range * weapon.range) {
            approach(target, weapon.range);
            resetAim();
            return;
        }

        aimAt(target, 30, 30);
        if (!isAimingAt(target)) {
            getNavigation().stop();
            return;
        }
        var type = weapon == Weapon.COMMANDO ? ModEntities.DUNGEON_ROCKET : ModEntities.DUNGEON_BULLET;
        Vec3 muzzle = weapon.muzzle(this, type.get().getWidth() / 2);
        if (level().clip(new ClipContext(getEyePosition(), muzzle, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() != HitResult.Type.MISS) {
            getNavigation().moveTo(target, 1);
            resetAim();
            return;
        }
        getNavigation().stop();
        if (cooldown > 0) return;
        setAggressive(true);
        if (++aimingTicks < weapon.aimTime) return;
        Vec3 aim = target.getEyePosition();
        // 枪管贴墙时不能把射弹直接放到墙后，近身目标也不能从枪口后方被反向射击。
        if (aim.subtract(muzzle).dot(getViewVector(1)) <= 0) {
            if (isWithinMeleeAttackRange(target)) {
                swing(InteractionHand.MAIN_HAND);
                doHurtTarget(target);
                resetAim();
                waitBeforeAiming(20);
            }
            return;
        }
        for (int i = 0; i < weapon.pellets; i++) {
            DungeonShot shot = type.get().create(level());
            if (shot == null) return;
            shot.fire(this, muzzle, aim, (float) getAttributeValue(Attributes.ATTACK_DAMAGE), weapon.speed, weapon.spread);
            level().addFreshEntity(shot);
        }
        swing(InteractionHand.MAIN_HAND);
        playSound(weapon == Weapon.COMMANDO ? SoundEvents.FIREWORK_ROCKET_LAUNCH : SoundEvents.GENERIC_EXPLODE.value(), 0.75F, 1.8F);
        waitBeforeAiming(weapon.interval - weapon.aimTime);
        aimingTicks = 0;
    }

    /// 射程单位为格，瞄准时间和两轮射击间隔单位为游戏刻。
    public enum Weapon {
        SNIPER(48, 67, 1, 3.0F, 0.35F, new Vec3(5, 19, 20)),
        TACTICAL(22, 40, 4, 2.25F, 6.0F, new Vec3(5, 19, 16)),
        COMMANDO(30, 30, 1, 0.75F, 0.8F, new Vec3(6.5, 18, 8));

        private final int range;
        private final int aimTime;
        private final int interval;
        private final int pellets;
        private final float speed;
        private final float spread;
        private final Vec3 barrel;

        /// @param range    开始瞄准的最大距离，单位为格
        /// @param interval 连续两次开火之间的游戏刻数
        /// @param pellets  每次开火发出的射弹数量
        /// @param speed    射弹初速，单位为格每刻
        /// @param spread   原版射弹的散布参数
        /// @param barrel   模型枪口中心相对脚底的右偏、高度和前伸量，单位为像素
        Weapon(int range, int interval, int pellets, float speed, float spread, Vec3 barrel) {
            this.range = range;
            // 泰拉枪手在射击周期的中点开火。
            this.aimTime = interval / 2;
            this.interval = interval;
            this.pellets = pellets;
            this.speed = speed;
            this.spread = spread;
            this.barrel = barrel;
        }

        /// 武器绕模型右肩旋转，枪口沿枪管再向前移出半个弹径。
        private Vec3 muzzle(DungeonGunner gunner, float radius) {
            double scale = gunner.getScale() / 16.0;
            Vec3 right = Vec3.directionFromRotation(0, gunner.yBodyRot + 90);
            Vec3 shoulder = gunner.position().add(right.scale(5 * scale)).add(0, 22 * scale, 0);
            Vec3 lateral = Vec3.directionFromRotation(0, gunner.getYHeadRot() + 90);
            Vec3 up = Vec3.directionFromRotation(gunner.getXRot() - 90, gunner.getYHeadRot());
            return shoulder.add(lateral.scale((barrel.x - 5) * scale))
                    .add(up.scale((barrel.y - 22) * scale))
                    .add(gunner.getViewVector(1).scale(barrel.z * scale + radius));
        }
    }
}
