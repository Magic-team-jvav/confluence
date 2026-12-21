package org.confluence.mod.common.entity.monster;

import net.minecraft.core.Direction;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.confluence.mod.common.init.entity.MonsterEntities;

public final class RaidIllager extends CombatMonster {
    /// 回旋期间免疫普通伤害，每 10 刻进行一次周身攻击。
    private int spinTicks;
    /// 皇家护卫抡锤前锁定方向，前摇结束后只命中身前的目标。
    private int hammerTicks;
    private Vec3 hammerDirection = Vec3.ZERO;

    public RaidIllager(EntityType<? extends RaidIllager> type, Level level) {
        super(type, level);
        equipWeapon(getType() == MonsterEntities.ROYAL_GUARD.get() ? org.confluence.mod.common.init.item.HammerItems.IRON_HAMMER.get() : Items.IRON_AXE);
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return super.isInvulnerableTo(source) || spinTicks > 0 && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    @Override
    public boolean hurt(DamageSource source, float damage) {
        if (getType() == MonsterEntities.ROYAL_GUARD.get() && !source.is(DamageTypeTags.BYPASSES_RESISTANCE))
            damage *= 0.65F;
        return super.hurt(source, damage);
    }

    @Override
    protected void stopCombat() {
        super.stopCombat();
        spinTicks = 0;
        hammerTicks = 0;
    }

    @Override
    protected void fight(LivingEntity target) {
        if (getType() == MonsterEntities.ROYAL_GUARD.get()) {
            hammer(target);
            return;
        }
        boolean diamond = getType() == MonsterEntities.VINDICATOR_DIAMOND.get();
        if (diamond || getType() == MonsterEntities.VINDICATOR_GOLDEN.get()) {
            if (cooldown == 0 && isWithinMeleeAttackRange(target) && hasLineOfSight(target) && random.nextFloat() < (diamond ? 0.65F : 0.45F)) {
                spinTicks = 30;
                cooldown = 60;
            }
            if (spinTicks > 0) {
                getNavigation().stop();
                faceCombatDirection(Vec3.directionFromRotation(0, getYRot() + 48), 180, 0);
                setDeltaMovement(target.position().subtract(position()).normalize().scale(0.4).with(Direction.Axis.Y, getDeltaMovement().y));
                if (--spinTicks % 10 == 0) sweep(false);
                return;
            }
        }
        melee(target);
    }

    private void hammer(LivingEntity target) {
        if (hammerTicks > 0) {
            faceCombatDirection(hammerDirection, 180, 0);
            if (--hammerTicks == 0) {
                sweep(true);
                cooldown = 30;
            }
            return;
        }
        approach(target, 2);
        if (cooldown == 0 && distanceToSqr(target) < 9 && hasLineOfSight(target)) {
            getNavigation().stop();
            hammerDirection = target.position().subtract(position()).with(Direction.Axis.Y, 0).normalize();
            hammerTicks = 10;
        }
    }

    private void sweep(boolean frontal) {
        swing(getUsedItemHand());
        for (LivingEntity victim : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(3, 1, 3), this::canContactAttack)) {
            if (frontal && hammerDirection.dot(victim.position().subtract(position())) < 0)
                continue;
            if (hasLineOfSight(victim)) doHurtTarget(victim);
        }
    }
}
