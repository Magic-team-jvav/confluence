package org.confluence.mod.common.entity.monster;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.confluence.mod.common.init.entity.MonsterEntities;

public final class BerserkCauldron extends CombatMonster {
    /// 起手锁定方向，冲撞结束后原地持续喷雾，再进入休息阶段。
    private enum Phase {
        APPROACH, WINDUP, DASH, MIST
    }

    private Phase phase = Phase.APPROACH;
    private Vec3 heading = Vec3.ZERO;
    private int remaining;

    public BerserkCauldron(EntityType<? extends BerserkCauldron> type, Level level) {
        super(type, level, Movement.WALK);
    }

    @Override
    protected boolean hasEntityContactAttack() {
        return phase == Phase.DASH;
    }

    @Override
    protected void stopCombat() {
        super.stopCombat();
        phase = Phase.APPROACH;
    }

    @Override
    protected void fight(LivingEntity target) {
        ServerLevel server = (ServerLevel) level();
        switch (phase) {
            case APPROACH -> {
                approach(target, 8);
                if (cooldown > 0 || !onGround() || !hasLineOfSight(target) || distanceToSqr(target) > 100)
                    return;
                getNavigation().stop();
                heading = target.position().subtract(position()).multiply(1, 0, 1).normalize();
                phase = Phase.WINDUP;
                remaining = 12;
            }
            case WINDUP -> {
                faceCombatDirection(heading, 30, 0);
                server.sendParticles(ParticleTypes.WITCH, getX(), getY(1), getZ(), 4, 0.4, 0.2, 0.4, 0.02);
                if (--remaining == 0) {
                    phase = Phase.DASH;
                    remaining = 12;
                }
            }
            case DASH -> {
                setDeltaMovement(heading.scale(0.85).add(0, getDeltaMovement().y, 0));
                if (--remaining == 0 || horizontalCollision) {
                    setDeltaMovement(0, getDeltaMovement().y, 0);
                    phase = Phase.MIST;
                    remaining = 40;
                }
            }
            case MIST -> {
                server.sendParticles(ParticleTypes.WITCH, getX(), getY(0.5), getZ(), 12, 1.5, 0.5, 1.5, 0.04);
                if (remaining % 10 == 0) {
                    for (LivingEntity victim : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(3), this::canContactAttack)) {
                        if (hasLineOfSight(victim))
                            victim.addEffect(CovenMonster.randomCurse(random), this);
                    }
                }
                if (--remaining == 0) {
                    phase = Phase.APPROACH;
                    cooldown = 25;
                }
            }
        }
    }

    @Override
    public void die(DamageSource source) {
        if (!level().isClientSide && !dead) {
            for (int i = 0; i < 3; i++) {
                BouncyWitch witch = MonsterEntities.BOUNCY_WITCH.get().create(level());
                if (witch == null) continue;
                witch.moveTo(position());
                double angle = i * 2 * Math.PI / 3;
                witch.setDeltaMovement(Math.cos(angle) * 0.3, 0.35, Math.sin(angle) * 0.3);
                level().addFreshEntity(witch);
            }
        }
        super.die(source);
    }
}
