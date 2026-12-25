package org.confluence.mod.common.entity.monster;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.confluence.mod.common.entity.projectile.CreatureShot;
import org.confluence.mod.common.init.entity.ModEntities;
import org.confluence.mod.common.init.entity.MonsterEntities;
import org.mesdag.portlib.wrapper.world.entity.projectile.PortProjectileDeflection;

/// 恐惧鹦鹉螺在侧移后轮换齐射、环绕冲锋和召唤，时间按每秒 20 刻换算。
public final class Dreadnautilus extends CombatMonster {
    private enum Phase {POSITION, VOLLEY, CHARGE, SUMMON}

    private Phase phase = Phase.POSITION;
    private int elapsed;
    private int sequence;
    private Vec3 charge = Vec3.ZERO;

    public Dreadnautilus(EntityType<? extends Dreadnautilus> type, Level level) {
        super(type, level, Movement.NONE);
        noPhysics = true;
    }

    @Override
    protected boolean canSensePlayersThroughBlocks() {
        return true;
    }

    @Override
    protected boolean hasEntityContactAttack() {
        return true;
    }

    @Override
    public boolean isNoGravity() {
        return true;
    }

    @Override
    protected void stopCombat() {
        super.stopCombat();
        enter(Phase.POSITION);
        setDeltaMovement(Vec3.ZERO);
    }

    /// 环绕冲锋的蓄力期间，外壳反射迎面射来的弹体。
    @Override
    public PortProjectileDeflection deflection(Projectile projectile) {
        return isAggressive() && projectile.getOwner() != this ? PortProjectileDeflection.REVERSE : PortProjectileDeflection.NONE;
    }

    private void enter(Phase next) {
        phase = next;
        setAggressive(next == Phase.CHARGE);
        elapsed = 0;
    }

    @Override
    protected void fight(LivingEntity target) {
        elapsed++;
        aimAt(target, 30, 30);
        switch (phase) {
            case POSITION -> {
                flyTo(target.position().add(getX() < target.getX() ? -10 : 10, 6, 0), 0.65);
                if (elapsed >= 20) {
                    enter(sequence % 7 == 3 ? Phase.SUMMON : sequence % 2 == 0 ? Phase.VOLLEY : Phase.CHARGE);
                    sequence++;
                }
            }
            case VOLLEY -> {
                setDeltaMovement(getDeltaMovement().scale(0.91));
                if (elapsed >= 30 && elapsed % 10 == 0 && hasLineOfSight(target) && isAimingAt(target)) {
                    Vec3 aim = target.getBoundingBox().getCenter().subtract(getEyePosition()).normalize();
                    Vec3 mouth = getEyePosition().add(aim.scale(1.5));
                    int count = 5 + random.nextInt(6);
                    for (int i = 0; i < count; i++) {
                        Vec3 direction = aim.offsetRandom(random, 0.75F);
                        CreatureShot.launch(ModEntities.BLOOD_SHOT.get(), this, target, mouth, direction);
                    }
                    setDeltaMovement(aim.scale(-0.8));
                }
                if (elapsed >= 59) enter(Phase.POSITION);
            }
            case CHARGE -> {
                if (elapsed < 30) setDeltaMovement(getDeltaMovement().scale(0.95));
                else {
                    Vec3 delta = target.getBoundingBox().getCenter().subtract(getBoundingBox().getCenter());
                    if (elapsed == 30) {
                        setAggressive(false);
                        charge = delta.normalize();
                    } else charge = charge.yRot(2 * Mth.PI / 60);
                    setDeltaMovement(charge.scale(0.93).add(delta.normalize().scale(0.12)));
                }
                if (elapsed >= 89) enter(Phase.POSITION);
            }
            case SUMMON -> {
                setDeltaMovement(getDeltaMovement().scale(0.9));
                if (elapsed == 3 || elapsed == 7 || elapsed == 10) summon(target);
                if (elapsed >= 60) enter(Phase.POSITION);
            }
        }
    }

    private void summon(LivingEntity target) {
        if (!(level() instanceof ServerLevel server)
                || server.getEntities(MonsterEntities.BLOOD_SQUID.get(), Entity::isAlive).size() >= 3)
            return;
        BloodSquid squid = MonsterEntities.BLOOD_SQUID.get().create(level());
        if (squid == null) return;
        for (int i = 0; i < 12; i++) {
            squid.setPos(target.position().add(new Vec3(5, 3, 0).yRot(random.nextFloat() * 2 * Mth.PI)));
            if (!level().noCollision(squid) || !squid.hasLineOfSight(target)) continue;
            squid.setTarget(target);
            level().addFreshEntity(squid);
            return;
        }
    }
}
