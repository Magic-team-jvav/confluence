package org.confluence.mod.common.entity.flail;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.entity.monster.ArmoredBones;
import org.confluence.mod.common.init.entity.ModEntities;
import org.confluence.mod.common.item.flail.BaseFlailItem.Parameters;
import org.jetbrains.annotations.Nullable;

/// 复用链锤的运动和回收阶段，命中结算由骷髅自身的近战攻击处理。
public final class SkeletonFlailEntity extends BaseFlailEntity {
    public static final int PHASE_HELD = 4;
    private static final Parameters MACE = Parameters.MACE.get();
    private static final Parameters PARAMETERS = new Parameters(
            MACE.baseDamage(), MACE.spinRadius(), MACE.spinSpeed(), MACE.throwSpeed(), MACE.maxDistance(),
            MACE.retractSpeed(), MACE.gravity(), MACE.cooldown(), MACE.bounceFactor(),
            MACE.soundEvent(), ModEntities.SKELETON_FLAIL.getId(),
            Confluence.asResource("textures/entity/projectile/rusty_armored_bones_flail.png"),
            Confluence.asResource("textures/entity/projectile/rusty_armored_bones_flail_chain.png"), MACE.behavior());

    private boolean hit;
    private long readyAt;

    public SkeletonFlailEntity(EntityType<? extends SkeletonFlailEntity> type, Level level) {
        super(type, level);
    }

    public static float reach() {
        return PARAMETERS.maxDistance();
    }

    @Override
    public Parameters parameters() {
        return PARAMETERS;
    }

    @Override
    public Vec3 handPosition(LivingEntity wielder, float partialTick, @Nullable Vec3 offset) {
        float yaw = Mth.rotLerp(partialTick, wielder.yBodyRotO, wielder.yBodyRot);
        double unit = wielder.getScale() / 16.0;
        float angle = ((ArmoredBones) wielder).flailArmAngle(partialTick);
        return wielder.getPosition(partialTick).add(0, (22 - 10 * Mth.cos(angle)) * unit, 0)
                .add(Vec3.directionFromRotation(0, yaw + 90).scale(5 * unit))
                .add(Vec3.directionFromRotation(0, yaw).scale(10 * unit * Mth.sin(angle)));
    }

    public void equip(ArmoredBones owner) {
        setOwner(owner);
        setPhase(PHASE_HELD);
        followHand(owner);
    }

    public boolean readyToSpin() {
        return getPhase() == PHASE_HELD && level().getGameTime() >= readyAt;
    }

    public void beginSpin() {
        this.hit = false;
        this.spinAngle = 0;
        setPhase(PHASE_SPIN);
    }

    public void throwAt(LivingEntity target) {
        Vec3 direction = target.getBoundingBox().getCenter().subtract(getBoundingBox().getCenter()).normalize();
        setPhase(PHASE_THROWN);
        setDeltaMovement(direction.scale(PARAMETERS.throwSpeed()));
        faceDirection(direction);
    }

    @Override
    protected boolean validOwner(Entity owner) {
        return owner instanceof ArmoredBones skeleton && skeleton.isAlive() && skeleton.activeFlail() == this;
    }

    @Override
    protected double spinRadius(Parameters parameters) {
        return parameters.spinRadius() * Math.min(1.0, getSpinTickCounter() / (double) ArmoredBones.RAISE_TICKS);
    }

    @Override
    protected @Nullable BlockHitResult tickMotion(LivingEntity wielder, Parameters parameters, int phase) {
        if (phase == PHASE_HELD) {
            this.spinAngle = 0;
            followHand(wielder);
            return null;
        }
        return super.tickMotion(wielder, parameters, phase);
    }

    @Override
    protected void finishRetraction(LivingEntity wielder) {
        setPhase(PHASE_HELD);
        followHand(wielder);
        this.readyAt = level().getGameTime() + PARAMETERS.cooldown();
        ((ArmoredBones) wielder).setAggressive(false);
    }

    @Override
    protected void checkMobHit(Mob owner) {
        if (hit || getPhase() == PHASE_HELD || getPhase() == PHASE_RETRACT || isRemoved()) {
            return;
        }
        LivingEntity target = owner.getTarget();
        if (target == null || !owner.canAttack(target) || !owner.hasLineOfSight(target)) {
            return;
        }
        Vec3 center = getBoundingBox().getCenter();
        Vec3 previous = new Vec3(xo, yo + getBbHeight() / 2, zo);
        var bounds = target.getBoundingBox().inflate(getBbWidth() / 2);
        if (bounds.contains(center) || bounds.clip(previous, center).isPresent()) {
            this.hit = true;
            owner.doHurtTarget(target);
            forceRetract();
        }
    }

    private void followHand(LivingEntity wielder) {
        noPhysics = true;
        setNoGravity(true);
        setDeltaMovement(Vec3.ZERO);
        setPos(handPosition(wielder, 1, null).add(0, -0.35 * wielder.getScale() - getBbHeight() / 2, 0));
    }
}
