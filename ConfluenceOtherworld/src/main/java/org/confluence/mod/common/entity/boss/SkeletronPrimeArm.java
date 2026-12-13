package org.confluence.mod.common.entity.boss;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.confluence.lib.util.LibEntityUtils;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.entity.ai.SweptContactAttack;
import org.confluence.mod.common.entity.monster.CreatureAttributeBuilder;
import org.confluence.mod.common.entity.projectile.PrimeCannonballProjectile;
import org.confluence.mod.common.entity.projectile.PrimeLaserProjectile;
import org.confluence.mod.common.entity.projectile.PrimeVortexProjectile;
import org.confluence.mod.common.init.ModEffects;
import org.confluence.mod.common.init.ModSoundEvents;
import org.confluence.mod.common.init.entity.ModEntities;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.mesdag.particlestorm.data.molang.MolangExp;
import org.mesdag.particlestorm.particle.MolangParticleEngine;
import org.mesdag.particlestorm.particle.ParticleEmitter;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

/// 四只机械臂分别控制激光、链锯、黑洞和火炮。
public class SkeletronPrimeArm extends SegmentedBossArm<SkeletronPrime> implements GeoEntity {
    public static final int LASER = 0;
    public static final int SAW = 1;
    public static final int VICE = 2;
    public static final int CANNON = 3;
    static final int CHOP_WINDUP_TICKS = 12;
    static final int CHOP_SWING_TICKS = 10;
    /// 把与目标站位的距离转换成每刻移动量的比例。
    private static final double ARM_TRACKING_RESPONSE = 0.19;
    /// 激光臂从出生到允许首次攻击的时间，单位为刻。
    private static final int INITIAL_ATTACK_DELAY = 12;
    /// 相邻武器槽位首次攻击的错峰时间，单位为刻。
    private static final int ARM_ATTACK_STAGGER = 8;
    /// 悬浮队形中，上方武器与头部的水平间距，单位为格。
    private static final double UPPER_ARM_WIDTH = 11;
    /// 下排给上臂留出下垂空间，再把腕部放到本体前方。
    private static final double LOWER_ARM_WIDTH = 5.8;
    private static final double LOWER_ARM_FORWARD = 5.5;
    /// 悬浮队形中，上方武器高出头部中心的距离，单位为格。
    private static final double UPPER_ARM_HEIGHT = 8;
    /// 悬浮队形中，下方武器低于头部中心的距离，单位为格。
    private static final double LOWER_ARM_DROP = 7.5;
    /// 远程臂提前抬手瞄准，发射后短暂停留再收回。
    private static final int AIM_LEAD_TICKS = 16;
    private static final int FOLLOW_THROUGH_TICKS = 5;
    /// 机械臂每刻允许转过的最大角度。
    private static final float TURN_SPEED = 10;
    /// 俯仰角速度每刻的最大变化量，单位为度/刻²。
    private static final float PITCH_ACCELERATION = 3.0F;
    /// 每刻向期望速度靠近的比例，控制出击与收回时的惯性。
    private static final double ARM_STEERING = 0.32;
    /// 切换待机武器头角度偏移所用的刻数。
    private static final int POSE_BLEND_TICKS = 8;
    // 同一手臂两次受击火花的最短间隔，单位为刻。
    private static final int SPARK_INTERVAL = 3;
    // 持续激光的粒子颜色和尺寸。
    private static final DustParticleOptions BEAM_PARTICLE = new DustParticleOptions(new Vector3f(1, 0.14F, 0.08F), 0.85F);
    private static final String ARM_TYPE_TAG = "ArmType";
    private static final EntityDataAccessor<Integer> ARM_TYPE = SynchedEntityData.defineId(SkeletronPrimeArm.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> VORTEX_ACTIVE = SynchedEntityData.defineId(SkeletronPrimeArm.class, EntityDataSerializers.BOOLEAN);
    private static final byte HURT_SPARK_EVENT = 72;
    private static final EntityDataAccessor<Integer> UPPER_ROTATION = SynchedEntityData.defineId(SkeletronPrimeArm.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> LOWER_ROTATION = SynchedEntityData.defineId(SkeletronPrimeArm.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> HAND_ROTATION = SynchedEntityData.defineId(SkeletronPrimeArm.class, EntityDataSerializers.INT);
    /// 四臂悬浮起伏的周期，单位为刻，左右同排同步，上下两排交替。
    private static final int HOVER_PERIOD = 78;
    /// 相对悬浮槽位的最大上下位移，单位为格。
    private static final double HOVER_SWAY = 0.55;
    /// 发射前允许的炮口角度误差约为 5 度。
    private static final double FIRE_ALIGNMENT = 0.996;

    private final PrimeArmDynamics dynamics = SkeletronPrimeArmPose.dynamics();
    private final Balance balance = ModEntities.bossBalance(getType(), Balance.class);
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private boolean aimingAtTarget;
    private int poseChangeTick = -POSE_BLEND_TICKS;
    private float previousIdleWeight = 1;
    private PrimeArmRotation previousRotation;
    private PrimeArmRotation rotation;
    private SkeletronPrimeArmPose.Frame currentFrame;
    private boolean rotationDirty = true;
    private float pitchVelocity;
    private SawStroke sawStroke;
    private int sawTick;
    private boolean sawStriking;
    private int followThroughTicks;
    private float lastBodyYaw;
    private Vec3 lastBodyPosition;
    private int attackCooldown;
    private int activeTicks;
    private int cutIndex;
    private int burstShots;
    private int shotDelay;
    private int beamCooldown;
    private @Nullable Vec3 sweepCenter;
    private Vec3 sweepSide;
    private boolean volley;
    private int contactCooldown;
    private int lastSparkTick = -SPARK_INTERVAL;

    public SkeletronPrimeArm(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public void setMaster(SkeletronPrime master, int type) {
        if (type < LASER || type > CANNON) {
            throw new IllegalArgumentException("Arm type must be between 0 and 3");
        }
        entityData.set(ARM_TYPE, type);
        bindTo(master);
        this.lastBodyPosition = master.position();
        this.lastBodyYaw = master.yBodyRot;
        setPos(formationPosition(master, formationSide(master.yBodyRot)));
        LibEntityUtils.turnEntityTowards(this, weaponCenter().subtract(master.getBoundingBox().getCenter()), 180, 180);
        updateArmBounds(master);
        attackCooldown = INITIAL_ATTACK_DELAY + type * ARM_ATTACK_STAGGER;
    }

    public Vec3 aimDirection(float partialTick) {
        if (level().isClientSide && rotation != null) {
            return new Vec3(previousRotation.interpolate(rotation, partialTick).hand().transform(new Vector3f(0, 0, -1)));
        }
        return Vec3.directionFromRotation(getXRot(), getYRot());
    }

    /// 只插值旋转，端点按固定杆长重建，避免两帧间肩轴漂移或肘部缩短。
    public SkeletronPrimeArmPose.Frame renderFrame(Vec3 center, float yaw, float partialTick) {
        PrimeArmRotation sample = rotation == null ? readRotation() : previousRotation.interpolate(rotation, partialTick);
        return SkeletronPrimeArmPose.frame(center, this, yaw, sample, partialTick);
    }

    public boolean isVortexActive() {
        return entityData.get(VORTEX_ACTIVE);
    }

    public int getArmType() {
        return entityData.get(ARM_TYPE);
    }

    public float idlePoseWeight(float partialTick) {
        return poseBlend(aimingAtTarget ? 0 : 1, partialTick);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (key == UPPER_ROTATION || key == LOWER_ROTATION || key == HAND_ROTATION)
            rotationDirty = true;
    }

    /// 以头部朝向为基准，分出左右两侧。
    public Vec3 formationSide(float bodyYaw) {
        Vec3 left = Vec3.directionFromRotation(0, bodyYaw + 90);
        return getArmType() == LASER || getArmType() == CANNON ? left : left.scale(-1);
    }

    @Override
    public void handleEntityEvent(byte event) {
        if (level().isClientSide && event == HURT_SPARK_EVENT) {
            MolangParticleEngine.INSTANCE.addEmitter(new ParticleEmitter(level(), weaponCenter(),
                    Confluence.asResource("mechanical_boss_hurt_spark"),
                    new MolangExp("variable.radius", Math.max(getBbWidth(), getBbHeight()) / 2.0F)));
        } else super.handleEntityEvent(event);
    }

    @Override
    public void playSound(SoundEvent sound, float volume, float pitch) {
        super.playSound(sound, MechanicalBoss.adjustHurtSoundVolume(sound, volume), pitch);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        SkeletronPrime owner = getOwner();
        if (owner == null || !owner.isAlive() || isRemoved() || isInvulnerableTo(source)) {
            return false;
        }
        if (!super.hurt(source, amount)) return false;
        float remaining = getHealth();
        emitHurtSparks();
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
    protected Enum<?> attributeState() {
        return switch (getArmType()) {
            case LASER -> ArmRole.LASER;
            case SAW -> ArmRole.SAW;
            case VICE -> ArmRole.VICE;
            default -> ArmRole.CANNON;
        };
    }

    @Override
    protected void tickPart(SkeletronPrime master) {
        if (!(level() instanceof ServerLevel server)) {
            updateArmBounds(master);
            return;
        }
        Vec3 previousCenter = master.drillStriking() ? getBoundingBox().getCenter() : null;
        // 队形随肩轴一起转动，关节只需追赶相对本体的位移。
        float turn = lastBodyPosition == null ? 0 : -Mth.wrapDegrees(master.yBodyRot - lastBodyYaw) * Mth.DEG_TO_RAD;
        Vec3 carried = lastBodyPosition == null ? position() : master.position().add(position().subtract(lastBodyPosition).yRot(turn));
        if (turn != 0) {
            dynamics.turn(turn);
            setDeltaMovement(getDeltaMovement().yRot(turn));
        }
        this.lastBodyPosition = master.position();
        this.lastBodyYaw = master.yBodyRot;
        LivingEntity target = master.weaponTarget(getArmType());
        Vec3 side = formationSide(master.yBodyRot);
        Vec3 anchor = formationPosition(master, side).add(master.skillFormationOffset(getArmType()));
        if (attackCooldown > 0) attackCooldown--;
        if (beamCooldown > 0) beamCooldown--;
        if (shotDelay > 0) shotDelay--;
        if (getArmType() == VICE && isVortexActive() && !master.hasActiveVortex()) {
            entityData.set(VORTEX_ACTIVE, false);
            this.attackCooldown = interval(balance.vortexCooldown(), master.isSecondPhase());
        }
        if (contactCooldown > 0) contactCooldown--;
        if (followThroughTicks > 0) followThroughTicks--;
        if (master.isParalyzed() || master.isSpinning() || target == null || !target.isAlive()) {
            stopFiring();
            followThroughTicks = 0;
            cancelSawStroke();
            setAiming(false);
            if (master.isParalyzed()) {
                setDeltaMovement(Vec3.ZERO);
                pitchVelocity = 0;
            } else {
                moveTowards(anchor, carried, master.isSpinning() ? balance.spinArmSpeed() : balance.armSpeed());
                turnToFormation(master);
            }
            updateArmBounds(master);
            if (previousCenter != null) master.drillContact(this, previousCenter);
            return;
        }

        int role = getArmType();
        // 蓄力期间允许玩家脱离。出手时只修正一次落点，挥击过程中不再跟随玩家。
        if (role == SAW && sawStroke != null && sawTick == sawStroke.windup() && !master.isCastingArmSkill()) {
            if (canSweep(master, target)) {
                Vec3 impact = target.getBoundingBox().getCenter();
                Vec3 end = impact.add(sawStroke.followThrough().subtract(sawStroke.impact()));
                sawStroke = new SawStroke(sawStroke.start(), sawStroke.raised(), impact, end,
                        sawStroke.windup(), sawStroke.strike(), sawStroke.recovery());
            } else {
                cancelSawStroke();
                attackCooldown = POSE_BLEND_TICKS;
            }
        }
        Vec3 skillTarget = master.skillArmTarget(role);
        PrimeVortexProjectile charge = role == VICE ? master.chargingVortex() : null;
        boolean aiming;
        if (role == SAW) {
            aiming = sawStroke != null && sawTick < sawStroke.windup() + sawStroke.strike();
        } else if (master.isCastingArmSkill()) {
            aiming = skillTarget != null;
        } else {
            boolean preparing = charge != null || burstShots > 0 || attackCooldown <= AIM_LEAD_TICKS || master.preparingFollowup(role);
            aiming = (preparing || followThroughTicks > 0 || role == LASER && activeTicks > 0)
                    && canAimPastHead(master, target);
            if (aiming) anchor = aimAnchor(master, target, side);
        }
        setAiming(aiming);
        boolean secondPhase = master.isSecondPhase();
        Vec3 previousWeapon = role == SAW && sawStroke != null ? skillWeaponPosition(master) : null;
        if (role == SAW && sawStroke != null) {
            sawTick++;
            sawStriking = sawTick > sawStroke.windup() && sawTick <= sawStroke.windup() + sawStroke.strike();
            double halfHeight = getBbHeight() * 0.5;
            Vec3 hand = sawStroke.sample(sawTick, anchor.add(0, halfHeight, 0), Vec3.directionFromRotation(0, master.yBodyRot));
            setPos(hand.add(0, -halfHeight, 0));
            if (sawTick >= sawStroke.windup() + sawStroke.strike() + sawStroke.recovery())
                cancelSawStroke();
        } else {
            if (skillTarget != null) {
                Vec3 modelOffset = role == SAW ? Vec3.ZERO : skillWeaponPosition(master).subtract(weaponCenter());
                anchor = skillTarget.subtract(modelOffset).add(0, -getBbHeight() * 0.5, 0);
            }
            if (charge != null) anchor = castAnchor(master, charge, side, carried, anchor);
            moveTowards(anchor, carried, balance.armSpeed());
        }
        if (aiming) turnWeaponTowards(aimAt(master, target, aimOrigin(master)));
        else turnToFormation(master);
        updateArmBounds(master);
        if (master.isCastingArmSkill()) {
            stopFiring();
            return;
        }
        if (sawStriking && contactCooldown == 0) sweepSaw(master, previousWeapon, secondPhase);
        if (!master.inAttackRange(target)) {
            stopFiring();
            return;
        }
        switch (role) {
            case LASER, CANNON -> tickRanged(master, server, target, aiming, secondPhase);
            case VICE -> {
                if (attackCooldown > 0 || master.hasActiveVortex() || master.hasMarkedTarget() || !aiming || !isAimedAt(master, target))
                    return;
                if (PrimeVortexProjectile.form(master, PrimeVortexProjectile.Kind.ARM_VORTEX, target) != null) {
                    this.followThroughTicks = master.armVortex().vortex().castTicks() + FOLLOW_THROUGH_TICKS;
                    entityData.set(VORTEX_ACTIVE, true);
                }
            }
            case SAW -> {
                if (sawStroke == null && attackCooldown == 0 && canSweep(master, target)) {
                    this.attackCooldown = interval(balance.sawCycle(), secondPhase);
                    startCut(master, target, 0);
                } else if (sawStriking && sawTick == sawStroke.windup() + sawStroke.strike()
                        && cutIndex < 2 && canSweep(master, target)) {
                    startCut(master, target, cutIndex + 1);
                }
            }
        }
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSoundEvents.MECHANICAL_BOSS_HURT.get();
    }

    @Override
    protected Class<SkeletronPrime> getOwnerType() {
        return SkeletronPrime.class;
    }

    @Override
    protected void onPartDestroyed(SkeletronPrime owner) {
        owner.onArmDestroyed(getArmType(), this);
    }

    @Override
    protected void onPartHealthChanged(SkeletronPrime owner, float remainingHealth) {
        owner.onArmHealthChanged(getArmType(), remainingHealth);
    }

    @Override
    protected void definePartSynchedData(SynchedEntityData.Builder builder) {
        builder.define(ARM_TYPE, LASER);
        builder.define(VORTEX_ACTIVE, false);
        int identity = PrimeArmRotation.pack(new Quaternionf());
        builder.define(UPPER_ROTATION, identity);
        builder.define(LOWER_ROTATION, identity);
        builder.define(HAND_ROTATION, identity);
    }

    @Override
    protected void readPartSaveData(CompoundTag tag) {
        entityData.set(ARM_TYPE, Mth.clamp(tag.getInt(ARM_TYPE_TAG), LASER, CANNON));
    }

    @Override
    protected void addPartSaveData(CompoundTag tag) {
        tag.putInt(ARM_TYPE_TAG, getArmType());
    }

    boolean wantsMelee() {
        return sawStroke != null && sawTick < sawStroke.windup() + sawStroke.strike() || attackCooldown <= AIM_LEAD_TICKS;
    }

    void prepareChop(SkeletronPrime master, Vec3 target) {
        Vec3 side = formationSide(master.yBodyRot);
        Vec3 forward = Vec3.directionFromRotation(0, master.yBodyRot);
        Vec3 center = master.getBoundingBox().getCenter();
        Vec3 offset = target.subtract(center);
        Vec3 impact = target.add(side.scale(Math.max(0, 3.4 * master.getScale() - offset.dot(side))))
                .add(forward.scale(Math.max(0, 1.5 * master.getScale() - offset.dot(forward))));
        Vec3 sweep = new Vec3(0, -3.5, 0);
        Vec3 arcBack = forward.scale(-Math.min(0.85, impact.subtract(center).dot(forward) - 0.35));
        sawStroke = new SawStroke(skillWeaponPosition(master), impact.subtract(sweep).add(arcBack), impact,
                impact.add(sweep).add(arcBack), CHOP_WINDUP_TICKS, CHOP_SWING_TICKS, 12);
        sawTick = 0;
        sawStriking = false;
        setDeltaMovement(Vec3.ZERO);
    }

    void releaseSawChop(SkeletronPrime master, Vec3 impact) {
        // 发射瞬间按黑洞的实际弹道锁定落点，沿用抬手结束时的真实锯头位置。
        Vec3 raised = skillWeaponPosition(master);
        sawStroke = new SawStroke(raised, raised, impact, impact.add(0, -3.5, 0), 0, CHOP_SWING_TICKS, 12);
        sawTick = 0;
        sawStriking = false;
    }

    boolean isSawStriking() {
        return sawStriking;
    }

    void cancelSawStroke() {
        sawStroke = null;
        sawStriking = false;
    }

    double hoverOffset(SkeletronPrime master) {
        if (master.isSpinning() || master.isParalyzed()) return 0;
        double phase = master.tickCount * (2 * Math.PI / HOVER_PERIOD);
        return HOVER_SWAY * Math.sin(phase) * Math.signum(formationHeight());
    }

    double formationHeight() {
        int role = getArmType();
        return role == LASER || role == SAW ? UPPER_ARM_HEIGHT : -LOWER_ARM_DROP;
    }

    Vec3 skillWeaponPosition(SkeletronPrime master) {
        return master.getBoundingBox().getCenter().add(weaponPose(master).center().scale(master.getScale()));
    }

    public Vec3 muzzle(SkeletronPrime master) {
        return master.getBoundingBox().getCenter().add(weaponPose(master).muzzle(getArmType()).scale(master.getScale()));
    }

    boolean isAimedAt(SkeletronPrime master, LivingEntity target) {
        if (idlePoseWeight(1) > 0 || !canAimPastHead(master, target)) return false;
        Vec3 muzzle = muzzle(master);
        AABB head = master.getBoundingBox();
        return !head.contains(muzzle) && head.clip(muzzle, target.getBoundingBox().getCenter()).isEmpty()
                && weaponPose(master).forward().dot(aimAt(master, target, muzzle)) >= FIRE_ALIGNMENT;
    }

    void fireLaser(SkeletronPrime master, LivingEntity target, float multiplier, boolean reportHit) {
        PrimeLaserProjectile laser = ModEntities.PRIME_LASER.get().create(level());
        if (laser == null) return;
        laser.configure(master, muzzle(master), weaponPose(master).forward(), attackDamage(), multiplier);
        laser.setReportsArmHit(reportHit);
        if (!level().addFreshEntity(laser)) laser.discard();
    }

    void fireCannon(SkeletronPrime master, LivingEntity target, boolean homing) {
        PrimeCannonballProjectile shot = ModEntities.PRIME_CANNONBALL.get().create(level());
        if (shot == null) return;
        shot.configure(master, muzzle(master), weaponPose(master).forward());
        shot.setAttackVariant(master.isSecondPhase(), homing ? target : null);
        if (!level().addFreshEntity(shot)) shot.discard();
    }

    void cutGrabbed(SkeletronPrime master, LivingEntity victim) {
        hitSaw(master, victim, true, false);
    }

    private boolean canSweep(SkeletronPrime master, LivingEntity target) {
        return !master.isInsideHeadClearance(target) && SkeletronPrimeArmPose.canSweep(this, master, target.getBoundingBox());
    }

    private void startCut(SkeletronPrime master, LivingEntity target, int index) {
        Vec3 impact = target.getBoundingBox().getCenter();
        Vec3 side = formationSide(master.yBodyRot);
        Vec3 front = Vec3.directionFromRotation(0, master.yBodyRot);
        Vec3 sweep = switch (index) {
            case 0 -> side.scale(-4);
            case 1 -> side.scale(3).add(0, -3, 0);
            default -> front.scale(3);
        };
        Vec3 start = skillWeaponPosition(master);
        this.cutIndex = index;
        int windup = interval(index == 0 ? 12 : 7, master.isSecondPhase());
        int strike = Math.max(6, balance.sawDuration() / 3);
        this.sawStroke = new SawStroke(start, impact.subtract(sweep), impact, impact.add(sweep), windup, strike, 12);
        this.sawTick = 0;
        this.sawStriking = false;
        setDeltaMovement(Vec3.ZERO);
    }

    private static int interval(int ticks, boolean secondPhase) {
        return secondPhase ? Math.round(ticks * 0.8F) : ticks;
    }

    private void stopFiring() {
        this.activeTicks = 0;
        this.sweepCenter = null;
        this.burstShots = 0;
    }

    private void tickRanged(SkeletronPrime master, ServerLevel server, LivingEntity target, boolean aiming, boolean secondPhase) {
        boolean laser = getArmType() == LASER;
        if (activeTicks > 0) {
            int age = balance.beamDuration() - activeTicks;
            if (aiming)
                fireBeam(master, server, weaponPose(master).forward(), master.laserLens(), age);
            if (--activeTicks == 0) this.sweepCenter = null;
            return;
        }
        if (!aiming || shotDelay > 0 || master.preparingFollowup(getArmType())) return;
        if (burstShots == 0) {
            if (attackCooldown > 0 || !isAimedAt(master, target)) return;
            int interval = interval(laser ? balance.laserInterval() : balance.cannonInterval(), secondPhase);
            if (laser && beamCooldown == 0 && volley) {
                // 扫射锁定起手时的方向，玩家移动不会把整条扫射轨迹拖走。
                this.sweepCenter = target.getBoundingBox().getCenter();
                this.sweepSide = formationSide(master.yBodyRot);
                this.activeTicks = balance.beamDuration();
                this.beamCooldown = activeTicks + interval(balance.beamCooldown(), secondPhase);
                this.attackCooldown = activeTicks + interval;
                this.volley = false;
                return;
            }
            this.burstShots = volley || secondPhase ? (laser ? 3 : 2) : 1;
            this.volley = !volley;
            this.attackCooldown = interval;
        }
        if (laser) fireLaser(master, target, 1, true);
        else fireCannon(master, target, false);
        this.burstShots--;
        this.shotDelay = laser ? 4 : 9;
        this.followThroughTicks = FOLLOW_THROUGH_TICKS;
    }

    private void setAiming(boolean aiming) {
        if (aimingAtTarget == aiming) return;
        this.previousIdleWeight = idlePoseWeight(0);
        this.poseChangeTick = tickCount;
        this.aimingAtTarget = aiming;
    }

    private float poseBlend(float target, float partialTick) {
        float progress = Mth.clamp((tickCount + partialTick - poseChangeTick) / POSE_BLEND_TICKS, 0, 1);
        // 从静止加速、到位减速，取消瞄准时从当前关节权重继续。
        float smooth = progress * progress * (3 - 2 * progress);
        return Mth.lerp(smooth, previousIdleWeight, target);
    }

    private Vec3 formationPosition(SkeletronPrime master, Vec3 side) {
        // 按美术参考图排列：正视时上排激光、链锯，下排火炮、黑洞。
        int role = getArmType();
        boolean upper = role == LASER || role == SAW;
        double height = formationHeight() + hoverOffset(master);
        double width = upper ? UPPER_ARM_WIDTH : LOWER_ARM_WIDTH;
        double scale = master.getScale();
        Vec3 forward = Vec3.directionFromRotation(0, master.yBodyRot);
        return master.getBoundingBox().getCenter().add(side.scale(width * scale))
                .add(forward.scale(upper ? 0 : LOWER_ARM_FORWARD * scale))
                .add(SkeletronPrimeArmPose.FORMATION_UP.scale(height * scale))
                .add(0, -getBbHeight() * 0.5, 0);
    }

    private Vec3 aimAnchor(SkeletronPrime master, LivingEntity target, Vec3 side) {
        Vec3 center = master.getBoundingBox().getCenter();
        Vec3 front = Vec3.directionFromRotation(0, master.yBodyRot);
        Vec3 toward = target.getBoundingBox().getCenter().subtract(center);
        double reach = Mth.clamp((toward.dot(front) - 10) / 7, 0, 1);
        // 靠近目标时把腕部收回，避免炮口越过目标后又向后瞄准。
        Vec3 offset = switch (getArmType()) {
            case LASER -> front.scale(7 + 3 * reach).add(side.scale(6)).add(0, 3, 0);
            case CANNON ->
                    front.scale(5 + 4 * reach).subtract(side.scale(1 + 3 * reach)).add(0, -4, 0);
            default ->
                    front.scale(4 + 3 * reach).add(side.scale(3 + 2 * reach)).add(0, -5 - 2 * reach, 0);
        };
        return center.add(offset.scale(master.getScale())).add(0, -getBbHeight() * 0.5, 0);
    }

    private Vec3 castAnchor(SkeletronPrime master, PrimeVortexProjectile charge, Vec3 side, Vec3 carried, Vec3 release) {
        Vec3 forward = Vec3.directionFromRotation(0, master.yBodyRot);
        double scale = master.getScale();
        // 先把肘收回身侧，再抬起掌心。最后前送到原来的发射点，圆锯仍按该点预判。
        boolean high = charge.kind() == PrimeVortexProjectile.Kind.SINGULARITY;
        double drop = high ? 4.5 : 8.5;
        Vec3 tucked = master.getBoundingBox().getCenter().add(side.scale(7.5 * scale))
                .add(forward.scale(1.5 * scale)).add(0, -drop * scale - getBbHeight() * 0.5, 0);
        int remaining = charge.ticksUntilLaunch();
        var timing = charge.settings();
        int age = timing.castTicks() - remaining;
        if (age < timing.windupTicks()) {
            double retract = Math.min(1, 1.5 * age / timing.windupTicks());
            return carried.lerp(tucked, retract * retract * (3 - 2 * retract));
        }
        double lift = Mth.clamp((timing.formationTicks() - remaining) / (timing.formationTicks() * 0.55), 0, 1);
        // 提前三刻完成前送，给关节留出跟上发射点的时间。
        double thrustTicks = timing.thrustTicks();
        double thrust = Mth.clamp(1 - (remaining - 3) / thrustTicks, 0, 1);
        Vec3 raised = release.subtract(forward.scale(2.8 * scale)).add(side.scale(1.2 * scale));
        if (!high) raised = raised.add(0, 2.5 * scale, 0);
        return tucked.lerp(raised, lift * lift * (3 - 2 * lift)).lerp(release, thrust * thrust * (3 - 2 * thrust));
    }

    private Vec3 weaponCenter() {
        return position().add(0, getBbHeight() * 0.5, 0);
    }

    private void updateArmBounds(SkeletronPrime master) {
        Vec3 origin = master.getBoundingBox().getCenter();
        double scale = master.getScale();
        previousRotation = rotation;
        if (level().isClientSide) {
            if (rotationDirty || rotation == null) rotation = readRotation();
        } else {
            Vec3 goal = weaponCenter().subtract(origin).scale(1 / scale);
            SkeletronPrimeArmPose pose = SkeletronPrimeArmPose.of(Vec3.ZERO, goal, this, master, 1);
            double precision = sawStroke == null ? 0 : sawStroke.precision(sawTick);
            rotation = pose.advance(dynamics, Vec3.ZERO, this, master, precision);
            entityData.set(UPPER_ROTATION, PrimeArmRotation.pack(rotation.upper()));
            entityData.set(LOWER_ROTATION, PrimeArmRotation.pack(rotation.lower()));
            entityData.set(HAND_ROTATION, PrimeArmRotation.pack(rotation.hand()));
        }
        if (previousRotation == null) previousRotation = rotation;
        currentFrame = SkeletronPrimeArmPose.frame(Vec3.ZERO, this, master.yBodyRot, rotation, 1);
        currentFrame.updateBounds(this, origin, scale);
    }

    private PrimeArmRotation readRotation() {
        rotationDirty = false;
        return new PrimeArmRotation(PrimeArmRotation.unpack(entityData.get(UPPER_ROTATION)),
                PrimeArmRotation.unpack(entityData.get(LOWER_ROTATION)), PrimeArmRotation.unpack(entityData.get(HAND_ROTATION)));
    }

    private void moveTowards(Vec3 anchor, Vec3 carried, double speed) {
        Vec3 step = anchor.subtract(carried).scale(ARM_TRACKING_RESPONSE);
        if (step.lengthSqr() > speed * speed) step = step.normalize().scale(speed);
        step = getDeltaMovement().lerp(step, ARM_STEERING);
        setDeltaMovement(step);
        setPos(carried.add(step));
    }

    private SkeletronPrimeArmPose.WeaponPose weaponPose(SkeletronPrime master) {
        if (currentFrame == null) updateArmBounds(master);
        return currentFrame.weapon();
    }

    private Vec3 aimOrigin(SkeletronPrime master) {
        return switch (getArmType()) {
            case VICE, CANNON -> muzzle(master);
            default -> skillWeaponPosition(master);
        };
    }

    private void turnToFormation(SkeletronPrime master) {
        Vec3 forward = Vec3.directionFromRotation(master.headPitch(1), master.yBodyRot);
        turnWeaponTowards(forward);
    }

    private void turnWeaponTowards(Vec3 desired) {
        if (desired.lengthSqr() < 1.0E-14) return;
        LibEntityUtils.turnEntityTowards(this, desired, TURN_SPEED, 0);
        float pitch = getXRot();
        float target = (float) (Mth.atan2(-desired.y, desired.horizontalDistance()) * Mth.RAD_TO_DEG);
        float error = target - pitch;
        // 大角度先加速，接近目标时减速。目标换边时先消掉旧方向的速度。
        float desiredVelocity = Mth.clamp(error * 0.55F, -TURN_SPEED, TURN_SPEED);
        pitchVelocity = Mth.approach(pitchVelocity, desiredVelocity, PITCH_ACCELERATION);
        float nextPitch = Mth.clamp(pitch + pitchVelocity, -90, 90);
        if (Math.abs(error) < 0.025F || error * (target - nextPitch) <= 0) {
            nextPitch = target;
            pitchVelocity = 0;
        } else if (Math.abs(nextPitch) >= 90) {
            pitchVelocity = 0;
        }
        setXRot(nextPitch);
    }

    private boolean canAimPastHead(SkeletronPrime master, LivingEntity target) {
        if (master.isSpinning() || master.isInsideHeadClearance(target)) return false;
        // 用稳定的腕部目标判断是否继续瞄准，避免结果随武器正在转动的姿态来回切换。
        Vec3 origin = weaponCenter();
        AABB head = master.getBoundingBox().inflate(0.2 * master.getScale());
        return !head.contains(origin) && head.clip(origin, target.getBoundingBox().getCenter()).isEmpty();
    }

    private Vec3 aimAt(SkeletronPrime master, LivingEntity target, Vec3 origin) {
        Vec3 center = target.getBoundingBox().getCenter();
        if (getArmType() == CANNON) {
            Vec3 motion = target.position().subtract(new Vec3(target.xo, target.yo, target.zo));
            return PrimeCannonballProjectile.predictDirection(master, origin, center, motion);
        }
        if (sweepCenter != null && !master.isCastingArmSkill()) {
            double t = 1 - (double) activeTicks / balance.beamDuration();
            center = sweepCenter.add(sweepSide.scale(8 * Math.sin(t * Mth.TWO_PI)));
        }
        return center.subtract(origin).normalize();
    }

    private void sweepSaw(SkeletronPrime master, Vec3 previousWeapon, boolean secondPhase) {
        // 回推上一刻实际锯头位置，把肘腕转动也算进扫掠判定。
        Vec3 previous = position().add(previousWeapon.subtract(skillWeaponPosition(master)));
        for (Entity entity : SweptContactAttack.findTargets(this, previous, 0,
                SweptContactAttack.DEFAULT_MAX_SWEEP_DISTANCE,
                hit -> hit instanceof LivingEntity living && LibEntityUtils.canMobHit(master, living))) {
            if (entity instanceof LivingEntity victim && hitSaw(master, victim, secondPhase, true)) {
                contactCooldown = balance.sawContactInterval();
                break;
            }
        }
    }

    private boolean hitSaw(SkeletronPrime master, LivingEntity victim, boolean armorBreak, boolean report) {
        if (!victim.hurt(damageSources().mobAttack(master), attackDamage())) return false;
        if (armorBreak)
            victim.addEffect(new MobEffectInstance(ModEffects.BROKEN_ARMOR, balance.armorBreakDuration()), master);
        if (report) master.reportArmHit(SAW, victim);
        return true;
    }

    private void fireBeam(SkeletronPrime master, ServerLevel server, Vec3 direction, @Nullable PrimeVortexProjectile lens, int age) {
        boolean damage = age % balance.beamDamageInterval() == 0;
        if (!damage && (age & 1) != 0) return;
        float pulse = 0.5F + 0.5F * Mth.cos(age * Mth.TWO_PI / 16);
        double radius = 0.18 + 0.55 * pulse * pulse;
        DustParticleOptions beam = new DustParticleOptions(BEAM_PARTICLE.getColor(), (float) (radius * 3));
        Vec3 start = muzzle(master);
        double remaining = balance.beamRange();
        while (remaining > 0) {
            double step = remaining;
            boolean absorbed = false;
            if (lens != null) {
                double distance = lens.position().distanceTo(start);
                double core = lens.lensRadius();
                if (distance <= core) return;
                // 越靠近视界步长越短。只改变切线方向，光束的总长度不变。
                step = Math.min(remaining, Mth.clamp((distance - core) * 0.22, 0.35, 3));
                direction = lens.bendLight(start, direction, step);
                double travel = lens.lightTravel(start, direction, step);
                absorbed = travel < step;
                step = travel;
                if (step <= 0) return;
            }
            Vec3 limit = start.add(direction.scale(step));
            var block = level().clip(new ClipContext(start, limit, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
            Vec3 end = block.getLocation();
            double nearest = start.distanceToSqr(end);
            LivingEntity first = null;
            for (LivingEntity candidate : level().getEntitiesOfClass(LivingEntity.class, new AABB(start, end).inflate(radius),
                    entity -> LibEntityUtils.canMobHit(master, entity))) {
                AABB box = candidate.getBoundingBox().inflate(radius);
                Vec3 hit = box.contains(start) ? start : box.clip(start, end).orElse(null);
                if (hit != null && start.distanceToSqr(hit) < nearest) {
                    first = candidate;
                    nearest = start.distanceToSqr(hit);
                }
            }
            double length = Math.sqrt(nearest);
            Vec3 tip = start.add(direction.scale(length));
            int count = Math.max(1, Mth.ceil(length * 2));
            for (int i = 0; i < count; i++) {
                Vec3 point = start.lerp(tip, (double) i / count);
                server.sendParticles(beam, point.x, point.y, point.z, 1, 0, 0, 0, 0);
            }
            if (first != null) {
                if (damage && first.hurt(damageSources().mobAttack(master), attackDamage()))
                    master.reportArmHit(LASER, first);
                return;
            }
            if (absorbed || block.getType() != HitResult.Type.MISS) return;
            start = end;
            remaining -= step;
        }
    }

    private float attackDamage() {
        return (float) getAttributeValue(Attributes.ATTACK_DAMAGE);
    }

    private void emitHurtSparks() {
        if (!level().isClientSide && tickCount - lastSparkTick >= SPARK_INTERVAL) {
            lastSparkTick = tickCount;
            level().broadcastEntityEvent(this, HURT_SPARK_EVENT);
        }
    }

    /// 与 ARM_TYPE 顺序一致，各机械臂独立登记生命、攻击和防御。
    public enum ArmRole {
        /// 激光臂，执行远程激光攻击。
        LASER,
        /// 锯臂，执行近距离切割攻击。
        SAW,
        /// 黑洞臂，执行吸引和抓取。
        VICE,
        /// 炮臂，发射爆炸弹。
        CANNON
    }

    /// @param laserInterval      悬浮时激光臂的单发间隔，单位为刻。
    /// @param cannonInterval     悬浮时炮臂的发射间隔，单位为刻。
    /// @param beamDuration       二阶段一次持续激光的照射时长，单位为刻。
    /// @param beamRange          持续激光的最大长度，单位为格。
    /// @param vortexCooldown     黑洞消失后到下次启动的冷却，单位为刻。
    /// @param sawContactInterval 链锯两次接触伤害之间的最短间隔，单位为刻。
    /// @param armorBreakDuration 链锯命中施加破甲的时间，单位为刻。
    /// @param armSpeed           悬浮状态的机械臂移动速度上限，单位为格/刻。
    /// @param spinArmSpeed       旋转状态的机械臂移动速度上限，单位为格/刻。
    /// @param beamCooldown       扫射结束到下次扫射的冷却，期间仍可发射激光弹。
    /// @param beamDamageInterval 持续激光相邻两次伤害判定的间隔，单位为刻。
    /// @param sawCycle           两轮连斩起手之间的最短间隔，单位为刻。
    /// @param sawDuration        三段连斩共用的挥击时长，单位为刻，不含前摇和收招。
    public record Balance(
            int laserInterval, int cannonInterval, int beamDuration, double beamRange,
            int vortexCooldown,
            int sawContactInterval, int armorBreakDuration, double armSpeed, double spinArmSpeed,
            int beamCooldown, int beamDamageInterval,
            int sawCycle, int sawDuration
    ) implements CreatureAttributeBuilder.BossBalance {}

    /// 锯心的世界坐标。蓄力结束时锁定落点，随后沿弧线挥过目标。
    private record SawStroke(Vec3 start, Vec3 raised, Vec3 impact, Vec3 followThrough, int windup,
                             int strike, int recovery) {
        // 起手末段逐渐收紧锯心的轨迹，越过目标后再放松，避免出手那一刻突然跳到落点。
        double precision(int tick) {
            if (tick < windup) return smooth(Math.max(0, 1 - (windup - tick) / 5.0));
            return 1 - smooth(Math.clamp((tick - windup - strike) / 5.0, 0, 1));
        }

        Vec3 sample(int tick, Vec3 formation, Vec3 forward) {
            if (windup > 0 && tick <= windup)
                return arc(start, raised, forward, (double) tick / windup);
            double progress = (double) (tick - windup) / strike;
            if (progress <= 1) {
                progress = smooth(progress);
                // 二次曲线在中点穿过锁定的命中位置。
                Vec3 control = impact.scale(2).subtract(raised.add(followThrough).scale(0.5));
                return raised.lerp(control, progress).lerp(control.lerp(followThrough, progress), progress);
            }
            return arc(followThrough, formation, forward, Math.min(1, (double) (tick - windup - strike) / recovery));
        }

        // 从下方收回时先向前绕开肩轴，避免锯心穿过肘部的最小可达距离。
        private static Vec3 arc(Vec3 start, Vec3 end, Vec3 forward, double progress) {
            double t = smooth(progress);
            double lift = Math.min(7, start.distanceTo(end) * 0.34);
            return start.lerp(end, t).add(forward.scale(4 * t * (1 - t) * lift));
        }

        private static double smooth(double t) {
            return t * t * (3 - 2 * t);
        }
    }
}
