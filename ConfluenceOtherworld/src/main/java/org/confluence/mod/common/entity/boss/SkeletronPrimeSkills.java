package org.confluence.mod.common.entity.boss;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.confluence.mod.common.entity.projectile.PrimeVortexProjectile;
import org.confluence.mod.common.entity.projectile.PrimeVortexProjectile.Kind;
import org.jetbrains.annotations.Nullable;

/// 本体协调黑洞手、圆锯和其余两臂，从抬手、发射、下劈到收招。
final class SkeletronPrimeSkills {
    /// 奇点斩从收招或中断开始冷却，单位为刻。
    private static final int COOLDOWN = 120;
    /// 黑洞离手后给弹体留出几刻飞行时间，再释放圆锯下劈。
    private static final int RELEASE_LEAD_TICKS = 3;

    private final SkeletronPrime boss;
    private int cooldown = COOLDOWN;
    private int elapsed;
    private LivingEntity castTarget;
    private Vec3 raisedHand;
    private Vec3 previousBlade;
    private Vec3 previousVortex;
    private PrimeVortexProjectile vortex;

    SkeletronPrimeSkills(SkeletronPrime boss) {
        this.boss = boss;
    }

    boolean waitingForVortex() {
        return vortex != null && (vortex.kind() == Kind.COLLAPSING_SINGULARITY || vortex.kind() == Kind.SPLIT_SINGULARITY);
    }

    void tick(@Nullable LivingEntity target) {
        if (target == null || !target.isAlive() || boss.isParalyzed()) {
            if (isCasting()) finish();
            return;
        }
        if (vortex != null && vortex.isRemoved()) {
            finish();
            return;
        }
        if (isCasting()) {
            if (!castTarget.isAlive() || castTarget.level() != boss.level() || !boss.canAttack(castTarget)) {
                finish();
                return;
            }
            target = castTarget;
        } else {
            if (cooldown > 0) {
                cooldown--;
                return;
            }
            if (!boss.canStartSingularity(target) || !available())
                return;
            Vec3 front = Vec3.directionFromRotation(0, boss.yBodyRot);
            Vec3 toward = target.position().subtract(boss.position()).multiply(1, 0, 1).normalize();
            // 抬手时锁定整个招式的朝向，等本体转过来再起手。
            if (toward.lengthSqr() > 0 && front.dot(toward) < 0.85) return;
            boss.getArm(SkeletronPrimeArm.SAW).cancelSawStroke();
            this.elapsed = 0;
            this.castTarget = target;
            Vec3 side = boss.getArm(SkeletronPrimeArm.VICE).formationSide(boss.yBodyRot);
            this.raisedHand = boss.getBoundingBox().getCenter().add(front.scale(5)).add(side.scale(5)).add(0, 2, 0);
            boss.beginVortexSkill();
            this.vortex = PrimeVortexProjectile.form(boss, Kind.SINGULARITY, target);
        }
        if (vortex == null || !available()) {
            finish();
            return;
        }
        SkeletronPrimeArm saw = boss.getArm(SkeletronPrimeArm.SAW);
        if (elapsed == boss.singularitySettings().castTicks() + RELEASE_LEAD_TICKS - SkeletronPrimeArm.CHOP_WINDUP_TICKS) {
            Vec3 direction = target.getBoundingBox().getCenter().subtract(raisedHand).normalize();
            saw.prepareChop(boss, raisedHand.add(direction.scale(boss.singularitySettings().launchSpeed() * 2)));
        }
        if (elapsed == boss.singularitySettings().castTicks()) vortex.launch(boss);
        if (elapsed >= boss.singularitySettings().castTicks() && vortex.kind() == Kind.SINGULARITY)
            tickChop(saw);
        elapsed++;
    }

    private void tickChop(SkeletronPrimeArm saw) {
        int release = boss.singularitySettings().castTicks() + RELEASE_LEAD_TICKS;
        if (elapsed < release) return;
        Vec3 blade = saw.skillWeaponPosition(boss);
        Vec3 hole = vortex.position();
        if (elapsed == release) {
            this.previousBlade = blade;
            this.previousVortex = hole;
            saw.releaseSawChop(boss, vortex.predictSingularityPosition(SkeletronPrimeArm.CHOP_SWING_TICKS / 2));
            return;
        }

        Vec3 start = previousBlade.subtract(previousVortex);
        Vec3 end = blade.subtract(hole);
        Vec3 relativeMotion = end.subtract(start);
        double fraction = relativeMotion.lengthSqr() < 1e-8 ? 0 :
                Mth.clamp(-start.dot(relativeMotion) / relativeMotion.lengthSqr(), 0, 1);
        // 在黑洞的参考系内找两刻之间离球心最近的一点，避免快速下劈漏判。
        float coreRadius = vortex.coreRadius();
        if (saw.isSawStriking() && blade.y < previousBlade.y
                && start.add(relativeMotion.scale(fraction)).lengthSqr() <= coreRadius * coreRadius) {
            vortex.split();
        } else if (elapsed > release + SkeletronPrimeArm.CHOP_SWING_TICKS + 1) {
            finish();
        }
        this.previousBlade = blade;
        this.previousVortex = hole;
    }

    Vec3 formationOffset(int role) {
        if (!isCasting() || role == SkeletronPrimeArm.SAW || role == SkeletronPrimeArm.VICE)
            return Vec3.ZERO;
        // 另一侧两臂随施法节拍向外撑开，给同侧的发射和挥击留出空间。
        double brace = Math.min(1.0, elapsed / 12.0);
        if (vortex != null && vortex.kind() == Kind.SPLIT_SINGULARITY) {
            brace *= Math.max(0, 1 - (vortex.collapseAge(0) - PrimeVortexProjectile.COLLAPSE_TICKS) / PrimeVortexProjectile.SHOCKWAVE_TICKS);
        }
        SkeletronPrimeArm arm = boss.getArm(role);
        return arm == null ? Vec3.ZERO : arm.formationSide(boss.yBodyRot).scale(brace * boss.getScale());
    }

    private boolean available() {
        SkeletronPrimeArm saw = boss.getArm(SkeletronPrimeArm.SAW);
        SkeletronPrimeArm vice = boss.getArm(SkeletronPrimeArm.VICE);
        return saw != null && saw.isAlive() && vice != null && vice.isAlive();
    }

    @Nullable Vec3 armTarget(int index) {
        if (!isCasting() || index != SkeletronPrimeArm.VICE || elapsed > boss.singularitySettings().castTicks() + RELEASE_LEAD_TICKS)
            return null;
        return raisedHand;
    }

    boolean isCasting() {return castTarget != null;}

    @Nullable LivingEntity targetForArms() {return castTarget;}

    @Nullable Vec3 vortexLookPosition() {
        return vortex == null || vortex.isRemoved() || elapsed <= boss.singularitySettings().windupTicks() ? null : vortex.position();
    }

    private void finish() {
        if (vortex != null && !vortex.isRemoved()) vortex.discard();
        this.vortex = null;
        SkeletronPrimeArm saw = boss.getArm(SkeletronPrimeArm.SAW);
        if (saw != null) saw.cancelSawStroke();
        boss.setSingularitySequence(false);
        this.castTarget = null;
        this.raisedHand = null;
        this.previousBlade = null;
        this.previousVortex = null;
        this.cooldown = COOLDOWN;
    }
}
