package org.confluence.mod.common.entity.boss;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.confluence.lib.util.LibEntityUtils;
import org.confluence.lib.util.LibUtils;
import org.confluence.mod.common.ModCommonConfigs;
import org.confluence.mod.common.data.saved.KillBoard;
import org.confluence.mod.common.entity.ai.BossMinionCoordinator;
import org.confluence.mod.common.entity.ai.bt.BTNode;
import org.confluence.mod.common.entity.ai.bt.BTRoot;
import org.confluence.mod.common.entity.ai.bt.BTStatus;
import org.confluence.mod.common.entity.monster.CreatureAttributeBuilder;
import org.confluence.mod.common.entity.monster.slime.BaseSlime;
import org.confluence.mod.common.gameevent.SlimeRainGameEvent;
import org.confluence.mod.common.init.ModParticleTypes;
import org.confluence.mod.common.init.entity.MonsterEntities;
import org.confluence.mod.common.item.common.TreasureBagItem;
import org.confluence.mod.util.AchievementUtils;
import org.jetbrains.annotations.Nullable;

import java.util.function.IntFunction;

public class KingSlime extends BaseBoss {
    private static final int JUMP_INTERVAL = 20;
    private static final int JUMP_CYCLE = JUMP_INTERVAL * 4;
    private static final String RUNTIME_TAG = "ConfluenceKingSlimeRuntime";
    private static final int TRANSFORM_TICKS = 20;
    private static final int MIN_SIZE = 6;
    private static final int MAX_HEALTH_SIZE_BONUS = 10;
    private static final float MAX_BODY_HEIGHT = 6.0F;
    private static final float BASE_DIMENSION_PER_SIZE = MAX_BODY_HEIGHT / (MIN_SIZE + MAX_HEALTH_SIZE_BONUS);
    private static final float RENDER_SCALE_PER_SIZE = BASE_DIMENSION_PER_SIZE * 2.0F;

    private static final EntityDataAccessor<Byte> DATA_PHASE = SynchedEntityData.defineId(KingSlime.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Integer> DATA_PHASE_TICKS = SynchedEntityData.defineId(KingSlime.class, EntityDataSerializers.INT);

    private static final EntityDataAccessor<Boolean> DATA_HIGH_JUMP = SynchedEntityData.defineId(KingSlime.class, EntityDataSerializers.BOOLEAN);

    private final Balance balance = bossBalance(Balance.class);
    private CombatPhase phase = CombatPhase.NORMAL;
    /// 跳跃序列进度，落地后每刻按当前生命比例推进。
    private int normalTicks;
    private int pursuitTicks;
    private float oldSquish;
    private float squish;
    private float targetSquish;
    private boolean wasOnGround;
    private float clientPhaseTicks;
    private float clientPhaseTicksO;
    private int clientSyncedPhaseTicks;
    private boolean clientPhaseInitialized;
    private int lastDimensionSize = -1;

    public KingSlime(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 800;
        var stepHeight = getAttribute(Attributes.STEP_HEIGHT);
        if (stepHeight != null) stepHeight.setBaseValue(1.0F);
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

    public float getOldSquish() {
        return oldSquish;
    }

    public float getSquish() {
        return squish;
    }

    @Override
    public void tick() {
        this.oldSquish = squish;
        boolean groundedBeforeTick = onGround();
        super.tick();
        int size = getLogicalSize();
        if (size != lastDimensionSize) {
            this.lastDimensionSize = size;
            refreshDimensions();
        }
        if (level().isClientSide) {
            tickClientVisualPhase();
        }
        if (onGround() && !groundedBeforeTick) {
            this.targetSquish = -0.5F;
        } else if (!onGround() && wasOnGround) {
            this.targetSquish = 1.0F;
        }
        if (onGround() && entityData.get(DATA_HIGH_JUMP)) this.targetSquish = -0.85F;
        this.squish += (targetSquish - squish) * 0.5F;
        this.targetSquish *= 0.6F;
        this.wasOnGround = onGround();
        resetFallDistance();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (phase != CombatPhase.NORMAL) {
            return false;
        }

        int slimesBefore = getSlimesLeft();
        boolean hurt = super.hurt(source, amount);
        // 单次非致死命中最多分裂一组。
        if (hurt && isAlive() && !level().isClientSide && getSlimesLeft() < slimesBefore) {
            spawnSplitSlimes();
        }
        return hurt;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_PHASE.equals(key)) {
            this.phase = CombatPhase.fromOrdinal(entityData.get(DATA_PHASE));
            if (level().isClientSide) {
                this.clientPhaseTicks = 0.0F;
                this.clientPhaseTicksO = 0.0F;
                this.clientSyncedPhaseTicks = 0;
                this.clientPhaseInitialized = true;
            }
            refreshDimensions();
        } else if (DATA_PHASE_TICKS.equals(key)) {
            if (level().isClientSide) {
                this.clientSyncedPhaseTicks = Mth.clamp(getPhaseTicks(), 0, TRANSFORM_TICKS);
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
        runtime.putByte("Phase", (byte) phase.ordinal());
        runtime.putInt("PhaseTicks", getPhaseTicks());
        runtime.putInt("NormalTicks", normalTicks);
        runtime.putInt("PursuitTicks", pursuitTicks);
        runtime.putBoolean("HighJump", entityData.get(DATA_HIGH_JUMP));
        tag.put(RUNTIME_TAG, runtime);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        CompoundTag runtime = tag.getCompound(RUNTIME_TAG);
        this.phase = CombatPhase.fromOrdinal(runtime.getByte("Phase"));
        entityData.set(DATA_PHASE, (byte) phase.ordinal());
        entityData.set(DATA_PHASE_TICKS, runtime.getInt("PhaseTicks"));
        this.normalTicks = runtime.getInt("NormalTicks");
        this.pursuitTicks = runtime.getInt("PursuitTicks");
        entityData.set(DATA_HIGH_JUMP, runtime.getBoolean("HighJump"));
        refreshDimensions();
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

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_PHASE, (byte) CombatPhase.NORMAL.ordinal());
        builder.define(DATA_PHASE_TICKS, 0);
        builder.define(DATA_HIGH_JUMP, false);
    }

    @Override
    protected BossEvent.BossBarColor getBossBarColor() {
        return BossEvent.BossBarColor.BLUE;
    }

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

    @Override
    protected boolean hasEntityContactAttack() {
        return phase == CombatPhase.NORMAL;
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        float dimension = BASE_DIMENSION_PER_SIZE * getLogicalSize();
        return EntityDimensions.scalable(dimension, dimension);
    }

    private void tickCombatState() {
        if (level().isClientSide || isNoAi() || isRemoved()) {
            return;
        }
        LivingEntity target = getTarget();
        if (target == null || !target.isAlive() || !canAttack(target)) {
            if (phase != CombatPhase.NORMAL) enterPhase(CombatPhase.NORMAL);
            entityData.set(DATA_HIGH_JUMP, false);
            this.normalTicks = 0;
            this.pursuitTicks = 0;
            if (onGround()) setHorizontalMovement(Vec3.ZERO);
            return;
        }
        switch (phase) {
            case NORMAL -> tickNormalPhase(target);
            case SHRINKING -> tickShrinkingPhase();
            case ENLARGING -> tickEnlargingPhase();
        }
    }

    private void tickNormalPhase(LivingEntity target) {
        Vec3 offset = target.position().subtract(position());
        boolean liquid = isInWater() || isInLava();
        boolean blocked = horizontalCollision || Math.abs(offset.y) > balance.verticalGap() || !hasLineOfSight(target);
        if (getBoundingBox().intersects(target.getBoundingBox())) {
            this.pursuitTicks = 0;
        } else if (blocked || offset.horizontalDistance() > balance.pursuitRange()) {
            this.pursuitTicks++;
        } else {
            this.pursuitTicks = Math.max(0, pursuitTicks - 2);
        }
        if (!onGround() && !liquid) {
            Vec3 motion = getDeltaMovement();
            if (entityData.get(DATA_HIGH_JUMP) && motion.y < 0) {
                setDeltaMovement(motion.add(0, -0.08, 0));
            }
            return;
        }
        if (pursuitTicks >= balance.teleportDelay()) {
            this.pursuitTicks = 0;
            if (findLanding(target) != null) {
                entityData.set(DATA_HIGH_JUMP, false);
                enterPhase(CombatPhase.SHRINKING);
                return;
            }
        }

        double distance = offset.horizontalDistance();
        Vec3 direction = offset.multiply(1, 0, 1).normalize();
        faceHorizontalMovement(direction);
        if (liquid) {
            double speed = selectByDifficulty(0.1F, 0.15F, 0.2F, 0.25F);
            setHorizontalMovement(direction.scale(Math.min(distance, speed)));
            setDeltaMovement(getDeltaMovement().add(0.0, 0.05, 0.0));
        } else {
            setHorizontalMovement(Vec3.ZERO);
        }

        // 空中不累计落地等待时间，液面和陆地共用同一跳跃序列。
        int nextJump = (normalTicks / JUMP_INTERVAL + 1) * JUMP_INTERVAL;
        boolean high = nextJump == JUMP_CYCLE || offset.y > getBbHeight() || horizontalCollision;
        entityData.set(DATA_HIGH_JUMP, high);
        this.normalTicks += jumpPace();
        if (normalTicks < nextJump) return;
        this.normalTicks = nextJump % JUMP_CYCLE;
        jumpTowardTarget(target, offset, high);
    }

    private int jumpPace() {
        return 3 + Math.round((1.0F - getHealth() / getMaxHealth()) * 4);
    }

    private void jumpTowardTarget(LivingEntity target, Vec3 offset, boolean high) {
        double distance = offset.horizontalDistance();
        double lead = Math.min(distance * 0.35, 5.0);
        Vec3 aim = offset.add(target.getDeltaMovement().scale(lead)).multiply(1, 0, 1);
        double limit = stateParameters(CombatPhase.NORMAL).behavior().chargeSpeed() * (isFtw() ? 2.0 : 1.0);
        // 高跳滞空更久，近距离压低水平初速，避免直接越过目标。
        double speed = Math.min(limit, aim.length() / (high ? 10.0 : 8.0));
        double vertical = high ? selectByDifficulty(1.05F, 1.2F, 1.35F, 1.45F) : selectByDifficulty(0.82F, 0.94F, 1.05F, 1.18F) * Mth.clamp(distance / 6.0, 0.6, 1.0);
        Vec3 movement = aim.normalize().scale(speed);
        faceHorizontalMovement(movement);
        setDeltaMovement(movement.x, vertical, movement.z);
        this.hasImpulse = true;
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
            // 恢复体型后的首次落地直接起跳。
            this.normalTicks = JUMP_INTERVAL - jumpPace();
        }
    }

    private void teleportNearTarget() {
        LivingEntity target = getTarget();
        if (target == null) return;
        Vec3 destination = findLanding(target);
        if (destination == null) return;
        if (!isInvisible()) {
            ((ServerLevel) level()).getChunkSource().broadcast(this, new ClientboundLevelParticlesPacket(
                    ModParticleTypes.KING_SLIME_CROWN.get(), true, getX(), getY() + getBbHeight(), getZ(),
                    random.nextFloat() - 0.5F, random.nextFloat() + 0.3F, random.nextFloat() - 0.5F, 1, 0
            ));
        }
        teleportTo(destination.x, destination.y, destination.z);
        setDeltaMovement(Vec3.ZERO);
    }

    // 缩小前确认有落点，传送时按目标新位置和恢复后的碰撞箱重新检查。
    private @Nullable Vec3 findLanding(LivingEntity target) {
        float size = BASE_DIMENSION_PER_SIZE * healthSize();
        EntityDimensions dimensions = EntityDimensions.scalable(size, size);
        double radius = isExpert() ? 10.0 : 5.0;
        double start = isExpert() ? random.nextDouble() * Mth.TWO_PI : Math.toRadians(target.getYRot());
        for (int i = 0; i < 12; i++) {
            double angle = start + i * Mth.TWO_PI / 12;
            BlockPos top = BlockPos.containing(target.getX() + Math.sin(angle) * radius, target.getY() + 4, target.getZ() - Math.cos(angle) * radius);
            if (!LibUtils.hasChunkAt(level(), top)) continue;
            for (int depth = 0; depth <= 16; depth++) {
                BlockPos floor = top.below(depth);
                if (!level().getBlockState(floor).isFaceSturdy(level(), floor, Direction.UP))
                    continue;
                Vec3 feet = Vec3.atBottomCenterOf(floor.above());
                AABB bounds = dimensions.makeBoundingBox(feet);
                if (
                        level().getWorldBorder().isWithinBounds(bounds)
                                && level().noCollision(this, bounds)
                                && !level().containsAnyLiquid(bounds)
                ) {
                    return feet;
                }
                break;
            }
        }
        return null;
    }

    private void enterPhase(CombatPhase newPhase) {
        if (phase != newPhase) setSpecialState(phase, false);
        this.phase = newPhase;
        setSpecialState(newPhase, true);
        entityData.set(DATA_PHASE, (byte) newPhase.ordinal());
        setPhaseTicks(0);
        if (newPhase == CombatPhase.NORMAL) {
            entityData.set(DATA_HIGH_JUMP, false);
            this.normalTicks = 0;
            this.pursuitTicks = 0;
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

    private int healthSize() {
        return Math.round(getHealth() / getMaxHealth() * MAX_HEALTH_SIZE_BONUS) + MIN_SIZE;
    }

    private int getLogicalSize() {
        int maximum = healthSize();
        float factor = switch (phase) {
            case NORMAL -> 1.0F;
            case SHRINKING -> 1.0F - (float) getPhaseTicks() / TRANSFORM_TICKS;
            case ENLARGING -> (float) getPhaseTicks() / TRANSFORM_TICKS;
        };
        return Mth.clamp(Math.round(maximum * factor), 1, maximum);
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

    private void tickClientVisualPhase() {
        this.clientPhaseTicksO = clientPhaseTicks;
        if (phase == CombatPhase.NORMAL) {
            this.clientPhaseTicks = 0.0F;
            this.clientPhaseTicksO = 0.0F;
            this.clientPhaseInitialized = true;
            return;
        }
        if (!clientPhaseInitialized) {
            this.clientPhaseTicks = Mth.clamp(clientSyncedPhaseTicks, 0, TRANSFORM_TICKS);
            this.clientPhaseTicksO = clientPhaseTicks;
            this.clientPhaseInitialized = true;
        }

        float predicted = Math.min(TRANSFORM_TICKS, clientPhaseTicks + 1.0F);
        float correction = Mth.clamp(clientSyncedPhaseTicks - predicted, -0.25F, 0.25F);
        this.clientPhaseTicks = Mth.clamp(predicted + correction, 0.0F, TRANSFORM_TICKS);
    }

    private int getSlimesLeft() {
        return (int) (getHealth() / getMaxHealth() * getTotalSplits());
    }

    private int getTotalSplits() {
        int splits = 20;
        return ModCommonConfigs.KING_SLIME_LARGE_MINIONS.get() ? Math.max(1, splits / 3) : splits;
    }

    private void spawnSplitSlimes() {
        if (!(level() instanceof ServerLevel serverLevel)) {
            return;
        }
        int count = ModCommonConfigs.KING_SLIME_LARGE_MINIONS.get() ? 1 : 1 + random.nextInt(balance.normalMinionVariation());
        for (int index = 0; index < count; index++) {
            boolean spiked = isExpert() && random.nextInt(balance.expertMinionVariantChance()) == 0;
            spawnSlime(serverLevel, spiked ? MonsterEntities.SPIKED_SLIME.get() : MonsterEntities.BLUE_SLIME.get());
        }
    }

    private void spawnSlime(ServerLevel serverLevel, EntityType<? extends BaseSlime> slimeType) {
        BaseSlime slime = slimeType.create(serverLevel);
        if (slime == null) return;
        if (ModCommonConfigs.KING_SLIME_LARGE_MINIONS.get()) slime.setSlimeSize(4);
        slime.setPos(getX() + (random.nextFloat() - 0.5F) * 2.0F, getY() + 0.5, getZ() + (random.nextFloat() - 0.5F) * 2.0F);
        // 分裂出的史莱姆只继承初始目标，史莱姆王死亡后仍独立活动。
        slime.setTarget(getTarget());
        BossMinionCoordinator.faceTargetImmediately(slime, slime.getTarget());
        serverLevel.addFreshEntity(slime);
    }

    /// 缩小和恢复期间免疫伤害，也不造成接触伤害。
    public enum CombatPhase {
        // 落地后推进跳跃节奏，每四跳以高跳收尾。追击受阻且找到落点后开始缩小。
        NORMAL,
        // 停止水平移动并缩小，结束时重新检查落点，传送失败则原地恢复。
        SHRINKING,
        // 逐步恢复到当前生命值对应的体型，回到常态后首次落地即可起跳。
        ENLARGING;

        private static final IntFunction<CombatPhase> BY_ID = ByIdMap.sparse(Enum::ordinal, values(), NORMAL);

        private static CombatPhase fromOrdinal(int ordinal) {
            return BY_ID.apply(ordinal);
        }
    }

    /// @param teleportDelay           追击受阻后尝试传送的等待时间，单位为刻。
    /// @param pursuitRange            超出该水平距离时累计追击时间，单位为格。
    /// @param verticalGap             触发传送计时的垂直距离，单位为格。
    /// @param normalMinionVariation     普通体型一次召唤额外随从数量的随机范围。
    /// @param expertMinionVariantChance 专家模式召唤特殊随从的概率分母。
    public record Balance(
            int teleportDelay, double pursuitRange, double verticalGap,
            int normalMinionVariation, int expertMinionVariantChance
    ) implements CreatureAttributeBuilder.BossBalance {}
}
