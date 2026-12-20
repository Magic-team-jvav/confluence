package org.confluence.mod.common.entity.monster;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class FlyingBroom extends CombatMonster {
    public FlyingBroom(EntityType<? extends FlyingBroom> type, Level level) {
        super(type, level, Movement.FLY);
        setNoGravity(true);
    }

    @Override
    protected boolean hasEntityContactAttack() {
        return !isVehicle();
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity entity, EntityDimensions dimensions, float partialTick) {
        return new Vec3(0, getBbHeight() * 0.6, 0);
    }

    boolean takeRider(CovenMonster witch, LivingEntity target) {
        if (isVehicle() || !isAlive() || !witch.canMountBroom() || !hasLineOfSight(witch))
            return false;
        if (!witch.startRiding(this)) return false;
        witch.getNavigation().stop();
        witch.setTarget(target);
        setTarget(target);
        return true;
    }

    @Override
    protected void fight(LivingEntity target) {
        if (!isVehicle() && getHealth() <= getMaxHealth() / 2 && tickCount % 10 == 0) {
            for (CovenMonster witch : level().getEntitiesOfClass(CovenMonster.class, getBoundingBox().inflate(6), CovenMonster::canMountBroom)) {
                if (takeRider(witch, target)) break;
            }
        }
        // 载人时只负责飞行，空载时每 80 刻在绕飞和冲撞间切换。
        if (isVehicle() || tickCount % 80 < 35) {
            double angle = tickCount * 0.045;
            flyTo(target.position().add(Math.cos(angle) * 5, 4, Math.sin(angle) * 5), 0.46);
        } else flyTo(target.getEyePosition(), 0.55);
    }
}
