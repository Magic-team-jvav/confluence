package org.confluence.mod.common.entity.boss;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.confluence.lib.util.LibEntityUtils;
import org.confluence.mod.common.ModCommonConfigs;
import org.confluence.mod.common.data.saved.KillBoard;
import org.confluence.mod.common.entity.ai.bt.BTNode;
import org.confluence.mod.common.entity.ai.bt.BTRoot;
import org.confluence.mod.common.entity.ai.bt.BTStatus;
import org.confluence.mod.common.entity.model.CrownOfKingSlimeModelEntity;
import org.confluence.mod.common.entity.monster.CreatureAttributeBuilder;
import org.confluence.mod.common.gameevent.SlimeRainGameEvent;
import org.confluence.mod.common.init.entity.MonsterEntities;
import org.confluence.mod.common.item.common.TreasureBagItem;
import org.confluence.mod.util.AchievementUtils;

import java.util.function.IntFunction;

/// 史莱姆王。
///
/// 服务端以三个显式阶段推进战斗：常态跳跃、缩小传送、重新膨胀。常态阶段按固定节奏完成
/// 四次跳跃后传送；专家及以上且生命不足一半时，会连续完成两轮跳跃再传送。阶段、计时器和
/// 当前轮次会一起存档，避免区块卸载后出现尺寸、无敌状态和碰撞箱彼此不一致。
///
/// 逻辑尺寸满血为 16、濒死最低为 6。尺寸同时决定碰撞箱和客户端模型
/// 缩放，不能只改变其中一侧。缩放阶段拒绝伤害和接触攻击；常态受伤时按生命阈值生成蓝史莱姆，
/// 并按难度额外生成尖刺史莱姆。
public class KingSlime extends BaseBoss {
    /// 选择传送落点时距离目标的水平偏移，单位格。
    private static final double TELEPORT_OFFSET = 5.0;

    private static final String RUNTIME_TAG = "ConfluenceKingSlimeRuntime";
    /// 自定义运行时 NBT 的结构版本；只在字段布局发生不兼容变化时递增。
    private static final int RUNTIME_VERSION = 2;
    /// 缩小和恢复各持续 20 tick；85 tick 是常态跳跃阶段的循环边界。
    private static final int TRANSFORM_TICKS = 20;
    /// 生命比例映射到逻辑尺寸 [6, 16]，最大身体碰撞高度限制为 6 方块。
    private static final int MIN_SIZE = 6;
    /// 按血量变化最多增加的体型档位数。
    private static final int MAX_HEALTH_SIZE_BONUS = 10;
    /// 最大逻辑体型对应的身体高度基准，单位格；用于尺寸与渲染比例换算。
    private static final float MAX_BODY_HEIGHT = 6.0F;
    /// 碰撞箱使用半径/半高，渲染模型使用完整直径，因此渲染倍率是尺寸换算值的两倍。
    private static final float BASE_DIMENSION_PER_SIZE = MAX_BODY_HEIGHT / (MIN_SIZE + MAX_HEALTH_SIZE_BONUS);
    /// 每个体型档位对应的渲染缩放系数。
    private static final float RENDER_SCALE_PER_SIZE = BASE_DIMENSION_PER_SIZE * 2.0F;

    private static final EntityDataAccessor<Byte> DATA_PHASE = SynchedEntityData.defineId(KingSlime.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Integer> DATA_PHASE_TICKS = SynchedEntityData.defineId(KingSlime.class, EntityDataSerializers.INT);

    private final Balance balance = bossBalance(Balance.class);
    private CombatPhase phase = CombatPhase.NORMAL;
    private int normalTicks;
    private int roundsRemaining = 1;
    private float oldSquish;
    private float squish;
    private float targetSquish;
    private boolean wasOnGround;
    private float clientPhaseTicks;
    private float clientPhaseTicksO;
    private int clientSyncedPhaseTicks;
    private boolean clientPhaseInitialized;

    public KingSlime(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 800;
        var stepHeight = getAttribute(Attributes.STEP_HEIGHT);
        if (stepHeight != null) stepHeight.setBaseValue(1.0F);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_PHASE, (byte) CombatPhase.NORMAL.ordinal());
        builder.define(DATA_PHASE_TICKS, 0);
    }

    @Override
    protected BossEvent.BossBarColor getBossBarColor() {
        return BossEvent.BossBarColor.BLUE;
    }

    // === BT ===
    @Override
    protected BTRoot createBT() {
        return new BTRoot() {
            @Override
            protected BTNode createTree() {
                return new BTNode() {
                    @Override
                    public BTStatus execute() {
                        tickCombatState();
                        return BTStatus.RUNNING;
                    }
                };
            }
        };
    }

    void tickCombatState() {
        if (level().isClientSide || isNoAi() || isRemoved()) {
            return;
        }
        LivingEntity target = getTarget();
        if (target == null || !target.isAlive() || !canAttack(target)) {
            if (phase != CombatPhase.NORMAL) enterPhase(CombatPhase.NORMAL);
            normalTicks = 0;
            if (onGround()) setHorizontalMovement(Vec3.ZERO);
            return;
        }
        switch (phase) {
            case NORMAL -> tickNormalPhase();
            case SHRINKING -> tickShrinkingPhase();
            case ENLARGING -> tickEnlargingPhase();
        }
    }

    /// 只在落地或液体中推进节拍，保证一次跳跃不会因滞空时间不同而被重复触发。
    /// 20、40、60 为普通跳，80 为更高的收尾跳，85 后进入下一轮或开始传送。
    private void tickNormalPhase() {
        if (!(onGround() || isInWater() || isInLava())) {
            return;
        }

        if (isInWater() || isInLava()) {
            normalTicks++;
            moveInLiquid();
            finishNormalCycle();
            return;
        }

        int acceleration = Math.max(0, (int) ((1.0F - getLogicalSize() / 127.0F) * 3.0F));
        normalTicks = advanceToJumpMarker(normalTicks, acceleration);
        if (normalTicks == 20 || normalTicks == 40 || normalTicks == 60 || normalTicks == 80) {
            jumpTowardTarget(normalTicks == 80);
        } else {
            setHorizontalMovement(Vec3.ZERO);
        }

        finishNormalCycle();
    }

    /// 结算当前常态周期。陆地跳跃和液体漂浮只改变移动方式，使用同一套轮次与传送节拍。
    private void finishNormalCycle() {
        if (normalTicks < balance.normalCycleEnd()) {
            return;
        }
        if (--roundsRemaining > 0) {
            normalTicks = 0;
            return;
        }
        enterPhase(CombatPhase.SHRINKING);
    }

    private int advanceToJumpMarker(int current, int acceleration) {
        int next = current + 1;
        for (int marker : new int[]{20, 40, 60, 80}) {
            if (next > marker - acceleration && next <= marker) {
                return marker;
            }
        }
        return next + acceleration;
    }

    private void jumpTowardTarget(boolean finishingJump) {
        LivingEntity target = getTarget();
        if (target == null) return;
        Vec3 offset = target.position().subtract(position());
        Vec3 direction = new Vec3(offset.x, 0.0, offset.z).normalize();

        faceHorizontalMovement(direction);

        double horizontalSpeed = stateParameters(CombatPhase.NORMAL).behavior().chargeSpeed() * (isFtw() ? 2.0 : 1.0);
        double baseVerticalSpeed = finishingJump
                ? selectByDifficulty(2.0F, 2.25F, 2.5F, 2.75F)
                : selectByDifficulty(1.5F, 1.75F, 2.0F, 2.25F);
        double verticalSpeed = baseVerticalSpeed * (getLogicalSize() + 127.0) / 256.0;
        setDeltaMovement(direction.x * horizontalSpeed, verticalSpeed, direction.z * horizontalSpeed);
        hasImpulse = true;
    }

    private void moveInLiquid() {
        LivingEntity target = getTarget();
        Vec3 direction = target == null
                ? Vec3.ZERO
                : new Vec3(target.getX() - getX(), 0.0, target.getZ() - getZ());
        if (direction.lengthSqr() > 1.0E-6) {
            direction = direction.normalize().scale(selectByDifficulty(0.1F, 0.15F, 0.2F, 0.25F));
            faceHorizontalMovement(direction);
        }
        setHorizontalMovement(direction);
        setDeltaMovement(getDeltaMovement().add(0.0, 0.05, 0.0));
    }

    private void tickShrinkingPhase() {
        int ticks = getPhaseTicks() + 1;
        setPhaseTicks(ticks);
        setHorizontalMovement(Vec3.ZERO);
        if (ticks < TRANSFORM_TICKS) {
            return;
        }

        teleportNearTarget();
        enterPhase(CombatPhase.ENLARGING);
    }

    private void tickEnlargingPhase() {
        int ticks = getPhaseTicks() + 1;
        setPhaseTicks(ticks);
        setHorizontalMovement(Vec3.ZERO);
        if (ticks >= TRANSFORM_TICKS) {
            enterPhase(CombatPhase.NORMAL);
        }
    }

    private void teleportNearTarget() {
        if (!(level() instanceof ServerLevel serverLevel)) {
            return;
        }
        LivingEntity target = getTarget();
        if (target == null || !canAttack(target)) return;
        Vec3 targetPosition = target.getOnPos().getCenter();
        serverLevel.addFreshEntity(new CrownOfKingSlimeModelEntity(serverLevel, position().add(0.0, getDimensions(getPose()).height(), 0.0)));

        Vec3 destination;
        if (!isExpert()) {
            Vec3 direction = target.getLookAngle().multiply(-1.0, 0.0, -1.0).normalize();
            destination = targetPosition.add(direction.scale(TELEPORT_OFFSET));
        } else {
            float angle = random.nextFloat() * Mth.TWO_PI;
            destination = targetPosition.add(Mth.cos(angle) * 10.0, 0.0, Mth.sin(angle) * 10.0);
        }
        teleportTo(destination.x, destination.y + 2.0, destination.z);
        setDeltaMovement(Vec3.ZERO);
    }

    private void enterPhase(CombatPhase newPhase) {
        if (phase != newPhase) setSpecialState(phase, false);
        phase = newPhase;
        setSpecialState(newPhase, true);
        entityData.set(DATA_PHASE, (byte) newPhase.ordinal());
        setPhaseTicks(0);
        if (newPhase == CombatPhase.NORMAL) {
            normalTicks = 0;
            roundsRemaining = stateParameters(CombatPhase.NORMAL).attackCount();
        }
        refreshDimensions();
    }

    private void setPhaseTicks(int ticks) {
        entityData.set(DATA_PHASE_TICKS, ticks);
        refreshDimensions();
    }

    private int getPhaseTicks() {
        return entityData.get(DATA_PHASE_TICKS);
    }

    private int getLogicalSize() {
        int maximum = Math.round(getHealth() / getMaxHealth() * MAX_HEALTH_SIZE_BONUS)
                + MIN_SIZE;
        float factor = switch (phase) {
            case NORMAL -> 1.0F;
            case SHRINKING -> 1.0F - (float) getPhaseTicks() / TRANSFORM_TICKS;
            case ENLARGING -> (float) getPhaseTicks() / TRANSFORM_TICKS;
        };
        return Mth.clamp(Math.round(maximum * factor), 1, maximum);
    }

    /// 客户端渲染器使用连续值插值，避免同步的整数碰撞尺寸造成逐格缩放。
    public float getVisualSize(float partialTick) {
        float maximum = getHealth() / getMaxHealth() * MAX_HEALTH_SIZE_BONUS + MIN_SIZE;
        float ticks = level().isClientSide
                ? Mth.lerp(partialTick, clientPhaseTicksO, clientPhaseTicks)
                : getPhaseTicks() + partialTick;
        return switch (phase) {
            case NORMAL -> maximum;
            case SHRINKING -> Math.max(0.0F, maximum * (1.0F - ticks / TRANSFORM_TICKS));
            case ENLARGING -> Math.min(maximum, maximum * ticks / TRANSFORM_TICKS);
        };
    }

    public float getVisualScale(float partialTick) {
        return getVisualSize(partialTick) * RENDER_SCALE_PER_SIZE;
    }

    /// 上一游戏刻的挤压值，供客户端在两刻之间平滑插值。
    public float getOldSquish() {
        return oldSquish;
    }

    /// 当前游戏刻的挤压值。
    public float getSquish() {
        return squish;
    }

    private void setHorizontalMovement(Vec3 movement) {
        Vec3 current = getDeltaMovement();
        setDeltaMovement(movement.x, current.y, movement.z);
    }

    private void faceHorizontalMovement(Vec3 movement) {
        if (movement.x * movement.x + movement.z * movement.z <= 1.0E-7D) return;
        float wantedYaw = (float) (Mth.atan2(-movement.x, movement.z) * Mth.RAD_TO_DEG);
        LibEntityUtils.setEntityYaw(this, wantedYaw);
    }

    private int lastDimensionSize = -1;

    @Override
    public void tick() {
        oldSquish = squish;
        boolean groundedBeforeTick = onGround();
        super.tick();
        int size = getLogicalSize();
        if (size != lastDimensionSize) {
            lastDimensionSize = size;
            refreshDimensions();
        }
        if (level().isClientSide) {
            tickClientVisualPhase();
        }
        if (onGround() && !groundedBeforeTick) {
            targetSquish = -0.5F;
        } else if (!onGround() && wasOnGround) {
            targetSquish = 1.0F;
        }
        squish += (targetSquish - squish) * 0.5F;
        targetSquish *= 0.6F;
        wasOnGround = onGround();
        resetFallDistance();
    }

    /// 客户端独立以每刻一个单位连续推进变形视觉，并只对服务端计时做小幅校正。
    /// 这样网络包即使合并或延迟，也不会把模型尺寸渲染成整数台阶。
    private void tickClientVisualPhase() {
        clientPhaseTicksO = clientPhaseTicks;
        if (phase == CombatPhase.NORMAL) {
            clientPhaseTicks = 0.0F;
            clientPhaseTicksO = 0.0F;
            clientPhaseInitialized = true;
            return;
        }
        if (!clientPhaseInitialized) {
            clientPhaseTicks = Mth.clamp(clientSyncedPhaseTicks, 0, TRANSFORM_TICKS);
            clientPhaseTicksO = clientPhaseTicks;
            clientPhaseInitialized = true;
        }

        float predicted = Math.min(TRANSFORM_TICKS, clientPhaseTicks + 1.0F);
        float correction = Mth.clamp(clientSyncedPhaseTicks - predicted, -0.25F, 0.25F);
        clientPhaseTicks = Mth.clamp(predicted + correction, 0.0F, TRANSFORM_TICKS);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (phase != CombatPhase.NORMAL) {
            return false;
        }

        int slimesBefore = getSlimesLeft();
        boolean hurt = super.hurt(source, amount);
        // 致死一击不补发这一击跨过的全部剩余阈值；否则高伤害武器会在 Boss
        // 死亡瞬间一次生成数十只史莱姆。存活期间仍按实际失血逐级召唤。
        if (hurt && isAlive() && !level().isClientSide && getSlimesLeft() < slimesBefore) {
            // 一次命中最多释放一组随从。高伤害跨过多个阈值时不补发全部差额，
            // 避免战斗末段或多人集火瞬间堆出数十个实体。
            spawnSplitSlimes();
        }
        return hurt;
    }

    private int getSlimesLeft() {
        return (int) (getHealth() / getMaxHealth() * getTotalSplits());
    }

    private int getTotalSplits() {
        int splits = 20;
        return ModCommonConfigs.KING_SLIME_LARGE_MINIONS.get() ? Math.max(1, splits / 3) : splits;
    }

    /// 缩小、传送和重新膨胀期间没有接触伤害。
    @Override
    protected boolean hasEntityContactAttack() {
        return phase == CombatPhase.NORMAL;
    }

    private void spawnSplitSlimes() {
        if (!(level() instanceof ServerLevel serverLevel)) {
            return;
        }
        int count = ModCommonConfigs.KING_SLIME_LARGE_MINIONS.get() ? 1 : 1 + random.nextInt(balance.normalMinionVariation());
        for (int index = 0; index < count; index++) {
            spawnSlime(serverLevel, isExpert() && random.nextInt(balance.expertMinionVariantChance()) == 0
                    ? MonsterEntities.SPIKED_SLIME.get() : MonsterEntities.BLUE_SLIME.get());
        }
    }

    private void spawnSlime(ServerLevel serverLevel, EntityType<?> slimeType) {
        Entity entity = slimeType.create(serverLevel);
        if (!(entity instanceof Mob slime)) {
            return;
        }
        slime.setPos(getX() + (random.nextFloat() - 0.5F) * 2.0F, getY() + 0.5, getZ() + (random.nextFloat() - 0.5F) * 2.0F);
        slime.setTarget(getTarget());
        if (slime instanceof org.confluence.mod.common.entity.monster.slime.BaseSlime summonedSlime) {
            summonedSlime.setBossOwner(this);
            if (ModCommonConfigs.KING_SLIME_LARGE_MINIONS.get()) summonedSlime.setSlimeSize(4);
        }
        serverLevel.addFreshEntity(slime);
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        float dimension = BASE_DIMENSION_PER_SIZE * getLogicalSize();
        return EntityDimensions.scalable(dimension, dimension);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_PHASE.equals(key)) {
            phase = CombatPhase.fromOrdinal(entityData.get(DATA_PHASE));
            if (level().isClientSide) {
                clientPhaseTicks = 0.0F;
                clientPhaseTicksO = 0.0F;
                clientSyncedPhaseTicks = 0;
                clientPhaseInitialized = true;
            }
            refreshDimensions();
        } else if (DATA_PHASE_TICKS.equals(key)) {
            if (level().isClientSide) {
                clientSyncedPhaseTicks = Mth.clamp(getPhaseTicks(), 0, TRANSFORM_TICKS);
            }
            refreshDimensions();
        }
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return super.canAttack(target) && !(target instanceof Slime);
    }

    @Override
    public void playerTouch(Player player) {
        if (phase == CombatPhase.NORMAL) {
            super.playerTouch(player);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        CompoundTag runtime = new CompoundTag();
        runtime.putInt("Version", RUNTIME_VERSION);
        runtime.putString("Phase", phase.name());
        runtime.putInt("PhaseTicks", getPhaseTicks());
        runtime.putInt("NormalTicks", normalTicks);
        runtime.putInt("RoundsRemaining", roundsRemaining);
        tag.put(RUNTIME_TAG, runtime);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        resetRuntime();
        if (!tag.contains(RUNTIME_TAG, CompoundTag.TAG_COMPOUND)) {
            return;
        }

        CompoundTag runtime = tag.getCompound(RUNTIME_TAG);
        if (!isValidRuntime(runtime)) {
            return;
        }
        CombatPhase restoredPhase = CombatPhase.valueOf(runtime.getString("Phase"));
        phase = restoredPhase;
        entityData.set(DATA_PHASE, (byte) restoredPhase.ordinal());
        entityData.set(DATA_PHASE_TICKS, runtime.getInt("PhaseTicks"));
        normalTicks = runtime.getInt("NormalTicks");
        roundsRemaining = runtime.getInt("RoundsRemaining");
        refreshDimensions();
    }

    private boolean isValidRuntime(CompoundTag runtime) {
        if (runtime.getInt("Version") != RUNTIME_VERSION
                || !runtime.contains("Phase", CompoundTag.TAG_STRING)
                || !runtime.contains("PhaseTicks", CompoundTag.TAG_INT)
                || !runtime.contains("NormalTicks", CompoundTag.TAG_INT)
                || !runtime.contains("RoundsRemaining", CompoundTag.TAG_INT)) {
            return false;
        }

        CombatPhase restoredPhase;
        try {
            restoredPhase = CombatPhase.valueOf(runtime.getString("Phase"));
        } catch (IllegalArgumentException ignored) {
            return false;
        }
        int phaseTicks = runtime.getInt("PhaseTicks");
        int restoredNormalTicks = runtime.getInt("NormalTicks");
        int restoredRounds = runtime.getInt("RoundsRemaining");
        if (restoredPhase == CombatPhase.NORMAL) {
            return phaseTicks == 0 && restoredNormalTicks >= 0 && restoredNormalTicks < balance.normalCycleEnd() && restoredRounds >= 1;
        }
        return phaseTicks >= 0 && phaseTicks < TRANSFORM_TICKS && restoredNormalTicks == balance.normalCycleEnd() && restoredRounds == 0;
    }

    private void resetRuntime() {
        phase = CombatPhase.NORMAL;
        entityData.set(DATA_PHASE, (byte) CombatPhase.NORMAL.ordinal());
        entityData.set(DATA_PHASE_TICKS, 0);
        normalTicks = 0;
        roundsRemaining = 1;
        refreshDimensions();
    }

    String getCombatPhaseName() {
        return phase.name();
    }

    int getNormalTicks() {
        return normalTicks;
    }

    int getRoundsRemaining() {
        return roundsRemaining;
    }

    int getCurrentLogicalSize() {
        return getLogicalSize();
    }

    public enum CombatPhase {
        // 正常跳跃、追击和召唤阶段。
        NORMAL,
        // 传送前缩小身体。
        SHRINKING,
        // 传送后恢复体型。
        ENLARGING;

        private static final IntFunction<CombatPhase> BY_ID = ByIdMap.sparse(Enum::ordinal, values(), NORMAL);

        private static CombatPhase fromOrdinal(int ordinal) {
            return BY_ID.apply(ordinal);
        }
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel serverLevel && !isAlive() && shouldShowMessage()) {
            if (serverLevel.getDifficulty() != Difficulty.PEACEFUL && tryBeginDeathRewardSettlement()) {
                KillBoard.INSTANCE.defeat(getType());
                for (var player : getOnlineCombatParticipants()) {
                    TreasureBagItem.createItemEntity(this, player);
                    if (SlimeRainGameEvent.INSTANCE.started())
                        AchievementUtils.awardAchievement(player, "sticky_situation");
                }
            }
            SlimeRainGameEvent.INSTANCE.checkEnd(this);
        }
    }

    /// @param normalCycleEnd            普通跳跃攻击循环的结束时间点，单位 tick。
    /// @param normalMinionVariation     普通体型一次召唤额外随从数量的随机范围。
    /// @param expertMinionVariantChance 专家模式召唤特殊随从的概率分母。
    public record Balance(int normalCycleEnd, int normalMinionVariation,
                          int expertMinionVariantChance)
            implements CreatureAttributeBuilder.BossBalance {}
}
