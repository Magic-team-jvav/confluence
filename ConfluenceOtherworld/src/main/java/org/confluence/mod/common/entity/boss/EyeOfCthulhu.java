package org.confluence.mod.common.entity.boss;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.confluence.lib.util.LibDateUtils;
import org.confluence.lib.util.LibEntityUtils;
import org.confluence.mod.Confluence;
import org.confluence.mod.client.handler.DeathEffectHandler;
import org.confluence.mod.common.data.saved.KillBoard;
import org.confluence.mod.common.entity.ai.BossMinionCoordinator;
import org.confluence.mod.common.entity.ai.bt.BTNode;
import org.confluence.mod.common.entity.ai.bt.BTRoot;
import org.confluence.mod.common.entity.ai.bt.leaf.WaitAction;
import org.confluence.mod.common.entity.monster.CreatureAttributeBuilder;
import org.confluence.mod.common.entity.monster.DemonEye;
import org.confluence.mod.common.init.ModSoundEvents;
import org.confluence.mod.common.init.entity.BossEntities;
import org.confluence.mod.common.item.common.TreasureBagItem;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.function.IntFunction;

public class EyeOfCthulhu extends BaseBoss {
    public static final ResourceLocation TRANSITION_BAR = Confluence.asResource("eye_of_cthulhu_transition");
    public static final ResourceLocation PHASE_TWO_BAR = Confluence.asResource("eye_of_cthulhu_phase2");
    public static final int AFTERIMAGE_LIFETIME_TICKS = 16;
    private static final int AFTERIMAGE_INTERVAL_TICKS = 2;

    private static final EntityDataAccessor<Integer> DATA_COMBAT_STATE = SynchedEntityData.defineId(EyeOfCthulhu.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_COMBAT_STAGE = SynchedEntityData.defineId(EyeOfCthulhu.class, EntityDataSerializers.INT);

    private static final RawAnimation PHASE_ONE_IDLE = RawAnimation.begin().thenLoop("type_1");
    private static final RawAnimation PHASE_ONE_DASH = RawAnimation.begin().thenLoop("type_1_run");
    private static final RawAnimation TRANSFORM = RawAnimation.begin().thenPlay("switching");
    private static final RawAnimation PHASE_TWO_IDLE = RawAnimation.begin().thenLoop("type_2");
    private static final RawAnimation PHASE_TWO_DASH = RawAnimation.begin().thenLoop("type_2_run");

    // 与 switching 动画时长一致。
    private static final int TRANSFORM_TICKS = 30;
    private static final int LEAVE_DISCARD_TICKS = 100;
    private static final int TRANSFORM_SERVANT_COOLDOWN = 7;

    private static final double HOVER_HEIGHT_ABOVE_TARGET = 5.0;
    private static final double PHASE_ONE_HOVER_SPEED = 0.50;
    private static final double PHASE_TWO_HOVER_SPEED = 0.75;

    private static final double HOVER_MOMENTUM = 0.85;
    private static final double TRANSFORM_MOMENTUM = 0.72;
    private static final double DASH_RECOVERY_MOMENTUM = 0.65;

    private final Deque<AfterimageSnapshot> afterimages = new ArrayDeque<>();
    private final Balance balance = bossBalance(Balance.class);
    private int stateTicks;
    private int dashTicks;
    private double lockedDashSpeed;
    private CombatState appliedAttributeState;
    private int remainingDashCount = balance.phaseOneDashCount();
    private int servantTimer = balance.phaseOneServantCooldown();
    private int leavingTicks;
    private Vec3 lockedDashDirection = Vec3.ZERO;

    public EyeOfCthulhu(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.moveControl = new FlyingMoveControl(this, 10, false);
        setNoGravity(true);
        this.noPhysics = true;
        this.xpReward = 1000;
    }

    @Override
    public void tick() {
        super.tick();
        if (!isAlive()) {
            return;
        }
        if (level().isClientSide) {
            tickAfterimages();
            if (getCombatState() == CombatState.LEAVING) faceSkyward();
            return;
        }

        if (getCombatState() == CombatState.LEAVING || LibDateUtils.isDay(level())) {
            tickLeaving();
            return;
        }
        updateCombatAttributes();

        LivingEntity target = getTarget();
        if (getCombatState() == CombatState.TRANSFORMING) {
            tickTransformation(target);
            return;
        }
        if (target == null) {
            setCombatState(CombatState.IDLE);
            setDeltaMovement(getDeltaMovement().scale(HOVER_MOMENTUM));
            faceCombatMovement(20.0F, 20.0F);
            return;
        }

        switch (getCombatState()) {
            case IDLE -> beginStaring();
            case STARING -> tickStaring(target);
            case DASH_WINDUP -> tickDashWindup(target);
            case DASHING -> tickDashing();
            case LEAVING -> tickLeaving();
        }
    }

    @Override
    public boolean isNoGravity() {
        return true;
    }

    // 用额外伤害模拟负护甲。

    /// 低于 12% 和 4% 的补偿分别从注册状态读取，已经过伤害单位换算。
    @Override
    public boolean hurt(DamageSource source, float amount) {
        amount += getLowHealthDamageBonus(isExpert(), getHealth() / getMaxHealth());
        return super.hurt(source, amount);
    }

    public CombatState getCombatState() {
        int ordinal = entityData.get(DATA_COMBAT_STATE);
        return CombatState.fromOrdinal(ordinal);
    }

    public int getCombatStage() {
        return entityData.get(DATA_COMBAT_STAGE);
    }

    public List<AfterimageSnapshot> getAfterimageSnapshots() {
        return List.copyOf(afterimages);
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return super.canAttack(target)
                && !(target instanceof DemonEye)
                && !(target instanceof ServantOfCthulhu);
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "Controller", 0, state -> state.setAndContinue(animationForCurrentState())));
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("EyeCombatStage", getCombatStage());
        tag.putInt("EyeCombatState", getCombatState().ordinal());
        tag.putInt("EyeDashTicks", dashTicks);
        tag.putInt("EyeStateTicks", stateTicks);
        tag.putInt("EyeRemainingDashes", remainingDashCount);
        tag.putInt("EyeServantTimer", servantTimer);
        tag.putInt("EyeLeavingTicks", leavingTicks);
        tag.putDouble("EyeDashSpeed", lockedDashSpeed);
        tag.putDouble("EyeDashX", lockedDashDirection.x);
        tag.putDouble("EyeDashY", lockedDashDirection.y);
        tag.putDouble("EyeDashZ", lockedDashDirection.z);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        int stage = Mth.clamp(tag.getInt("EyeCombatStage"), 1, 2);
        entityData.set(DATA_COMBAT_STAGE, stage);

        this.dashTicks = tag.getInt("EyeDashTicks");
        int stateOrdinal = tag.getInt("EyeCombatState");
        setCombatState(CombatState.fromOrdinal(stateOrdinal));
        this.stateTicks = Math.max(0, tag.getInt("EyeStateTicks"));
        this.remainingDashCount = Math.max(0, tag.getInt("EyeRemainingDashes"));
        this.servantTimer = Math.max(0, tag.getInt("EyeServantTimer"));
        this.leavingTicks = Math.max(0, tag.getInt("EyeLeavingTicks"));
        this.lockedDashSpeed = tag.getDouble("EyeDashSpeed");
        this.lockedDashDirection = new Vec3(tag.getDouble("EyeDashX"), tag.getDouble("EyeDashY"), tag.getDouble("EyeDashZ"));

        updateCombatAttributes();
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel serverLevel && !isAlive() && shouldShowMessage()) {
            if (serverLevel.getDifficulty() != Difficulty.PEACEFUL && tryBeginDeathRewardSettlement()) {
                KillBoard.INSTANCE.defeat(getType());
                for (var player : getOnlineCombatParticipants()) {
                    TreasureBagItem.createItemEntity(this, player);
                }
            }
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_COMBAT_STATE, CombatState.IDLE.ordinal());
        builder.define(DATA_COMBAT_STAGE, 1);
    }

    @Override
    protected ResourceLocation getBossBarStyle() {
        if (getCombatState() == CombatState.TRANSFORMING) return TRANSITION_BAR;
        return getCombatStage() == 1 ? super.getBossBarStyle() : PHASE_TWO_BAR;
    }

    @Override
    protected BossEvent.BossBarColor getBossBarColor() {
        return BossEvent.BossBarColor.RED;
    }

    @Override
    protected BTRoot createBT() {
        // 战斗由 tick 驱动，行为树不参与移动。
        return new BTRoot() {
            @Override
            protected BTNode createTree() {
                return new WaitAction(Integer.MAX_VALUE);
            }
        };
    }

    @Override
    protected boolean shouldMaintainCombatTarget() {
        return getCombatState() != CombatState.LEAVING && LibDateUtils.isNight(level());
    }

    @Override
    protected void updateHealthPhase() {
        if (
                getCombatStage() == 1 && getCombatState() != CombatState.LEAVING && LibDateUtils.isNight(level())
                        && getHealth() / getMaxHealth() < getTransformationHealthThreshold(isExpert())
        ) {
            beginTransformation();
        }
    }

    @Override
    protected void spawnPhaseTransitionParticles() {
        DeathEffectHandler.spawnBlood(this);
    }

    private void beginStaring() {
        this.stateTicks = 0;
        this.remainingDashCount = getCombatStage() == 1
                ? balance.phaseOneDashCount()
                : calculatePhaseTwoDashCount();
        setCombatState(CombatState.STARING);
    }

    private void tickStaring(LivingEntity target) {
        this.stateTicks++;
        hoverAboveTarget(target);
        if (getCombatStage() == 1) {
            tickServantSummoning(balance.phaseOneServantCooldown());
        } else if (isFtw()) {
            tickServantSummoning(balance.phaseOneServantCooldown() / 2);
        }

        int duration = getCombatStage() == 1 ? balance.phaseOneStareTicks() : balance.phaseTwoStareTicks();
        if (isEnhancedDash() || getCombatStage() == 2 && isFtw()) duration /= 2;
        if (stateTicks >= duration) beginDashWindup();
    }

    private void beginDashWindup() {
        this.stateTicks = 0;
        this.lockedDashDirection = Vec3.ZERO;
        setCombatState(CombatState.DASH_WINDUP);
    }

    private void tickDashWindup(LivingEntity target) {
        this.stateTicks++;
        int duration = getCombatStage() == 1 ? balance.phaseOneWindupTicks() : balance.phaseTwoWindupTicks();
        if (isEnhancedDash()) duration /= 2;

        Vec3 offset = target.getBoundingBox().getCenter().subtract(getBoundingBox().getCenter());
        double speed = dashSpeed();
        double distance = offset.length();
        if (getCombatStage() == 2) {
            double lead = Math.min(distance / speed, 6.0);
            Vec3 prediction = BossMinionCoordinator.predict(target, lead, 4.0).subtract(target.getEyePosition());
            offset = offset.add(prediction);
        }
        Vec3 direction = offset.lengthSqr() < 1.0E-6 ? getLookAngle() : offset.normalize();
        faceCombatDirection(direction, 35.0F, 35.0F);
        if (stateTicks < duration) {
            // 保留上一冲的惯性，贴近目标时再沿反方向拉开起冲空间。
            Vec3 retreat = direction.scale(-Mth.clamp((5.0 - distance) * 0.25, 0.0, 1.0));
            setDeltaMovement(getDeltaMovement().lerp(retreat, 0.3));
            return;
        }

        // 锁定整段冲刺的方向和时长，越过目标后留出转身距离。
        int limit = getCombatStage() == 1 ? balance.phaseOneDashTicks() : balance.phaseTwoDashTicks();
        this.dashTicks = Mth.clamp(Mth.ceil((offset.length() + 5.0) / speed), 5, limit);
        this.lockedDashDirection = direction;
        this.lockedDashSpeed = speed;
        faceCombatDirection(direction, 360.0F, 360.0F);
        this.stateTicks = 0;
        setCombatState(CombatState.DASHING);
        playSound(isEnhancedDash() ? ModSoundEvents.HURRIED_ROARING.get() : ModSoundEvents.ROAR.get(), 1.0F, 1.0F);
        setDeltaMovement(direction.scale(speed));
    }

    private double dashSpeed() {
        if (getCombatStage() == 1) return balance.phaseOneDashSpeed();
        return isEnhancedDash() ? balance.enhancedDashSpeed() : balance.phaseTwoDashSpeed();
    }

    private void tickDashing() {
        this.stateTicks++;
        faceCombatDirection(lockedDashDirection, 360.0F, 360.0F);
        if (stateTicks < dashTicks) {
            setDeltaMovement(lockedDashDirection.scale(lockedDashSpeed));
            return;
        }
        setDeltaMovement(getDeltaMovement().scale(DASH_RECOVERY_MOMENTUM));
        this.remainingDashCount--;
        if (remainingDashCount > 0) beginDashWindup();
        else beginStaring();
    }

    private void beginTransformation() {
        entityData.set(DATA_COMBAT_STAGE, 2);
        this.stateTicks = 0;
        this.servantTimer = 0;
        this.remainingDashCount = calculatePhaseTwoDashCount();
        this.lockedDashDirection = Vec3.ZERO;
        setCombatState(CombatState.TRANSFORMING);
        broadcastPhaseTransition();
        playSound(ModSoundEvents.HURRIED_ROARING.get(), 1.0F, 1.0F);
    }

    private void tickTransformation(@Nullable LivingEntity target) {
        this.stateTicks++;
        if (target != null) faceCombatPosition(target.getEyePosition(), 30.0F, 30.0F);
        setDeltaMovement(getDeltaMovement().scale(TRANSFORM_MOMENTUM));
        if (target != null) tickServantSummoning(TRANSFORM_SERVANT_COOLDOWN);
        if (stateTicks >= TRANSFORM_TICKS) {
            if (target == null) setCombatState(CombatState.IDLE);
            else beginDashWindup();
        }
    }

    private void tickLeaving() {
        if (getCombatState() != CombatState.LEAVING) {
            this.stateTicks = 0;
            this.leavingTicks = 0;
            setCombatState(CombatState.LEAVING);
        }
        setTarget(null);
        navigation.stop();
        this.leavingTicks++;
        setDeltaMovement(0.0, 0.8, 0.0);
        faceSkyward();
        if (leavingTicks >= LEAVE_DISCARD_TICKS) {
            discard();
        }
    }

    private void hoverAboveTarget(LivingEntity target) {
        Vec3 offset = target.getEyePosition().add(0, HOVER_HEIGHT_ABOVE_TARGET, 0).subtract(position());
        double speed = getCombatStage() == 1 ? PHASE_ONE_HOVER_SPEED : PHASE_TWO_HOVER_SPEED;
        // 拉远时提高追赶速度，进入悬停范围后逐渐减速。
        double distance = offset.length();
        double limit = speed + Mth.clamp((distance - 8.0) * 0.08, 0.0, 1.5);
        Vec3 desired = offset.normalize().scale(Math.min(distance * 0.2, limit));
        setDeltaMovement(getDeltaMovement().lerp(desired, 0.25));
        faceCombatPosition(target.getEyePosition(), 30.0F, 30.0F);
    }

    private void faceSkyward() {
        setXRot(-90.0F);
        LibEntityUtils.setEntityYaw(this, getYRot());
        getLookControl().setLookAt(getX(), getEyeY() + 1.0, getZ());
    }

    private int calculatePhaseTwoDashCount() {
        if (!isExpert()) {
            return balance.phaseOneDashCount();
        }
        float healthRatio = Mth.clamp(getHealth() / getMaxHealth(), 0.0F, 0.5F);
        return Math.max(balance.phaseOneDashCount(), Mth.floor((8.0F - healthRatio * 10.0F) * 1.5F));
    }

    private boolean isEnhancedDash() {
        return getCombatStage() == 2 && isExpert() && getHealth() / getMaxHealth() < 0.30F;
    }

    private void tickServantSummoning(int cooldown) {
        if (--this.servantTimer > 0) {
            return;
        }
        this.servantTimer = cooldown;
        spawnServant();
    }

    private void spawnServant() {
        if (!(level() instanceof ServerLevel serverLevel)) {
            return;
        }
        ServantOfCthulhu servant = BossEntities.SERVANT_OF_CTHULHU.get().create(level());
        if (servant == null) {
            return;
        }
        servant.setPos(position().subtract(getLookAngle()));
        servant.setMaster(this);
        if (!serverLevel.addFreshEntity(servant)) {
            servant.discard();
        }
    }

    private static float getTransformationHealthThreshold(boolean expert) {
        return expert ? 0.65F : 0.5F;
    }

    private float getLowHealthDamageBonus(boolean expert, float healthRatio) {
        if (!expert) {
            return 0.0F;
        }
        return healthRatio < 0.12F ? (float) stateAttributeValue(healthRatio < 0.04F ? DefenseState.CRITICAL : DefenseState.WOUNDED, Attributes.ATTACK_DAMAGE, 0) : 0.0F;
    }

    private void updateCombatAttributes() {
        CombatState state = getCombatState();
        if (appliedAttributeState != null && appliedAttributeState != state)
            setSpecialState(appliedAttributeState, false);
        this.appliedAttributeState = state;
        setSpecialState(state, true);
    }

    private void setCombatState(CombatState state) {
        entityData.set(DATA_COMBAT_STATE, state.ordinal());
        if (!level().isClientSide) updateCombatAttributes();
    }

    private void tickAfterimages() {
        while (!afterimages.isEmpty() && tickCount - afterimages.peekFirst().tick() >= AFTERIMAGE_LIFETIME_TICKS) {
            afterimages.removeFirst();
        }
        boolean enabled = getCombatStage() == 2
                && getCombatState() == CombatState.DASHING
                && getHealth() / getMaxHealth() < 0.30F;
        if (enabled && tickCount % AFTERIMAGE_INTERVAL_TICKS == 0) {
            afterimages.addLast(new AfterimageSnapshot(position(), getXRot(), yBodyRot, tickCount));
        }
    }

    private RawAnimation animationForCurrentState() {
        return switch (getCombatState()) {
            case TRANSFORMING -> TRANSFORM;
            case DASH_WINDUP, DASHING -> getCombatStage() == 1
                    ? PHASE_ONE_DASH : PHASE_TWO_DASH;
            case IDLE, STARING, LEAVING -> getCombatStage() == 1
                    ? PHASE_ONE_IDLE : PHASE_TWO_IDLE;
        };
    }

    public enum DefenseState {
        // 生命值低于 12% 时的伤害加成档位。
        WOUNDED,
        // 生命值低于 4% 时的伤害加成档位。
        CRITICAL
    }

    /// 枚举顺序用于客户端同步和存档。
    public enum CombatState {
        // 失去目标后减速，重新索敌后进入悬停。
        IDLE,
        // 在目标上方调整位置，一阶段同时召唤仆从，悬停结束后蓄力。
        STARING,
        // 转向目标并拉开起冲距离，蓄力结束时锁定冲刺方向和速度。
        DASH_WINDUP,
        // 沿锁定方向冲刺，结束后有剩余次数就再次蓄力，否则回到悬停。
        DASHING,
        // 生命值降至转阶段阈值后变身，有目标时直接衔接二阶段冲刺蓄力。
        TRANSFORMING,
        // 天亮时中断战斗，清空目标并升空，离场期间不再索敌。
        LEAVING;

        private static final IntFunction<CombatState> BY_ID = ByIdMap.sparse(Enum::ordinal, values(), IDLE);

        private static CombatState fromOrdinal(int ordinal) {
            return BY_ID.apply(ordinal);
        }
    }

    public record AfterimageSnapshot(Vec3 position, float xRot, float yRot, int tick) {}

    /// @param phaseOneStareTicks      一阶段悬停注视的时长，单位为游戏刻。
    /// @param phaseOneWindupTicks     一阶段冲刺前的蓄力时间，单位为刻。
    /// @param phaseOneDashTicks       一阶段单次冲刺最长持续时间，单位为刻。
    /// @param phaseTwoStareTicks      二阶段两轮冲刺之间的调整时间，单位为刻。
    /// @param phaseTwoWindupTicks     第二阶段每次冲刺的蓄力时间，单位为刻。
    /// @param phaseTwoDashTicks       二阶段单次冲刺最长持续时间，单位为刻。
    /// @param phaseOneDashCount       一阶段每轮连续冲刺次数。
    /// @param phaseOneServantCooldown 一阶段召唤仆从的基础间隔，单位为刻。
    /// @param phaseOneDashSpeed       一阶段冲刺速度，单位为格/刻。
    /// @param phaseTwoDashSpeed       二阶段冲刺速度，单位为格/刻。
    /// @param enhancedDashSpeed       强化冲刺时使用的速度，单位为格/刻。
    public record Balance(
            int phaseOneStareTicks, int phaseOneWindupTicks, int phaseOneDashTicks,
            int phaseTwoStareTicks, int phaseTwoWindupTicks, int phaseTwoDashTicks,
            int phaseOneDashCount, int phaseOneServantCooldown,
            double phaseOneDashSpeed, double phaseTwoDashSpeed, double enhancedDashSpeed
    ) implements CreatureAttributeBuilder.BossBalance {}
}
