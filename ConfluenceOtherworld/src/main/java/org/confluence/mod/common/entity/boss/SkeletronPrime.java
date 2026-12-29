package org.confluence.mod.common.entity.boss;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.confluence.lib.util.LibDateUtils;
import org.confluence.lib.util.LibEntityUtils;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.data.saved.KillBoard;
import org.confluence.mod.common.entity.ai.SweptContactAttack;
import org.confluence.mod.common.entity.ai.bt.BTNode;
import org.confluence.mod.common.entity.ai.bt.BTRoot;
import org.confluence.mod.common.entity.ai.bt.leaf.WaitAction;
import org.confluence.mod.common.entity.monster.CreatureAttributeBuilder;
import org.confluence.mod.common.entity.projectile.PrimeVortexProjectile;
import org.confluence.mod.common.init.ModEffects;
import org.confluence.mod.common.init.ModSecretSeeds;
import org.confluence.mod.common.init.ModSoundEvents;
import org.confluence.mod.common.init.entity.BossEntities;
import org.confluence.mod.common.item.common.TreasureBagItem;
import org.confluence.mod.network.s2c.BossBarSyncPacketS2C.Health;
import org.confluence.mod.util.AchievementUtils;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import org.mesdag.particlestorm.data.molang.MolangExp;
import org.mesdag.particlestorm.particle.MolangParticleEngine;
import org.mesdag.particlestorm.particle.ParticleEmitter;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/// 夜间交替悬浮和旋转，连续命中及阶段切换由本体在服务端统一结算。
public class SkeletronPrime extends MechanicalBoss {
    /// 停止追击时每刻保留的速度比例。
    private static final double IDLE_DRAG = 0.85;
    /// 悬浮目标与玩家脚底的高度差，单位为格。
    private static final double HOVER_HEIGHT = 10;
    /// 将剩余追踪距离换算成悬浮期望速度的比例。
    private static final double HOVER_RESPONSE = 0.09;
    /// 每刻从当前速度向悬浮期望速度插值的比例。
    private static final double HOVER_STEERING = 0.16;
    /// 超出此距离先追上目标，已经开始的挥击仍然正常收招。
    private static final double PURSUIT_DISTANCE = 48;
    /// 四臂全毁后，两次旋转之间只留 1.5 秒调整位置。
    private static final int HEAD_ONLY_RECOVERY = 30;
    /// 普通模式旋转时从这个距离开始加速，贴近玩家后恢复基础速度。
    private static final double SPIN_ACCELERATION_DISTANCE = 10;
    /// 组合技激光在抛出玩家前提前发射的刻数。
    private static final int GRAB_LASER_LEAD = 10;
    /// 抓取结束向外抛出的速度，单位为格/刻。
    private static final double THROW_SPEED = 1.35;
    /// 抛出时追加的向上速度，单位为格/刻。
    private static final double THROW_LIFT = 0.35;

    public static final ResourceLocation PHASE_TWO_BAR = Confluence.asResource("skeletron_prime_phase2");
    public static final ResourceLocation TRANSITION_BAR = Confluence.asResource("skeletron_prime_transition");
    // 血条转阶段图集的帧数。
    public static final int TRANSITION_BAR_FRAMES = 21;
    // 血条转阶段每帧的播放时长，单位为毫秒。
    public static final int TRANSITION_BAR_FRAME_MILLIS = 65;
    // 完整播放血条转阶段所需的服务端刻数。
    private static final int BAR_TRANSITION_TICKS = (TRANSITION_BAR_FRAMES * TRANSITION_BAR_FRAME_MILLIS + 49) / 50;
    /// 四个低位分别对应四条机械臂；掩码全置一表示所有机械臂均已摧毁。
    private static final int ARM_COUNT = 4;
    /// 全部机械臂损毁时的位掩码。
    private static final int ALL_ARMS_DESTROYED = (1 << ARM_COUNT) - 1;
    /// 实体注册采用的默认悬浮时长，单位为刻。
    public static final int HOVER_TICKS = 200;
    /// 实体注册采用的默认旋转时长，单位为刻。
    public static final int SPIN_TICKS = 133;
    /// 旋转追击的默认速度，单位为格/刻。
    public static final double SPIN_SPEED = 0.8;
    /// 白昼狂暴追击的默认速度，单位为格/刻。
    public static final double ENRAGED_SPEED = 2.0;
    /// 旋转接触命中的默认间隔，单位为刻。
    public static final int CONTACT_INTERVAL = 20;
    private static final EntityDataAccessor<Boolean> SINGULARITY_SEQUENCE = SynchedEntityData.defineId(SkeletronPrime.class, EntityDataSerializers.BOOLEAN);

    public boolean isSpinning() {
        return entityData.get(DATA_SPINNING);
    }

    public boolean drilling() {
        return entityData.get(DRILL_START) >= 0;
    }

    public Vec3 drillAxis() {
        return new Vec3(entityData.get(DRILL_AXIS));
    }

    public float drillAge(float partialTick) {
        return Math.max(0, level().getGameTime() - entityData.get(DRILL_START) - 1 + partialTick);
    }

    boolean drillStriking() {
        if (!drilling()) return false;
        float age = drillAge(1);
        return age >= PrimeDrill.LAUNCH && age < PrimeDrill.BRAKE;
    }

    void drillContact(SkeletronPrimeArm arm, Vec3 previousCenter) {
        if (contactCooldown > 0 || !drillStriking()) return;
        Vec3 previous = arm.position().add(previousCenter.subtract(arm.getBoundingBox().getCenter()));
        for (Entity victim : SweptContactAttack.findTargets(arm, previous, 0, SweptContactAttack.DEFAULT_MAX_SWEEP_DISTANCE,
                entity -> entity instanceof LivingEntity living && living.canBeSeenAsEnemy() && canAttack(living))) {
            if (victim.hurt(damageSources().mobAttack(this), (float) getAttributeValue(Attributes.ATTACK_DAMAGE))) {
                this.contactCooldown = stateParameters(appliedState).attackIntervalOr(CONTACT_INTERVAL);
                return;
            }
        }
    }

    public boolean singularitySequence() {return entityData.get(SINGULARITY_SEQUENCE);}

    void setSingularitySequence(boolean active) {entityData.set(SINGULARITY_SEQUENCE, active);}

    private static final EntityDataAccessor<Float> HEAD_YAW_OFFSET = SynchedEntityData.defineId(SkeletronPrime.class, EntityDataSerializers.FLOAT);
    private float previousHeadYawOffset;
    private float renderedHeadYawOffset;

    public float headYawOffset(float partialTick) {
        return level().isClientSide ? Mth.lerp(partialTick, previousHeadYawOffset, renderedHeadYawOffset)
                : entityData.get(HEAD_YAW_OFFSET);
    }

    private static final EntityDataAccessor<Float> HEAD_PITCH = SynchedEntityData.defineId(SkeletronPrime.class, EntityDataSerializers.FLOAT);
    private float previousHeadPitch;
    private float renderedHeadPitch;

    public float headPitch(float partialTick) {
        return level().isClientSide ? Mth.lerp(partialTick, previousHeadPitch, renderedHeadPitch) : entityData.get(HEAD_PITCH);
    }

    private static final int TRANSITION_TICKS = 20;
    private static final EntityDataAccessor<Long> TRANSITION_START = SynchedEntityData.defineId(SkeletronPrime.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Float> TRANSITION_RADIUS = SynchedEntityData.defineId(SkeletronPrime.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> SECOND_PHASE = SynchedEntityData.defineId(SkeletronPrime.class, EntityDataSerializers.BOOLEAN);
    private static final String DESTROYED_ARMS_TAG = "DestroyedArms";
    private static final String ARM_HEALTH_TAG = "ArmHealth";
    private static final String COMBAT_CYCLE_TAG = "CombatCycle";

    private static final EntityDataAccessor<Integer> MARKED_PLAYER = SynchedEntityData.defineId(SkeletronPrime.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> DRILL_START = SynchedEntityData.defineId(SkeletronPrime.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Vector3f> DRILL_AXIS = SynchedEntityData.defineId(SkeletronPrime.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Boolean> DATA_SPINNING = SynchedEntityData.defineId(SkeletronPrime.class, EntityDataSerializers.BOOLEAN);

    private final Balance balance = bossBalance(Balance.class);
    private final SkeletronPrimeArm[] arms = new SkeletronPrimeArm[ARM_COUNT];
    private final float[] armHealth = {-1.0F, -1.0F, -1.0F, -1.0F};
    private final float[] armMaxHealth = new float[ARM_COUNT];
    private CombatState appliedState;
    private boolean dayEnraged;
    private int destroyedArms;
    private int combatCycle;
    private int barTransitionTicks;
    private int contactCooldown;
    private boolean distributingDamage;
    private int previousArm = -1;
    private int previousHitTick;
    private int pursuitTarget = -1;
    private Vec3 previousTargetCenter = Vec3.ZERO;
    private double escapeSpeed;
    private LivingEntity previousVictim;
    private ServerPlayer grabbed;
    private MobEffectInstance grabEffect;
    private Vec3 grabPosition;
    private int grabUntil;
    private boolean grabLaserPending;
    private ServerPlayer marked;
    private PrimeVortexProjectile activeVortex;

    boolean canStartSingularity(LivingEntity target) {
        return marked == null && grabbed == null && canLaunchVortex(PrimeVortexProjectile.Kind.SINGULARITY) && !isInsideHeadClearance(target)
                && distanceToSqr(target) <= balance.castRange() * balance.castRange();
    }

    boolean inAttackRange(LivingEntity target) {
        return distanceToSqr(target) <= PURSUIT_DISTANCE * PURSUIT_DISTANCE;
    }

    public @Nullable PrimeVortexProjectile laserLens() {
        if (!hasActiveVortex() || activeVortex.forming() || activeVortex.implosionScale(0) <= 0)
            return null;
        return activeVortex;
    }

    PrimeVortexProjectile.ArmVortex armVortex() {
        return balance.armVortex();
    }

    PrimeVortexProjectile.Vortex singularitySettings() {
        return balance.singularity().vortex();
    }

    boolean hasActiveVortex() {
        return activeVortex != null && !activeVortex.isRemoved();
    }

    /// 标记是普通黑洞命中后的连招，可接替该弹体。其他招式都要等黑洞臂收招。
    public boolean canLaunchVortex(PrimeVortexProjectile.Kind kind) {
        SkeletronPrimeArm vice = liveArm(SkeletronPrimeArm.VICE);
        if (vice == null) return false;
        if (kind == PrimeVortexProjectile.Kind.MARK_VORTEX) {
            return !hasActiveVortex() || activeVortex.kind() == PrimeVortexProjectile.Kind.ARM_VORTEX;
        }
        return !hasActiveVortex() && vice.vortexReady();
    }

    public void replaceVortex(@Nullable PrimeVortexProjectile vortex) {
        if (activeVortex != null && activeVortex != vortex) activeVortex.discard();
        activeVortex = vortex;
    }

    @Nullable PrimeVortexProjectile chargingVortex() {
        return hasActiveVortex() && activeVortex.forming() ? activeVortex : null;
    }

    void beginVortexSkill() {
        clearMark();
        setSingularitySequence(true);
    }

    Vec3 skillFormationOffset(int role) {
        return skills.formationOffset(role);
    }

    private final SkeletronPrimeSkills skills = new SkeletronPrimeSkills(this);

    @Nullable Vec3 skillArmTarget(int role) {return skills.armTarget(role);}

    boolean isCastingArmSkill() {return skills.isCasting();}

    private int markUntil;

    /// 有效受击时通知客户端生成机械火花的实体事件编号。
    private static final byte HURT_SPARK_EVENT = 72;
    /// 同一部位两次火花之间的最短间隔，单位 tick。
    private static final int HURT_SPARK_INTERVAL = 3;
    private int lastSparkTick = -HURT_SPARK_INTERVAL;

    public SkeletronPrime(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        setNoGravity(true);
        noPhysics = true;
        xpReward = 2500;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(SINGULARITY_SEQUENCE, false);
        entityData.define(HEAD_PITCH, 0.0F);
        entityData.define(HEAD_YAW_OFFSET, 0.0F);
        entityData.define(DATA_SPINNING, false);
        entityData.define(DRILL_START, -1L);
        entityData.define(DRILL_AXIS, new Vector3f(0, 0, 1));
        entityData.define(TRANSITION_START, -1L);
        entityData.define(TRANSITION_RADIUS, 0.0F);
        entityData.define(SECOND_PHASE, false);
        entityData.define(MARKED_PLAYER, -1);
    }

    /// 行为树只维持调度生命周期，实际阶段状态由服务端 tick 的单一计时源控制。
    @Override
    protected BTRoot createBT() {
        return new BTRoot() {
            @Override
            protected BTNode createTree() {
                return new WaitAction(20);
            }
        };
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            previousHeadYawOffset = renderedHeadYawOffset;
            renderedHeadYawOffset = Mth.approach(renderedHeadYawOffset, entityData.get(HEAD_YAW_OFFSET), TRACKING_TURN);
            previousHeadPitch = renderedHeadPitch;
            renderedHeadPitch = Mth.approach(renderedHeadPitch, entityData.get(HEAD_PITCH), TRACKING_TURN);
            return;
        }
        if (!isAlive()) return;
        if (barTransitionTicks > 0) barTransitionTicks--;
        if (isTransitioning()) {
            setDeltaMovement(Vec3.ZERO);
            long age = level().getGameTime() - entityData.get(TRANSITION_START);
            if (age >= TRANSITION_TICKS / 2 && !isSecondPhase()) {
                entityData.set(SECOND_PHASE, true);
            }
            if (age < TRANSITION_TICKS) return;
            entityData.set(TRANSITION_START, -1L);
        }
        if (isParalyzed()) {
            setSpinning(false);
            clearCombatActions();
            return;
        }
        ensureArms();
        int lostArmThreshold = selectByDifficulty(ARM_COUNT + 1, balance.expertArmLoss(), balance.masterArmLoss(), balance.masterArmLoss());
        if (!isSecondPhase() && (getEncounterProgress() < balance.phaseTwoHealth() || Integer.bitCount(destroyedArms) >= lostArmThreshold)) {
            clearCombatActions();
            combatCycle = 0;
            setDeltaMovement(Vec3.ZERO);
            float radius = getBbWidth();
            Vec3 center = getBoundingBox().getCenter();
            for (SkeletronPrimeArm arm : arms) {
                if (arm != null && arm.isAlive()) {
                    double reach = center.distanceTo(arm.getBoundingBox().getCenter()) + arm.getBoundingBox().getSize();
                    radius = Math.max(radius, (float) reach);
                }
            }
            entityData.set(TRANSITION_RADIUS, radius);
            entityData.set(TRANSITION_START, level().getGameTime());
            barTransitionTicks = BAR_TRANSITION_TICKS;
            return;
        }
        LivingEntity target = getTarget();
        if (target != null && target.isAlive()) updatePursuit(target);
        // 等待坍缩结束再追击。多人战斗中，仍在黑洞附近的玩家可以继续承受牵引。
        if (skills.waitingForVortex() && hasActiveVortex()) {
            setSpinning(false);
            activeVortex.checkEscape(this, balance.escapeRange());
            lookAtVortex(activeVortex.position());
            setDeltaMovement(Vec3.ZERO);
            return;
        }
        if (target == null || !target.isAlive()) {
            clearCombatActions();
            LivingEntity observer = findVisualObserver();
            if (observer != null) faceTarget(observer);
            else recenterHeadYaw();
            setSpinning(false);
            updateStateAttributes(CombatState.HOVERING);
            setDeltaMovement(getDeltaMovement().scale(IDLE_DRAG));
            previousVictim = null;
            return;
        }

        dayEnraged |= LibDateUtils.isDay(level());
        int hoverTicks = hoverDuration();
        int spinTicks = spinDuration();
        int nextCycle = (combatCycle + 1) % (hoverTicks + spinTicks);
        // 已经起手的组合技先完成，再进入头部旋转阶段，避免劈砍和冲撞同时抢占姿态。
        boolean casting = skills.isCasting();
        double distance = distanceTo(target);
        // 远距离只暂停有臂阶段的起手计时，不能打断已经开始的旋转。
        boolean pursuing = destroyedArms != ALL_ARMS_DESTROYED && combatCycle < hoverTicks && distance > PURSUIT_DISTANCE;
        if (!casting && !pursuing) combatCycle = nextCycle;
        boolean spinning = !casting && (dayEnraged || combatCycle >= hoverTicks);
        setSpinning(spinning);
        if (!spinning) {
            if (!casting) faceTarget(target);
            skills.tick(target);
            if (skills.isCasting()) {
                Vec3 look = skills.vortexLookPosition();
                if (look != null) lookAtVortex(look);
                setDeltaMovement(Vec3.ZERO);
                return;
            }
            tickCombos();
        } else if (!drilling()) {
            faceTarget(target);
        }
        updateStateAttributes(dayEnraged ? CombatState.ENRAGED : spinning ? CombatState.SPINNING : CombatState.HOVERING);
        if (spinning) {
            if (marked != null && tickCount >= markUntil) clearMark();
            if (!tickDrill(target, dayEnraged ? Integer.MAX_VALUE : hoverTicks + spinTicks - combatCycle)) {
                updateSpinningMovement(target, dayEnraged);
            }
            damageContactTargets();
        } else if (destroyedArms == ALL_ARMS_DESTROYED) {
            // 收招时只在近处拉开间距，远处继续跟进。
            Vec3 offset = target.getBoundingBox().getCenter().subtract(getBoundingBox().getCenter());
            double speed = Mth.clamp((offset.length() - 7) * 0.24, -balance.hoverSpeed(), balance.speedAt(distance));
            if (offset.length() > 7) speed = Math.max(speed, escapeSpeed);
            setDeltaMovement(offset.normalize().scale(speed));
        } else {
            // 圆锯就绪时压低高度，给远程臂保留朝前射击的空间。
            SkeletronPrimeArm saw = liveArm(SkeletronPrimeArm.SAW);
            boolean closing = saw != null && saw.wantsMelee() && inAttackRange(target);
            Vec3 front = Vec3.directionFromRotation(0, yBodyRot);
            Vec3 goal = target.getBoundingBox().getCenter().subtract(front.scale(closing ? 10 : 17))
                    .add(0, closing ? 0 : HOVER_HEIGHT * 0.5, 0);
            Vec3 offset = goal.subtract(getBoundingBox().getCenter());
            Vec3 desired = offset.scale(closing ? 0.28 : HOVER_RESPONSE);
            double speed = closing ? balance.chaseSpeed() : balance.speedAt(distance);
            if (desired.lengthSqr() > speed * speed) desired = desired.normalize().scale(speed);
            setDeltaMovement(getDeltaMovement().lerp(desired, closing ? 0.38 : HOVER_STEERING));
        }
    }

    private int hoverDuration() {
        int duration = Math.max(1, stateParameters(CombatState.HOVERING).durationOr(HOVER_TICKS));
        return destroyedArms == ALL_ARMS_DESTROYED ? Math.min(duration, HEAD_ONLY_RECOVERY) : duration;
    }

    private int spinDuration() {
        return Math.max(1, stateParameters(CombatState.SPINNING).durationOr(SPIN_TICKS));
    }

    public boolean isTransitioning() {
        return entityData.get(TRANSITION_START) >= 0;
    }

    public float transitionProgress(float partialTick) {
        return Mth.clamp((level().getGameTime() - entityData.get(TRANSITION_START) + partialTick) / TRANSITION_TICKS, 0.0F, 1.0F);
    }

    public float transitionRadius() {
        return entityData.get(TRANSITION_RADIUS);
    }

    public boolean isSecondPhase() {
        return entityData.get(SECOND_PHASE);
    }

    private static final double HEAD_AIM_CLEARANCE = 1.1;

    boolean isInsideHeadClearance(LivingEntity target) {
        return getBoundingBox().inflate(HEAD_AIM_CLEARANCE * getScale()).intersects(target.getBoundingBox());
    }

    public void reportArmHit(int arm, LivingEntity victim) {
        if (!(victim instanceof ServerPlayer player) || !player.isAlive() || !isAlive()
                || isParalyzed() || isSpinning() || skills.isCasting()) return;
        boolean combo = previousArm == SkeletronPrimeArm.VICE && arm != SkeletronPrimeArm.VICE
                && previousVictim == victim && tickCount - previousHitTick <= balance.comboWindowTicks()
                && liveArm(SkeletronPrimeArm.VICE) != null && liveArm(arm) != null;
        previousVictim = combo ? null : victim;
        previousArm = arm;
        previousHitTick = tickCount;
        if (combo && arm == SkeletronPrimeArm.CANNON) {
            if (marked != null) return;
            SkeletronPrimeArm vice = liveArm(SkeletronPrimeArm.VICE);
            if (vice == null) return;
            if (PrimeVortexProjectile.form(this, PrimeVortexProjectile.Kind.MARK_VORTEX, player) == null)
                return;
            marked = player;
            entityData.set(MARKED_PLAYER, player.getId());
            markUntil = tickCount + balance.armVortex().vortex().castTicks() + balance.markTicks();
        } else if (combo || arm == SkeletronPrimeArm.VICE && isSecondPhase()) {
            if (grabbed != null) {
                if (combo && grabbed == player && arm == SkeletronPrimeArm.LASER)
                    this.grabLaserPending = true;
                return;
            }
            if (player.hasEffect(ModEffects.WEBBED.get())) return;
            MobEffectInstance effect = new MobEffectInstance(ModEffects.WEBBED.get(), balance.grabTicks());
            if (player.addEffect(effect, this)) {
                grabEffect = effect;
                grabbed = player;
                grabPosition = player.position();
                grabUntil = tickCount + balance.grabTicks();
                this.grabLaserPending = combo && arm == SkeletronPrimeArm.LASER;
            }
        }
    }

    private @Nullable SkeletronPrimeArm liveArm(int role) {
        SkeletronPrimeArm arm = getArm(role);
        return arm != null && arm.isAlive() ? arm : null;
    }

    /// 炮臂在标记结束前提前转向，给出膛预留瞄准时间。
    private static final int MARK_AIM_LEAD = 16;

    boolean hasMarkedTarget() {
        return marked != null;
    }

    boolean preparingMarkedShot() {
        return marked != null && tickCount >= markUntil - MARK_AIM_LEAD;
    }

    boolean preparingFollowup(int role) {
        return switch (role) {
            case SkeletronPrimeArm.CANNON -> preparingMarkedShot();
            case SkeletronPrimeArm.LASER ->
                    grabbed != null && grabLaserPending && grabUntil - tickCount <= GRAB_LASER_LEAD;
            default -> false;
        };
    }

    @Nullable LivingEntity weaponTarget(int role) {
        if (skills.waitingForVortex() && role != SkeletronPrimeArm.SAW) return null;
        if (skills.isCasting()) return skills.targetForArms();
        if (role == SkeletronPrimeArm.VICE && marked != null && chargingVortex() != null)
            return marked;
        if (preparingFollowup(role)) return role == SkeletronPrimeArm.CANNON ? marked : grabbed;
        return getTarget();
    }

    private void tickCombos() {
        if (marked != null) {
            SkeletronPrimeArm cannon = liveArm(SkeletronPrimeArm.CANNON);
            if (!validComboTarget(marked) || cannon == null || liveArm(SkeletronPrimeArm.VICE) == null
                    || tickCount > markUntil + MARK_AIM_LEAD * 2) {
                clearMark();
            } else if (tickCount >= markUntil && cannon.isAimedAt(this, marked)) {
                cannon.fireCannon(this, marked, true);
                clearMark();
            }
        }
        if (grabbed == null) return;
        SkeletronPrimeArm vice = liveArm(SkeletronPrimeArm.VICE);
        if (!validComboTarget(grabbed) || vice == null || !grabbed.hasEffect(ModEffects.WEBBED.get()) && tickCount < grabUntil) {
            clearGrab();
            return;
        }
        if (tickCount >= grabUntil) {
            Vec3 throwDirection = grabbed.position().subtract(vice.position()).normalize();
            grabbed.setDeltaMovement(throwDirection.scale(THROW_SPEED).add(0, THROW_LIFT, 0));
            grabbed.hurtMarked = true;
            clearGrab();
        } else {
            if (grabbed.position().distanceToSqr(grabPosition) > 0.01)
                grabbed.connection.teleport(grabPosition.x, grabPosition.y, grabPosition.z, grabbed.getYRot(), grabbed.getXRot());
            grabbed.setDeltaMovement(Vec3.ZERO);
            if (preparingFollowup(SkeletronPrimeArm.LASER)) {
                SkeletronPrimeArm laser = liveArm(SkeletronPrimeArm.LASER);
                if (laser != null && laser.isAimedAt(this, grabbed)) {
                    laser.fireLaser(this, grabbed, balance.grabLaserDamageMultiplier(), false);
                    this.grabLaserPending = false;
                }
            }
        }
    }

    private void clearMark() {
        marked = null;
        entityData.set(MARKED_PLAYER, -1);
        if (activeVortex != null) activeVortex.endMark();
    }

    private void clearCombatActions() {
        this.pursuitTarget = -1;
        setSpinning(false);
        skills.tick(null);
        clearGrab();
        clearMark();
        replaceVortex(null);
        previousVictim = null;
    }

    private void clearGrab() {
        if (grabbed != null && grabbed.getEffect(ModEffects.WEBBED.get()) == grabEffect)
            grabbed.removeEffect(ModEffects.WEBBED.get());
        this.grabLaserPending = false;
        this.grabbed = null;
        grabEffect = null;
    }

    private boolean validComboTarget(ServerPlayer player) {
        return player.isAlive() && !player.isRemoved() && player.level() == level() && canAttack(player);
    }

    public int getMarkedPlayerId() {
        return entityData.get(MARKED_PLAYER);
    }

    public boolean canBombDestroyBlocks() {
        return isFtw() && level() instanceof ServerLevel serverLevel
                && !ModSecretSeeds.CELEBRATIONMK10.match(serverLevel)
                && level().getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING);
    }

    private boolean tickDrill(LivingEntity target, int remaining) {
        for (SkeletronPrimeArm arm : arms) {
            if (arm == null || !arm.isAlive()) {
                entityData.set(DRILL_START, -1L);
                return false;
            }
        }
        if (drilling() && drillAge(1) >= PrimeDrill.DURATION) {
            if (remaining < PrimeDrill.DURATION) {
                setDeltaMovement(getDeltaMovement().scale(0.65));
                return true;
            }
            entityData.set(DRILL_START, -1L);
        }
        if (!drilling()) {
            if (remaining < PrimeDrill.DURATION) return false;
            Vec3 direction = target.getBoundingBox().getCenter().subtract(getBoundingBox().getCenter());
            if (direction.lengthSqr() < 0.01) return false;
            entityData.set(DRILL_AXIS, direction.normalize().toVector3f());
            entityData.set(DRILL_START, level().getGameTime());
            faceCombatDirection(direction, 180, 180);
        }
        Vec3 axis = drillAxis();
        recenterHeadYaw();
        lookPitch(axis);
        float age = drillAge(1);
        if (age < PrimeDrill.LAUNCH) {
            setDeltaMovement(axis.scale(-0.65 * (1 - age / PrimeDrill.LAUNCH)));
        } else if (age < PrimeDrill.BRAKE) {
            double speed = stateParameters(appliedState).behavior().chargeSpeedOr(SPIN_SPEED);
            setDeltaMovement(axis.scale(Math.max(balance.drillSpeed(), speed * 1.6)));
        } else {
            setDeltaMovement(getDeltaMovement().scale(0.65));
        }
        return true;
    }

    private void updatePursuit(LivingEntity target) {
        // 服务端玩家的速度不一定包含飞行位移，按连续两刻的位置计算远离头部的分量。
        Vec3 center = target.getBoundingBox().getCenter();
        Vec3 movement = center.subtract(previousTargetCenter);
        if (pursuitTarget != target.getId() || movement.lengthSqr() > 64) {
            this.escapeSpeed = 0;
        } else {
            Vec3 axis = center.subtract(getBoundingBox().getCenter()).normalize();
            this.escapeSpeed = Mth.lerp(0.4, escapeSpeed, Mth.clamp(movement.dot(axis), 0, balance.catchUpSpeed() * 2));
        }
        this.pursuitTarget = target.getId();
        this.previousTargetCenter = center;
    }

    private void updateSpinningMovement(LivingEntity target, boolean enraged) {
        Vec3 offset = target.getBoundingBox().getCenter().subtract(getBoundingBox().getCenter());
        double distance = offset.length();
        double speed = stateParameters(enraged ? CombatState.ENRAGED : CombatState.SPINNING)
                .behavior().chargeSpeedOr(enraged ? ENRAGED_SPEED : SPIN_SPEED);
        if (enraged) {
            if (distance > PURSUIT_DISTANCE) speed = Math.max(speed, balance.speedAt(distance));
        } else if (isExpert()) {
            speed *= 1.125 / SPIN_SPEED;
            if (distance > 150.0 / 16) speed *= 1.05;
            for (int pixels = 200; pixels <= 600 && distance > pixels / 16.0; pixels += 50) {
                speed *= 1.1;
            }
        } else {
            double fraction = (distance - SPIN_ACCELERATION_DISTANCE) / (PURSUIT_DISTANCE - SPIN_ACCELERATION_DISTANCE);
            speed = Mth.clampedLerp(speed, Math.max(speed, balance.catchUpSpeed()), fraction);
        }
        speed = Math.max(speed, escapeSpeed + Math.min(distance * 0.16, SPIN_SPEED));
        setDeltaMovement(offset.normalize().scale(Math.min(speed, distance)));
    }

    /// 头部追踪目标时每刻最多转动的角度。
    private static final float TRACKING_TURN = 8;

    private void faceTarget(LivingEntity target) {
        Vec3 direction = target.getEyePosition().subtract(getBoundingBox().getCenter());
        faceCombatDirection(direction, TRACKING_TURN, TRACKING_TURN);
        recenterHeadYaw();
        lookPitch(direction);
    }

    private void recenterHeadYaw() {
        entityData.set(HEAD_YAW_OFFSET, Mth.approach(entityData.get(HEAD_YAW_OFFSET), 0, TRACKING_TURN));
    }

    private void lookAtVortex(Vec3 position) {
        // 只转头部模型，冻结施法时的肩轴朝向和圆锯落点。
        Vec3 direction = position.subtract(getBoundingBox().getCenter());
        if (direction.horizontalDistanceSqr() > 1.0E-6) {
            float yaw = (float) (Mth.atan2(-direction.x, direction.z) * Mth.RAD_TO_DEG);
            float offset = Mth.clamp(Mth.wrapDegrees(yaw - yBodyRot), -85, 85);
            entityData.set(HEAD_YAW_OFFSET, Mth.approach(entityData.get(HEAD_YAW_OFFSET), offset, TRACKING_TURN));
        }
        lookPitch(direction);
    }

    private void lookPitch(Vec3 direction) {
        if (direction.lengthSqr() < 1.0E-6) return;
        float pitch = (float) (-Mth.atan2(direction.y, direction.horizontalDistance()) * Mth.RAD_TO_DEG);
        entityData.set(HEAD_PITCH, Mth.approach(entityData.get(HEAD_PITCH), pitch, TRACKING_TURN));
    }

    public boolean canPullWithVortex(LivingEntity target) {
        // 牵引不是伤害，开发者模式主动开启仇恨的创造玩家也要能测到吸力。
        return target instanceof Player player ? canAttack(player) : LibEntityUtils.canMobHit(this, target);
    }

    private void updateStateAttributes(CombatState state) {
        if (appliedState != null && appliedState != state) setSpecialState(appliedState, false);
        appliedState = state;
        setSpecialState(state, true);
    }

    private void damageContactTargets() {
        if (--contactCooldown > 0 || drilling() && !drillStriking()) {
            return;
        }
        float damage = (float) getAttributeValue(Attributes.ATTACK_DAMAGE);
        for (Entity target : SweptContactAttack.findTargets(this, 0.0D, maximumContactSweepDistance(),
                entity -> entity instanceof LivingEntity living && living.canBeSeenAsEnemy() && canAttack(living))) {
            if (target.hurt(damageSources().mobAttack(this), damage)) {
                contactCooldown = stateParameters(appliedState).attackIntervalOr(CONTACT_INTERVAL);
                return;
            }
        }
    }

    @Override
    protected boolean hasEntityContactAttack() {
        // 接触攻击由本体统一结算，不能再由 BaseBoss 重复命中。
        return false;
    }

    private void setSpinning(boolean spinning) {
        boolean previous = entityData.get(DATA_SPINNING);
        if (previous == spinning) {
            return;
        }
        entityData.set(DATA_SPINNING, spinning);
        if (!spinning) entityData.set(DRILL_START, -1L);
        if (spinning) {
            clearGrab();
            previousVictim = null;
            playSound(ModSoundEvents.ROAR.get());
        }
    }

    /// 机械骷髅王的悬停和旋转追击不叠加原版重力。
    @Override
    public boolean isNoGravity() {
        return true;
    }

    private void ensureArms() {
        if (!(level() instanceof ServerLevel serverLevel)) {
            return;
        }
        for (int index = 0; index < ARM_COUNT; index++) {
            if ((destroyedArms & 1 << index) != 0 || arms[index] != null && arms[index].isAlive()) {
                continue;
            }
            arms[index] = spawnArm(serverLevel, index);
        }
    }

    private SkeletronPrimeArm spawnArm(ServerLevel serverLevel, int index) {
        SkeletronPrimeArm arm = BossEntities.SKELETRON_PRIME_PART.get().create(level());
        if (arm == null) {
            return null;
        }
        arm.setMaster(this, index);
        if (armHealth[index] > 0.0F) {
            arm.setPartHealth(armHealth[index]);
        } else {
            armHealth[index] = arm.getPartHealth();
        }
        if (!serverLevel.addFreshEntity(arm)) {
            arm.discard();
            return null;
        }
        armMaxHealth[index] = arm.getMaxHealth();
        return arm;
    }

    void onArmHealthChanged(int index, float remainingHealth) {
        if (index >= 0 && index < armHealth.length) {
            armHealth[index] = remainingHealth;
        }
    }

    void onArmDestroyed(int index, SkeletronPrimeArm arm) {
        if (index < 0 || index >= ARM_COUNT) {
            return;
        }
        boolean hadArms = destroyedArms != ALL_ARMS_DESTROYED;
        destroyedArms |= 1 << index;
        if (hadArms && destroyedArms == ALL_ARMS_DESTROYED) this.combatCycle = hoverDuration() - 1;
        armHealth[index] = 0.0F;
        if (arms[index] == arm) {
            arms[index] = null;
        }
    }

    public SkeletronPrimeArm getArm(int index) {
        return index >= 0 && index < ARM_COUNT
                ? arms[index] : null;
    }

    /// 返回头部和四条机械臂共同组成的遭遇生命比例。
    private float getEncounterProgress() {
        float current = getHealth();
        for (float health : armHealth) current += Math.max(0.0F, health);
        float maximum = getMaxHealth();
        for (int index = 0; index < ARM_COUNT; index++) {
            SkeletronPrimeArm arm = arms[index];
            maximum += arm == null ? armMaxHealth[index] : arm.getMaxHealth();
        }
        return Mth.clamp(current / maximum, 0.0F, 1.0F);
    }

    @Override
    protected float getBossBarProgress() {
        return getEncounterProgress();
    }

    @Override
    protected ResourceLocation getBossBarStyle() {
        if (barTransitionTicks > 0) return TRANSITION_BAR;
        return isSecondPhase() ? PHASE_TWO_BAR : super.getBossBarStyle();
    }

    @Override
    protected List<Health> getBossBarHealth(float health, float maximumHealth) {
        return List.of(new Health(getHealth(), getMaxHealth()),
                armBarHealth(SkeletronPrimeArm.LASER), armBarHealth(SkeletronPrimeArm.SAW),
                armBarHealth(SkeletronPrimeArm.CANNON), armBarHealth(SkeletronPrimeArm.VICE));
    }

    private Health armBarHealth(int slot) {
        SkeletronPrimeArm arm = arms[slot];
        return arm == null ? new Health(Math.max(0, armHealth[slot]), armMaxHealth[slot])
                : new Health(arm.getHealth(), arm.getMaxHealth());
    }

    @Override
    public boolean canAttack(LivingEntity entity) {
        return !(entity instanceof SkeletronPrime)
                && !(entity instanceof SkeletronPrimeArm) && super.canAttack(entity);
    }

    private void emitHurtSparks() {
        if (!level().isClientSide && tickCount - lastSparkTick >= HURT_SPARK_INTERVAL) {
            lastSparkTick = tickCount;
            level().broadcastEntityEvent(this, HURT_SPARK_EVENT);
        }
    }

    @Override
    public void handleEntityEvent(byte event) {
        if (level().isClientSide && event == HURT_SPARK_EVENT) {
            MolangParticleEngine.INSTANCE.addEmitter(new ParticleEmitter(level(), getBoundingBox().getCenter(),
                    Confluence.asResource("mechanical_boss_hurt_spark"),
                    new MolangExp("variable.radius", Math.max(getBbWidth(), getBbHeight()) / 2.0F)));
        } else {
            super.handleEntityEvent(event);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isTransitioning()) return false;
        if (!level().isClientSide && !distributingDamage && selectByDifficulty(false, false, false, true)
                && !isInvulnerableTo(source) && amount > 0 && Float.isFinite(amount)) {
            List<SkeletronPrimeArm> recipients = new ArrayList<>(ARM_COUNT);
            for (SkeletronPrimeArm arm : arms) {
                if (arm != null && arm.isAlive()) recipients.add(arm);
            }
            if (!recipients.isEmpty()) {
                float share = amount / (recipients.size() + 1);
                distributingDamage = true;
                try {
                    if (!hurt(source, share)) return false;
                    for (SkeletronPrimeArm arm : recipients) arm.hurt(source, share);
                    return true;
                } finally {
                    distributingDamage = false;
                }
            }
        }
        boolean damaged = super.hurt(source, amount);
        if (damaged && getDamageFeedbackTarget() == this) emitHurtSparks();
        return damaged;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt(DESTROYED_ARMS_TAG, destroyedArms);
        tag.putInt(COMBAT_CYCLE_TAG, combatCycle);
        tag.putBoolean("DayEnraged", dayEnraged);
        tag.putBoolean("SecondPhase", isSecondPhase() || isTransitioning());
        for (int index = 0; index < ARM_COUNT; index++) {
            tag.putFloat(ARM_HEALTH_TAG + index, armHealth[index]);
            tag.putFloat("ArmMaxHealth" + index, armMaxHealth[index]);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        destroyedArms = tag.getInt(DESTROYED_ARMS_TAG) & ALL_ARMS_DESTROYED;
        dayEnraged = tag.getBoolean("DayEnraged");
        entityData.set(SECOND_PHASE, tag.getBoolean("SecondPhase"));
        combatCycle = Mth.clamp(tag.getInt(COMBAT_CYCLE_TAG), 0, hoverDuration() + spinDuration() - 1);
        for (int index = 0; index < ARM_COUNT; index++) {
            armMaxHealth[index] = tag.getFloat("ArmMaxHealth" + index);
            String key = ARM_HEALTH_TAG + index;
            armHealth[index] = (destroyedArms & 1 << index) != 0
                    ? 0.0F
                    : tag.contains(key)
                    ? tag.getFloat(key) : -1.0F;
        }
        Arrays.fill(arms, null);
        setSpinning(false);
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    public enum CombatState {
        // 悬浮追击，由机械臂执行各自攻击。
        HOVERING,
        // 旋转头部并追击玩家。
        SPINNING,
        // 激怒状态，使用激怒后的战斗参数。
        ENRAGED
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSoundEvents.MECHANICAL_BOSS_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSoundEvents.METAL_DEATH.get();
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide) clearCombatActions();
        super.remove(reason);
    }

    @Override
    public void die(DamageSource source) {
        if (!level().isClientSide) clearCombatActions();
        super.die(source);
        if (level() instanceof ServerLevel serverLevel && !isAlive() && shouldShowMessage()) {
            if (serverLevel.getDifficulty() != Difficulty.PEACEFUL && tryBeginDeathRewardSettlement()) {
                KillBoard.INSTANCE.defeat(getType());
                for (var player : getOnlineCombatParticipants()) {
                    TreasureBagItem.createItemEntity(this, player);
                    AchievementUtils.mechanicalBossDefeated(player, this);
                }
            }
        }
    }

    /// @param hoverSpeed                目标在 16 格以内时的悬浮速度上限，单位为格/刻。
    /// @param phaseTwoHealth            本体和四臂的总生命低于此比例时进入二阶段。
    /// @param expertArmLoss             专家难度触发二阶段所需损毁的手臂数。
    /// @param masterArmLoss             大师及传奇难度触发二阶段所需损毁的手臂数。
    /// @param grabLaserDamageMultiplier 组合技追击激光相对普通激光的伤害倍率。
    /// @param grabTicks                 抓取持续时间，单位为刻。
    /// @param markTicks                 追踪炮击前的标记时长，单位为刻。
    /// @param comboWindowTicks          黑洞命中后允许衔接其他武器命中的窗口，单位为刻。
    /// @param approachSpeed             距目标 32 格时的速度上限，单位为格/刻。
    /// @param chaseSpeed                距目标 48 格时的速度上限，单位为格/刻。
    /// @param catchUpSpeed              距目标至少 64 格时的速度上限，单位为格/刻。
    /// @param castRange                 本体发动奇点斩时与目标的最远距离，单位为格。
    /// @param escapeRange               黑洞周围此范围内没有目标时提前坍缩，单位为格。
    /// @param drillSpeed                四臂收拢后突进的最低速度，单位为格/刻。
    /// @param armVortex                普通黑洞与炮击标记共用的参数。
    /// @param singularity              圆锯劈裂的大黑洞参数。
    public record Balance(
            double hoverSpeed, float phaseTwoHealth, int expertArmLoss, int masterArmLoss,
            float grabLaserDamageMultiplier, int grabTicks, int markTicks, int comboWindowTicks,
            double approachSpeed, double chaseSpeed, double catchUpSpeed, double castRange,
            double escapeRange, double drillSpeed, PrimeVortexProjectile.ArmVortex armVortex,
            PrimeVortexProjectile.Singularity singularity
    ) implements CreatureAttributeBuilder.BossBalance {
        double speedAt(double distance) {
            if (distance <= 16) return hoverSpeed;
            if (distance <= 32) return Mth.lerp((distance - 16) / 16, hoverSpeed, approachSpeed);
            if (distance <= PURSUIT_DISTANCE)
                return Mth.lerp((distance - 32) / 16, approachSpeed, chaseSpeed);
            return Mth.clampedLerp(chaseSpeed, catchUpSpeed, (distance - PURSUIT_DISTANCE) / 16);
        }
    }
}
