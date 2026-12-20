package org.confluence.mod.common.entity.monster;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class BouncyWitch extends CombatMonster {
    /// 通过骑乘同步附着关系，受害者死亡或脱离后恢复跳跃。
    private int attachedTicks;

    public BouncyWitch(EntityType<? extends BouncyWitch> type, Level level) {
        super(type, level, Movement.WALK);
    }

    @Override
    protected void fight(LivingEntity target) {
        if (isPassenger()) return;
        if (distanceToSqr(target) < 2 && !target.isVehicle() && hasLineOfSight(target) && startRiding(target, true)) {
            attachedTicks = 0;
            return;
        }
        if (onGround() && cooldown == 0) {
            Vec3 leap = target.position().subtract(position()).normalize().scale(0.6);
            setDeltaMovement(leap.add(0, 0.6, 0));
            cooldown = 16;
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide || !isPassenger()) return;
        Entity host = getVehicle();
        if (!(host instanceof LivingEntity victim) || !victim.isAlive() || !canAttack(victim)) {
            stopRiding();
            return;
        }
        if (attachedTicks++ % 15 == 0) doHurtTarget(victim);
    }
}
