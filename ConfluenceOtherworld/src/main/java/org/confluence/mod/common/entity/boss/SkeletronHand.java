package org.confluence.mod.common.entity.boss;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.confluence.lib.util.LibEntityUtils;
import org.confluence.mod.common.entity.monster.CreatureAttributeBuilder;
import org.confluence.mod.common.init.entity.ModEntities;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

/// 骷髅王之手。绕头部轨道运行，周期性挥击玩家。
public class SkeletronHand extends SegmentedBossArm<Skeletron> implements GeoEntity {
    /// 手臂回到目标姿态时按位置差计算速度的系数。
    private static final double RETURN_ACCELERATION = 0.18D;
    /// 手臂回位时保留的旧速度比例。
    private static final double RETURN_MOMENTUM = 0.62D;
    /// 手臂回位时目标速度的混合权重。
    private static final double RETURN_TARGET_WEIGHT = 0.38D;
    /// 追击时手掌最多落后肩部的距离，单位格，按体型缩放。
    private static final double TRAIL_DISTANCE = 5.5;
    /// 拍击前手掌后撤距离，单位为格。
    private static final double PREPARE_DISTANCE = 6.0;
    /// 拍击后手臂越过目标的预期距离，单位格。
    private static final double PASS_DISTANCE = 4.0;
    /// 到达判定直接与距离平方比较，避免每 tick 开平方。
    private static final double ARRIVAL_DISTANCE_SQUARED = 1.5;
    // 实际最大生命和接触伤害由本体统一应用难度及多人倍率。
    /// 整条手臂的选取/受击半径；动态包围盒包含肩、肘、掌，接触伤害沿两段骨骼检测。
    private static final double ARM_HITBOX_RADIUS = 0.85D;
    private static final String HAND_INDEX_TAG = "HandIndex";
    private static final EntityDataAccessor<Integer> HAND_INDEX = SynchedEntityData.defineId(SkeletronHand.class, EntityDataSerializers.INT);

    private final Balance balance = ModEntities.bossBalance(getType(), Balance.class);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int slapCooldown;
    private SlapPhase slapPhase = SlapPhase.STANDBY;
    private int slapTargetId = -1;
    private Vec3 phaseTarget = Vec3.ZERO;
    private int clientLerpSteps;
    private double clientLerpX;
    private double clientLerpY;
    private double clientLerpZ;
    private float clientLerpYaw;
    private float clientLerpPitch;
    private SkeletronArmPose previousArmPose;

    public SkeletronHand(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    /// 手掌保留射线选取和受伤判定，但不作为原版实体障碍挤压玩家姿态空间。
    /// 接触伤害由自身扫掠检测负责，不依赖 canBeCollidedWith。
    @Override
    public boolean canBeCollidedWith() {
        return false;
    }

    public void setMaster(Skeletron master, int index) {
        if (index < 0 || index > 1) throw new IllegalArgumentException("Hand index must be 0 or 1");
        bindTo(master);
        this.entityData.set(HAND_INDEX, index);
        this.slapCooldown = index * balance.handDelay();
        Vec3 standbyPosition = getStandbyPosition(master);
        setPos(standbyPosition.x, standbyPosition.y, standbyPosition.z);
        faceRoot(master);
        updateArmBoundingBox(master);
    }

    public int getHandIndex() {
        return entityData.get(HAND_INDEX);
    }

    public SkeletronArmPose getArmPose(float partialTick) {
        Skeletron master = getOwner();
        float scale = master == null ? getScale() : master.getScale();
        Vec3 palm = getPosition(partialTick).add(0.0, 8.0 / 16.0 * scale, 0.0);
        Vec3 shoulder = getRootPosition(partialTick).add(0.0, 7.0 / 16.0 * scale, 0.0);
        return SkeletronArmPose.solve(shoulder, palm, master == null ? position() : master.getPosition(partialTick), master == null ? getYRot() : master.getFacingYaw(partialTick), scale);
    }

    public Vec3 getRootPosition() {
        Skeletron master = getOwner();
        return master == null ? position() : getRootPosition(master);
    }

    public Vec3 getRootPosition(float partialTick) {
        Skeletron master = getOwner();
        if (master == null) return getPosition(partialTick);
        float yaw = master.getFacingYaw(partialTick) * Mth.DEG_TO_RAD;
        double side = getHandIndex() == 0 ? 1.0 : -1.0;
        double scale = master.getScale();
        return master.getPosition(partialTick).add(Mth.cos(yaw) * 2.0 * side * scale, 0.0, Mth.sin(yaw) * 2.0 * side * scale);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        Skeletron owner = getOwner();
        if (owner == null || !owner.isAlive() || isRemoved() || isInvulnerableTo(source))
            return false;
        if (!super.hurt(source, amount)) return false;
        float remaining = getHealth();
        indicateHurt();
        playSound(SoundEvents.SKELETON_HURT, 0.9F, 0.9F + random.nextFloat() * 0.2F);
        if (level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.DAMAGE_INDICATOR,
                    getX(), getY() + getBbHeight() * 0.5F, getZ(), 4,
                    getBbWidth() * 0.2F, getBbHeight() * 0.2F, getBbWidth() * 0.2F, 0.05D);
        }
        onPartHealthChanged(owner, remaining);
        if (remaining <= 0.0F) {
            onPartDestroyed(owner);
        }
        return true;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllerRegistrar) {}

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps, boolean teleport) {
        if (!level().isClientSide || teleport || steps <= 0 || distanceToSqr(x, y, z) > 4096.0D) {
            setPos(x, y, z);
            setRot(yaw, pitch);
            clientLerpSteps = 0;
            return;
        }
        clientLerpX = x;
        clientLerpY = y;
        clientLerpZ = z;
        clientLerpYaw = yaw;
        clientLerpPitch = pitch;
        // 保留服务端位置包给出的插值窗口。强制一刻到位会让手掌在
        // 相邻网络快照之间跳动，而手臂的两段骨链又以手掌为末端，
        // 因此整条手臂都会表现为卡顿和抖动。
        clientLerpSteps = Math.max(1, steps);
    }

    @Override
    protected void tickPart(Skeletron master) {
        if (level().isClientSide) {
            tickClientInterpolation();
            updateArmBoundingBox(master);
            return;
        }

        faceRoot(master);

        LivingEntity target = master.getTarget();
        boolean hasCombatTarget = target != null && master.canAttack(target);
        if (!hasCombatTarget || master.isSpinning()) {
            if (slapPhase != SlapPhase.STANDBY) resetSlap(0);
            this.slapCooldown = getHandIndex() * balance.handDelay();
            tickStandby(master);
        } else if (slapPhase != SlapPhase.STANDBY) {
            tickSlap(master, target);
        } else if (slapCooldown > 0 || !canFinishSlap(master, target)) {
            if (slapCooldown > 0) this.slapCooldown--;
            tickStandby(master);
        } else {
            beginSlap(master, target);
            tickSlap(master, target);
        }
        faceRoot(master);
        updateArmBoundingBox(master);
        damageArmContacts(master, hasCombatTarget);
    }

    @Override
    protected Class<Skeletron> getOwnerType() {
        return Skeletron.class;
    }

    @Override
    protected void onPartDestroyed(Skeletron owner) {
        owner.onHandDestroyed(getHandIndex(), this);
    }

    @Override
    protected void onPartHealthChanged(Skeletron owner, float remainingHealth) {
        owner.onHandHealthChanged(getHandIndex(), remainingHealth);
    }

    @Override
    protected void definePartSynchedData() {
        entityData.define(HAND_INDEX, 0);
    }

    @Override
    protected void readPartSaveData(CompoundTag tag) {
        entityData.set(HAND_INDEX, tag.getInt(HAND_INDEX_TAG));
        resetSlap(getHandIndex() * balance.handDelay());
    }

    @Override
    protected void addPartSaveData(CompoundTag tag) {
        tag.putInt(HAND_INDEX_TAG, getHandIndex());
    }

    private void updateArmBoundingBox(Skeletron master) {
        SkeletronArmPose pose = getArmPose(1.0F);
        updateRodBoxes(pose.shoulder(), pose.elbow(), pose.elbow(), pose.palm(), ARM_HITBOX_RADIUS * master.getScale());
    }

    /// 手掌始终指向头部侧面的连接根点；
    /// 若只移动实体而不写俯仰，手掌会平移滑行，骨链在视觉上像完全没有关节运动。
    private void faceRoot(Skeletron master) {
        Vec3 root = getRootPosition(master);
        Vec3 direction = root.subtract(position());
        if (direction.lengthSqr() <= 1.0E-7) return;
        LibEntityUtils.updateEntityRotation(this, direction);
    }

    private Vec3 getRootPosition(Skeletron master) {
        float yaw = master.getYRot() * Mth.DEG_TO_RAD;
        double side = getHandIndex() == 0 ? 1.0 : -1.0;
        double scale = master.getScale();
        return master.position().add(Mth.cos(yaw) * 2.0 * side * scale, 0.0, Mth.sin(yaw) * 2.0 * side * scale);
    }

    private void tickStandby(Skeletron master) {
        if (master.isSpinning()) {
            trailShoulder(master);
            return;
        }
        double maximumSpeed = master.isFtw() ? 2.0 : master.isExpert() ? 1.0 : 0.7;
        moveSmoothlyToward(getStandbyPosition(master), maximumSpeed);
    }

    /// 追击时以肩为支点，沿头部运动的反方向收臂。惯性只作用于相对位移，避免持续追击拉直关节。
    private void trailShoulder(Skeletron master) {
        Vec3 shoulder = getRootPosition(master);
        Vec3 side = shoulder.subtract(master.position()).normalize();
        Vec3 motion = master.getDeltaMovement();
        double speed = motion.length();
        double scale = master.getScale();
        double drag = Math.min(1.0, speed / 0.45);
        Vec3 rest = side.scale(2.5 - drag).add(0, -3.5 + drag * 1.5, 0);
        Vec3 desired = rest.subtract(motion.normalize().scale(TRAIL_DISTANCE * drag)).scale(scale);
        Vec3 offset = position().subtract(shoulder);
        Vec3 relative = getDeltaMovement().subtract(motion).scale(0.55).add(desired.subtract(offset).scale(0.14));
        Vec3 next = offset.add(relative).add(motion);
        double limit = SkeletronArmPose.maximumReach(scale) * 0.9;
        if (next.lengthSqr() > limit * limit) next = next.normalize().scale(limit);
        Vec3 destination = shoulder.add(next);
        setDeltaMovement(destination.subtract(position()));
        setPos(destination);
    }

    private Vec3 getStandbyPosition(Skeletron master) {
        float yaw = master.getYRot() * Mth.DEG_TO_RAD;
        double side = getHandIndex() == 0 ? 1.0 : -1.0;
        double scale = master.getScale();
        double vertical = -3.5 * scale;
        return master.position().add(Mth.cos(yaw) * 5.0 * side * scale, vertical, Mth.sin(yaw) * 5.0 * side * scale);
    }

    private boolean canFinishSlap(Skeletron master, LivingEntity target) {
        double distance = position().distanceTo(target.getBoundingBox().getCenter());
        if (distance > balance.reach()) return false;
        // 起手后还要走回后撤距离，再穿过目标。
        double travel = distance + (2 * PREPARE_DISTANCE + PASS_DISTANCE) * master.getScale();
        double speed = master.isExpert() ? balance.expertSlapSpeed() : balance.classicSlapSpeed();
        return master.remainingHoverTicks() >= Mth.ceil(travel / speed);
    }

    private void beginSlap(Skeletron master, LivingEntity target) {
        this.slapTargetId = target.getId();
        Vec3 away = position().subtract(target.getBoundingBox().getCenter());
        if (away.lengthSqr() <= 1.0E-7) away = new Vec3(0, 1, 0);
        this.phaseTarget = position().add(away.normalize().scale(PREPARE_DISTANCE * master.getScale()));
        this.slapPhase = SlapPhase.WINDUP;
    }

    private void tickSlap(Skeletron master, LivingEntity target) {
        if (target.getId() != slapTargetId) {
            resetSlap(getHandIndex() * balance.handDelay());
            return;
        }
        if (position().distanceToSqr(phaseTarget) <= ARRIVAL_DISTANCE_SQUARED) {
            if (slapPhase == SlapPhase.STRIKE) {
                resetSlap(master.isExpert() ? balance.expertSlapInterval() : balance.classicSlapInterval());
                return;
            }
            Vec3 center = target.getBoundingBox().getCenter();
            Vec3 through = center.subtract(position());
            if (through.length() > balance.reach() + PREPARE_DISTANCE * master.getScale()) {
                resetSlap(getHandIndex() * balance.handDelay());
                return;
            }
            this.phaseTarget = center.add(through.normalize().scale(PASS_DISTANCE * master.getScale()));
            this.slapPhase = SlapPhase.STRIKE;
        }
        moveToward(phaseTarget, master.isExpert() ? balance.expertSlapSpeed() : balance.classicSlapSpeed());
    }

    private void damageArmContacts(Skeletron master, boolean hasCombatTarget) {
        SkeletronArmPose current = getArmPose(1.0F);
        SkeletronArmPose previous = previousArmPose == null ? current : previousArmPose;
        this.previousArmPose = current;
        if (!hasCombatTarget) return;
        double radius = ARM_HITBOX_RADIUS * master.getScale();
        AABB search = current.bounds(radius).minmax(previous.bounds(radius)).inflate(0.125);
        for (LivingEntity entity : level().getEntitiesOfClass(LivingEntity.class, search,
                living -> living != this && living != master && master.canAttack(living) && current.sweeps(previous, living.getBoundingBox(), radius))) {
            entity.hurt(damageSources().mobAttack(this), (float) getAttributeValue(Attributes.ATTACK_DAMAGE));
        }
    }

    private void resetSlap(int cooldown) {
        this.slapPhase = SlapPhase.STANDBY;
        this.slapTargetId = -1;
        this.slapCooldown = cooldown;
        this.phaseTarget = Vec3.ZERO;
        setDeltaMovement(Vec3.ZERO);
    }

    private void moveToward(Vec3 target, double maximumSpeed) {
        Vec3 difference = target.subtract(position());
        if (difference.lengthSqr() <= 1.0E-7) {
            setDeltaMovement(Vec3.ZERO);
            return;
        }
        if (difference.lengthSqr() <= maximumSpeed * maximumSpeed) {
            setPos(target.x, target.y, target.z);
            setDeltaMovement(Vec3.ZERO);
            return;
        }
        Vec3 velocity = difference.normalize().scale(maximumSpeed);
        setDeltaMovement(velocity);
        setPos(getX() + velocity.x, getY() + velocity.y, getZ() + velocity.z);
    }

    private void moveSmoothlyToward(Vec3 target, double maximumSpeed) {
        Vec3 difference = target.subtract(position());
        double distance = difference.length();
        if (distance <= 0.08D) {
            setPos(target.x, target.y, target.z);
            setDeltaMovement(Vec3.ZERO);
            return;
        }

        Vec3 desiredVelocity = difference.scale(RETURN_ACCELERATION);
        if (desiredVelocity.length() > maximumSpeed) {
            desiredVelocity = desiredVelocity.normalize().scale(maximumSpeed);
        }
        Vec3 velocity = getDeltaMovement().scale(RETURN_MOMENTUM).add(desiredVelocity.scale(RETURN_TARGET_WEIGHT));
        if (velocity.length() > maximumSpeed) {
            velocity = velocity.normalize().scale(maximumSpeed);
        }
        if (velocity.length() > distance) {
            velocity = difference;
        }
        setDeltaMovement(velocity);
        setPos(getX() + velocity.x, getY() + velocity.y, getZ() + velocity.z);
    }

    private void tickClientInterpolation() {
        if (clientLerpSteps <= 0) return;
        double progress = 1.0D / clientLerpSteps;
        setPos(
                Mth.lerp(progress, getX(), clientLerpX),
                Mth.lerp(progress, getY(), clientLerpY),
                Mth.lerp(progress, getZ(), clientLerpZ));
        setRot(
                Mth.rotLerp((float) progress, getYRot(), clientLerpYaw),
                Mth.lerp((float) progress, getXRot(), clientLerpPitch));
        clientLerpSteps--;
    }

    private enum SlapPhase {
        // 跟随头部，悬浮期间等待拍击冷却。
        STANDBY,
        // 抬手后撤，蓄势结束时锁定目标位置。
        WINDUP,
        // 沿锁定方向拍过目标，随后收手。
        STRIKE
    }

    /// @param classicSlapInterval 经典模式拍击后的冷却时间，单位为刻。
    /// @param expertSlapInterval  专家及以上难度拍击后的冷却时间，单位为刻。
    /// @param handDelay           开场和旋转结束后两手首次出击的间隔，单位为刻。
    /// @param reach               允许开始拍击的最大距离，单位为格。
    /// @param classicSlapSpeed    经典模式拍击速度，单位为格/刻。
    /// @param expertSlapSpeed     专家及以上难度拍击速度，单位为格/刻。
    public record Balance(
            int classicSlapInterval, int expertSlapInterval, int handDelay,
            double reach, double classicSlapSpeed, double expertSlapSpeed
    ) implements CreatureAttributeBuilder.BossBalance {}
}
