package org.confluence.mod.common.entity.boss;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.ByIdMap;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.level.pathfinder.Target;
import net.minecraft.world.phys.Vec3;
import org.confluence.lib.util.LibEntityUtils;
import org.confluence.lib.util.LibUtils;
import org.confluence.mod.common.data.saved.KillBoard;
import org.confluence.mod.common.entity.ai.EnemyWalkNodeEvaluator;
import org.confluence.mod.common.entity.ai.bt.BTNode;
import org.confluence.mod.common.entity.ai.bt.BTRoot;
import org.confluence.mod.common.entity.ai.bt.leaf.WaitAction;
import org.confluence.mod.common.entity.monster.CreatureAttributeBuilder;
import org.confluence.mod.common.entity.projectile.DeerclopsIcePillarProjectile;
import org.confluence.mod.common.entity.projectile.DeerclopsShadowHandProjectile;
import org.confluence.mod.common.entity.projectile.DeerclopsThrownIceProjectile;
import org.confluence.mod.common.init.ModSoundEvents;
import org.confluence.mod.common.init.entity.ModEntities;
import org.confluence.mod.common.item.common.TreasureBagItem;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;

import java.util.function.IntFunction;

public class DeerClops extends BaseBoss {
    private static final EntityDataAccessor<Integer> DATA_COMBAT_STATE = SynchedEntityData.defineId(DeerClops.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_FAR_INVULNERABLE = SynchedEntityData.defineId(DeerClops.class, EntityDataSerializers.BOOLEAN);

    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("Walk");
    private static final RawAnimation STAND = RawAnimation.begin().thenLoop("Stand");
    private static final RawAnimation ICE = RawAnimation.begin().thenPlay("Ice");
    private static final RawAnimation ROAR = RawAnimation.begin().thenPlay("Roar");
    private static final RawAnimation ROARING = RawAnimation.begin().thenLoop("Roaring");

    /// 首次锁定目标后的咆哮预备与正式咆哮各持续的时间，单位为刻。
    private static final int INTRO_STAGE_TICKS = 10;
    /// 进入冰击动作到生成冰刺、抛冰或暗影之手的等待时间，单位为刻。
    private static final int ATTACK_WINDUP_TICKS = 12;
    /// 一次冰击动作的最短总时间，单位为刻；必须不小于蓄力时间。
    private static final int ATTACK_TOTAL_TICKS = 15;
    /// 一次冰击结束到允许再次开始攻击的基础间隔，单位为刻。
    private static final int ATTACK_COOLDOWN_TICKS = 30;
    /// 追击时水平位移持续不足阈值多少 tick 后尝试越障跳跃。
    private static final int STUCK_TICKS_BEFORE_JUMP = 8;
    /// 一次越障跳跃后再次允许跳跃的间隔，单位为刻。
    private static final int TRAVERSAL_JUMP_COOLDOWN = 12;
    /// 停止向目标靠近、转为原地面向目标的距离，单位格，按三维距离计算。
    private static final double PREFERRED_RANGE = 7.0;
    /// 寻路受阻且离目标超过此距离时可开始穿墙追击，单位格，按三维距离计算。
    private static final double PHASE_START_RANGE = 18.0;
    /// 穿墙追击接近目标后尝试回到实体碰撞状态的距离，单位格；须小于开始阈值。
    private static final double PHASE_END_RANGE = 7.0;
    /// 正常攻击与远距无敌的边界，单位格；超过时停止攻击并进入无敌状态。
    private static final double MAXIMUM_ATTACK_RANGE = 30.0;
    /// 近身冰刺与远程抛冰的水平距离分界，单位格。
    private static final double THROWN_ICE_RANGE = 12.0;
    /// 穿墙追击要求的连续水平停滞时间，单位为刻；同时要求视线受阻或目标明显高于巨鹿。
    private static final int PHASE_STUCK_TICKS = 20;
    /// 近身目标高于巨鹿多少格时改用暗影之手，单位格。
    private static final double SHADOW_HAND_HEIGHT = 5.0;
    /// 越障跳跃设置的最低竖直初速度，单位为格/刻。
    private static final double TRAVERSAL_JUMP_SPEED = 0.85;
    /// 越障跳跃补足的水平前进速度，单位为格/刻。
    private static final double TRAVERSAL_FORWARD_SPEED = 0.28;

    /// 持续咆哮开始后施加缓慢的时刻，单位为刻。
    private static final int ROAR_SLOW_APPLY_TICK = 10;
    /// 持续咆哮动作的时长，单位为刻。
    private static final int ROAR_DURATION_TICKS = 20;
    /// 专家模式被动暗影手搜索玩家的距离，单位格。
    private static final double PASSIVE_HAND_TARGET_RANGE = 75.0;
    /// 被动暗影手按玩家当前速度预测位置的时间，单位为刻。
    private static final double PASSIVE_HAND_LEAD_TICKS = 10.0;
    /// 主动暗影手第一轮出生点与目标的水平距离，单位格。
    private static final double SHADOW_HAND_FORMATION_RADIUS = 4.5;
    /// 追击与穿墙时每 tick 允许的最大水平转角，单位度。
    private static final float COMBAT_TURN_DEGREES = 30.0F;
    /// 视线受阻判据之外，目标高于巨鹿多少格也允许穿墙追击。
    private static final double PHASE_TARGET_HEIGHT = 3.0;

    /// 被动暗影手随机使用的外观或攻击变体数量。
    private static final int PASSIVE_HAND_VARIANTS = 3;

    private final Balance balance = bossBalance(Balance.class);
    private int stateTicks;
    private int attackCooldown;
    private boolean introComplete;
    private int elevatedTicks;
    private int iceAttackCount;
    private Vec3 throwTarget = Vec3.ZERO;
    private Vec3 attackFacingDirection = new Vec3(0.0, 0.0, 1.0);
    private float attackFacingYaw;
    private Vec3 lastSolidPosition;
    private int traversalJumpCooldown;
    private int stuckTicks;
    private double lastChaseX;
    private double lastChaseZ;
    private boolean hasLastChasePosition;
    private int passiveHandTicks;
    private int passiveHandWave;
    private int roarCooldown = balance.roarIntervalTicks();

    public DeerClops(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 1500;
        var stepHeight = getAttribute(Attributes.STEP_HEIGHT);
        if (stepHeight != null) stepHeight.setBaseValue(1.0F);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new GroundPathNavigation(this, level) {
            @Override
            protected PathFinder createPathFinder(int maxVisitedNodes) {
                nodeEvaluator = new DeerClopsNodeEvaluator();
                return new PathFinder(nodeEvaluator, maxVisitedNodes);
            }
        };
    }

    /// 寻路节点表示占地的最小角，移动控制会加回半个占地宽度。起点和终点都按实体中心对齐。
    private static final class DeerClopsNodeEvaluator extends EnemyWalkNodeEvaluator {
        @Override
        protected Node getStartNode(BlockPos pos) {
            double offset = (entityWidth - 1) * 0.5;
            BlockPos start = BlockPos.containing(mob.getX() - offset, pos.getY(), mob.getZ() - offset);
            return super.getStartNode(canStartAt(start) ? start : pos);
        }

        @Override
        public Target getTarget(double x, double y, double z) {
            double offset = (entityWidth - 1) * 0.5;
            return super.getTarget(x - offset, y, z - offset);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!isAlive() || level().isClientSide) {
            return;
        }
        if (traversalJumpCooldown > 0) {
            this.traversalJumpCooldown--;
        }

        LivingEntity target = getTarget();
        if (target == null || !target.isAlive()) {
            tickWithoutCombatTarget();
            return;
        }

        if (!introComplete) {
            tickIntro();
            return;
        }
        tickPassiveShadowHands();
        tickCombat(target);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("IntroComplete", introComplete);
        tag.putInt("AttackCooldown", attackCooldown);
        tag.putInt("ElevatedTicks", elevatedTicks);
        tag.putInt("IceAttackCount", iceAttackCount);
        tag.putInt("PassiveHandTicks", passiveHandTicks);
        tag.putInt("PassiveHandWave", passiveHandWave);
        tag.putInt("RoarCooldown", roarCooldown);
        tag.putInt("TraversalJumpCooldown", traversalJumpCooldown);
        tag.putFloat("AttackFacingYaw", attackFacingYaw);
        saveVector(tag, "ThrowTarget", throwTarget);
        saveVector(tag, "AttackFacingDirection", attackFacingDirection);
        tag.putInt("State", getCombatState().ordinal());
        tag.putInt("StateTicks", stateTicks);
        tag.putBoolean("Phasing", noPhysics);
        if (lastSolidPosition != null) saveVector(tag, "Solid", lastSolidPosition);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("IntroComplete")) {
            this.introComplete = tag.getBoolean("IntroComplete");
            this.attackCooldown = tag.getInt("AttackCooldown");
            this.elevatedTicks = tag.getInt("ElevatedTicks");
            this.iceAttackCount = tag.getInt("IceAttackCount");
            this.passiveHandTicks = tag.getInt("PassiveHandTicks");
            this.passiveHandWave = tag.getInt("PassiveHandWave");
            this.roarCooldown = tag.getInt("RoarCooldown");
            this.traversalJumpCooldown = tag.getInt("TraversalJumpCooldown");
            this.attackFacingYaw = tag.getFloat("AttackFacingYaw");
            this.throwTarget = loadVector(tag, "ThrowTarget");
            this.attackFacingDirection = loadVector(tag, "AttackFacingDirection");
            setCombatState(CombatState.fromOrdinal(tag.getInt("State")));
            this.stateTicks = tag.getInt("StateTicks");
            this.noPhysics = tag.getBoolean("Phasing");
            setNoGravity(noPhysics);
            if (tag.contains("SolidX")) this.lastSolidPosition = loadVector(tag, "Solid");
        }
    }

    public boolean isFarForInvulnerable() {
        return entityData.get(DATA_FAR_INVULNERABLE);
    }

    public CombatState getCombatState() {
        int state = entityData.get(DATA_COMBAT_STATE);
        return CombatState.fromOrdinal(state);
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return isFarForInvulnerable()
                && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                || super.isInvulnerableTo(source);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "Controller", 5, state -> state.setAndContinue(switch (getCombatState()) {
            case ROAR, SHADOW_HAND -> ROAR;
            case ROARING -> ROARING;
            case ATTACK, THROW -> ICE;
            case IDLE, CHASE -> state.isMoving() ? WALK : STAND;
        })));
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
        builder.define(DATA_FAR_INVULNERABLE, false);
    }

    @Override
    protected BTRoot createBT() {
        /// 具体战斗由 tick 中的显式状态机负责。保留一个永远等待的行为树，
        /// 是为了继续遵守 BaseMonster 的统一注册约定，同时避免原版 Goal
        /// 与状态机争抢导航、转向和攻击时序。
        return new BTRoot() {
            @Override
            protected BTNode createTree() {
                return new WaitAction(Integer.MAX_VALUE);
            }
        };
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSoundEvents.DEERCLOPS_SCREAM.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSoundEvents.DEERCLOPS_HIT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSoundEvents.DEERCLOPS_DEATH.get();
    }

    /// 按血量缩短暗影手间隔；多人按轮次分组，避免同一刻向所有玩家堆叠弹幕。
    private void tickPassiveShadowHands() {
        if (!isExpert() || !(level() instanceof ServerLevel serverLevel)) {
            this.passiveHandTicks = 0;
            return;
        }
        int interval = Math.round(balance.passiveHandBaseInterval() + balance.passiveHandBaseInterval() * getHealth() / getMaxHealth());
        if (++this.passiveHandTicks < interval) return;
        this.passiveHandTicks = 0;
        this.passiveHandWave = (passiveHandWave + 1) % 3;
        for (Player player : serverLevel.players()) {
            if (!isValidCurrentCombatPlayer(player) || distanceToSqr(player) > PASSIVE_HAND_TARGET_RANGE * PASSIVE_HAND_TARGET_RANGE
                    || Math.floorMod(player.getId(), 3) != passiveHandWave) continue;
            DeerclopsShadowHandProjectile hand = ModEntities.SHADOW_HAND.get().create(level());
            if (hand == null) continue;
            Vec3 center = player.getBoundingBox().getCenter();
            Vec3 origin = findShadowHandOrigin(center, 0, random.nextDouble() * Math.PI * 2.0, hand);
            if (origin == null) continue;
            Vec3 predicted = center.add(player.getKnownMovement().scale(PASSIVE_HAND_LEAD_TICKS));
            hand.configurePassive(this, origin, predicted.subtract(origin),
                    (float) getAttributeValue(Attributes.ATTACK_DAMAGE), random.nextInt(PASSIVE_HAND_VARIANTS) + 1);
            if (!serverLevel.addFreshEntity(hand)) hand.discard();
        }
    }

    private void tickIntro() {
        navigation.stop();
        resetTraversalTracking();
        setFarInvulnerable(false);
        CombatState state = getCombatState();
        if (state != CombatState.ROAR && state != CombatState.ROARING) {
            setCombatState(CombatState.ROAR);
            return;
        }
        if (++this.stateTicks < INTRO_STAGE_TICKS) {
            return;
        }
        if (state == CombatState.ROAR) {
            setCombatState(CombatState.ROARING);
        } else {
            this.introComplete = true;
            applyRoarSlow();
            this.attackCooldown = ATTACK_COOLDOWN_TICKS;
            setCombatState(CombatState.CHASE);
        }
    }

    private void applyRoarSlow() {
        for (LivingEntity victim : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(balance.roarSlowRange()), this::canAttack)) {
            if (!victim.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)) {
                victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, balance.roarSlowTicks()));
            }
        }
    }

    private void tickCombat(LivingEntity target) {
        double distanceSqr = distanceToSqr(target);
        boolean outsideAttackRange = distanceSqr > MAXIMUM_ATTACK_RANGE * MAXIMUM_ATTACK_RANGE;
        setFarInvulnerable(outsideAttackRange);
        boolean elevated = !outsideAttackRange && target.getY() - getY() > SHADOW_HAND_HEIGHT;
        this.elevatedTicks = elevated ? elevatedTicks + 1 : 0;
        if (attackCooldown > 0) this.attackCooldown--;
        if (roarCooldown > 0) this.roarCooldown--;

        if (getCombatState() == CombatState.ROARING) {
            navigation.stop();
            if (++this.stateTicks == ROAR_SLOW_APPLY_TICK) applyRoarSlow();
            if (stateTicks >= ROAR_DURATION_TICKS) setCombatState(CombatState.CHASE);
            return;
        }
        CombatState state = getCombatState();
        if (state == CombatState.ATTACK || state == CombatState.THROW || state == CombatState.SHADOW_HAND) {
            tickAttack(state, target);
            return;
        }
        boolean blockedPursuit = stuckTicks >= PHASE_STUCK_TICKS
                && (!getSensing().hasLineOfSight(target) || target.getY() - getY() > PHASE_TARGET_HEIGHT);
        if (noPhysics || distanceSqr > PHASE_START_RANGE * PHASE_START_RANGE && blockedPursuit) {
            if (!noPhysics && level().noCollision(this)) this.lastSolidPosition = position();
            if (distanceSqr <= PHASE_END_RANGE * PHASE_END_RANGE && level().noCollision(this)) {
                finishPhasing();
            } else {
                navigation.stop();
                resetTraversalTracking();
                this.noPhysics = true;
                setNoGravity(true);
                setCombatState(CombatState.CHASE);
                Vec3 direction = target.position().subtract(position()).normalize();
                setDeltaMovement(direction.scale(balance.phaseChaseSpeed()));
                faceCombatDirection(direction.multiply(1.0, 0.0, 1.0), COMBAT_TURN_DEGREES, 0.0F);
                return;
            }
        }

        setCombatState(CombatState.CHASE);
        setXRot(0.0F);
        if (distanceSqr > PREFERRED_RANGE * PREFERRED_RANGE) {
            boolean pathStarted = navigation.moveTo(target, 1.0);
            if (tryTraversalJump(target, pathStarted)) return;
        } else {
            navigation.stop();
            resetTraversalTracking();
            faceCombatDirection(target.position().subtract(position()).multiply(1.0, 0.0, 1.0), COMBAT_TURN_DEGREES, 0.0F);
        }
        if (outsideAttackRange || !onGround()) return;
        if (roarCooldown == 0) {
            this.roarCooldown = balance.roarIntervalTicks();
            this.iceAttackCount = 0;
            navigation.stop();
            setCombatState(CombatState.ROARING);
            playSound(ModSoundEvents.ROAR.get());
            return;
        }
        if (attackCooldown > 0) return;

        Vec3 offset = target.position().subtract(position());
        double distance = offset.horizontalDistance();
        if (elevated && distance < THROWN_ICE_RANGE && elevatedTicks < balance.highTargetTicks())
            return;
        navigation.stop();
        lockAttackFacing(target);
        if (elevatedTicks >= balance.highTargetTicks()) {
            setCombatState(CombatState.SHADOW_HAND);
            playSound(ModSoundEvents.ROAR.get());
        } else if (distance >= THROWN_ICE_RANGE || offset.y < -SHADOW_HAND_HEIGHT) {
            this.throwTarget = target.getBoundingBox().getCenter();
            setCombatState(CombatState.THROW);
        } else {
            setCombatState(CombatState.ATTACK);
        }
    }

    private void tickAttack(CombatState state, LivingEntity target) {
        navigation.stop();
        resetTraversalTracking();
        applyLockedAttackFacing();
        var parameters = stateParameters(CombatState.ATTACK);
        int windup = parameters.behavior().windupTicksOr(ATTACK_WINDUP_TICKS);
        if (++this.stateTicks == windup) {
            switch (state) {
                case ATTACK -> {
                    if (!onGround()) {
                        setCombatState(CombatState.CHASE);
                        return;
                    }
                    spawnIceWave(attackFacingDirection);
                    if (++this.iceAttackCount == 3) {
                        spawnIceWave(attackFacingDirection.reverse());
                        this.iceAttackCount = 0;
                    }
                }
                case THROW -> {
                    this.iceAttackCount = 0;
                    spawnThrownIce();
                }
                case SHADOW_HAND -> {
                    this.iceAttackCount = 0;
                    this.elevatedTicks = 0;
                    spawnShadowHands(target);
                }
            }
        }
        if (stateTicks >= Math.max(windup, parameters.durationOr(ATTACK_TOTAL_TICKS))) {
            this.attackCooldown = parameters.attackIntervalOr(ATTACK_COOLDOWN_TICKS);
            setCombatState(CombatState.CHASE);
        }
    }

    private void lockAttackFacing(LivingEntity target) {
        Vec3 direction = target.position().subtract(position()).multiply(1.0, 0.0, 1.0);
        if (direction.lengthSqr() < 1.0E-6) {
            direction = getLookAngle().multiply(1.0, 0.0, 1.0);
        }
        if (direction.lengthSqr() >= 1.0E-6) {
            this.attackFacingDirection = direction.normalize();
            this.attackFacingYaw = (float) Math.toDegrees(Math.atan2(-attackFacingDirection.x, attackFacingDirection.z));
        } else {
            this.attackFacingYaw = getYRot();
        }
        applyLockedAttackFacing();
    }

    private void applyLockedAttackFacing() {
        LibEntityUtils.setEntityYaw(this, attackFacingYaw);
        this.yRotO = attackFacingYaw;
        this.yBodyRotO = attackFacingYaw;
        this.yHeadRotO = attackFacingYaw;
    }

    private void spawnThrownIce() {
        Vec3 origin = position().add(attackFacingDirection.scale(getBbWidth() * 0.5)).add(0, 1.5, 0);
        for (int i = 0; i < balance.thrownIceCount(); i++) {
            DeerclopsThrownIceProjectile ice = ModEntities.THROWN_ICE_PROJECTILE.get().create(level());
            if (ice == null) continue;
            Vec3 landing = throwTarget.add(random.nextDouble() * 8 - 4, 0, random.nextDouble() * 8 - 4);
            ice.configure(this, origin, landing, (float) getAttributeValue(Attributes.ATTACK_DAMAGE));
            level().addFreshEntity(ice);
        }
    }

    private void spawnShadowHands(LivingEntity target) {
        Vec3 center = target.getBoundingBox().getCenter();
        double formationRotation = random.nextDouble() * Math.PI * 2.0;
        for (int index = 0; index < balance.shadowHandCount(); index++) {
            DeerclopsShadowHandProjectile projectile = ModEntities.SHADOW_HAND.get().create(level());
            if (projectile == null) {
                continue;
            }
            Vec3 origin = findShadowHandOrigin(center, index, formationRotation, projectile);
            if (origin == null) continue;
            Vec3 direction = center.subtract(origin);
            projectile.configure(this, origin, direction, (float) getAttributeValue(Attributes.ATTACK_DAMAGE));
            level().addFreshEntity(projectile);
        }
    }

    // 优先按圆周均分方位，洞壁遮挡时再从邻近高度和球面取点。
    private @Nullable Vec3 findShadowHandOrigin(Vec3 center, int handIndex, double formationRotation, DeerclopsShadowHandProjectile projectile) {
        double angle = formationRotation + handIndex * Math.PI * 2.0 / balance.shadowHandCount();
        Vec3 radial = new Vec3(Math.cos(angle), 0, Math.sin(angle)).scale(SHADOW_HAND_FORMATION_RADIUS);
        for (int attempt = 0; attempt < 5; attempt++) {
            Vec3 origin = center.add(radial).add(0, (handIndex % 2 == 0 ? 1 : -1) * 2.0 + attempt, 0);
            projectile.setPos(origin);
            if (isUsableShadowHandOrigin(projectile, origin)) return origin;
        }
        for (int attempt = 0; attempt < 12; attempt++) {
            Vec3 origin = center.add(randomSphereOffset(SHADOW_HAND_FORMATION_RADIUS));
            projectile.setPos(origin);
            if (isUsableShadowHandOrigin(projectile, origin)) return origin;
        }
        return null;
    }

    private boolean isUsableShadowHandOrigin(DeerclopsShadowHandProjectile projectile, Vec3 origin) {
        return LibUtils.hasChunkAt(level(), BlockPos.containing(origin))
                && level().noCollision(projectile, projectile.getBoundingBox());
    }

    private Vec3 randomSphereOffset(double radius) {
        double azimuth = random.nextDouble() * Math.PI * 2.0;
        double cosine = random.nextDouble() * 2.0 - 1.0;
        double horizontal = Math.sqrt(1.0 - cosine * cosine);
        return new Vec3(Math.cos(azimuth) * horizontal * radius, cosine * radius, Math.sin(azimuth) * horizontal * radius);
    }

    private void spawnIceWave(Vec3 direction) {
        DeerclopsIcePillarProjectile wave = ModEntities.ICE_PILLAR.get().create(level());
        if (wave == null) return;
        wave.configure(this, direction, (float) getAttributeValue(Attributes.ATTACK_DAMAGE));
        level().addFreshEntity(wave);
    }

    private void finishPhasing() {
        if (!noPhysics) return;
        if (!level().noCollision(this) && lastSolidPosition != null && level().noCollision(this, getBoundingBox().move(lastSolidPosition.subtract(position()))))
            setPos(lastSolidPosition);
        this.noPhysics = false;
        setNoGravity(false);
        setDeltaMovement(Vec3.ZERO);
        this.lastSolidPosition = null;
    }

    private void tickWithoutCombatTarget() {
        finishPhasing();
        navigation.stop();
        setFarInvulnerable(false);
        resetTraversalTracking();
        this.elevatedTicks = 0;
        this.iceAttackCount = 0;
        setCombatState(CombatState.IDLE);
    }

    /// 在正常寻路无法跨越地形时执行一次受控跳跃。
    ///
    /// 大体型碰撞箱遇到台阶、短墙或无法生成完整路径时会长时间贴住障碍。
    /// 这里仍让导航决定路线，仅在水平碰撞、连续停滞，或目标
    /// 明显更高且本次寻路失败时介入。跳跃带有冷却并检查上方空间，因此不会退化成
    /// 持续兔子跳，也不会在低矮洞穴里把 Boss 反复顶向天花板。
    ///
    /// @return 本 tick 是否真正提交了跳跃速度
    private boolean tryTraversalJump(LivingEntity target, boolean pathStarted) {
        updateTraversalStuckState();
        boolean targetAbove = target.getY() - getY() > 0.75;
        boolean needsRecovery = horizontalCollision
                || stuckTicks >= STUCK_TICKS_BEFORE_JUMP
                || (!pathStarted && targetAbove);
        if (!needsRecovery || traversalJumpCooldown > 0 || !onGround()) {
            return false;
        }

        Vec3 horizontal = target.position().subtract(position()).multiply(1.0, 0.0, 1.0);
        if (horizontal.lengthSqr() < 1.0E-6) {
            return false;
        }
        Vec3 direction = horizontal.normalize();

        /// 以跳过一格障碍后的包围盒检查净空。实体当前仍贴地，若只上移不足一格，
        /// 检查会把本来能够越过的台阶误判为阻挡。
        if (!level().noCollision(this, getBoundingBox().move(direction.x * 0.8, 1.1, direction.z * 0.8))) {
            return false;
        }

        Vec3 movement = getDeltaMovement();
        double currentForward = movement.x * direction.x
                + movement.z * direction.z;
        double addedForward = Math.max(0.0, TRAVERSAL_FORWARD_SPEED - currentForward);
        setDeltaMovement(movement.x + direction.x * addedForward, Math.max(movement.y, TRAVERSAL_JUMP_SPEED), movement.z + direction.z * addedForward);
        this.hasImpulse = true;
        this.traversalJumpCooldown = TRAVERSAL_JUMP_COOLDOWN;
        this.stuckTicks = 0;
        navigation.stop();
        return true;
    }

    /// 只按水平位移判断追击是否停滞，避免正常起跳和落地的垂直运动把计数清零。
    private void updateTraversalStuckState() {
        if (!hasLastChasePosition) {
            this.lastChaseX = getX();
            this.lastChaseZ = getZ();
            this.hasLastChasePosition = true;
            this.stuckTicks = 0;
            return;
        }
        double deltaX = getX() - lastChaseX;
        double deltaZ = getZ() - lastChaseZ;
        if (deltaX * deltaX + deltaZ * deltaZ < 0.0025) {
            this.stuckTicks++;
        } else {
            this.stuckTicks = 0;
        }
        this.lastChaseX = getX();
        this.lastChaseZ = getZ();
    }

    private void resetTraversalTracking() {
        this.stuckTicks = 0;
        this.hasLastChasePosition = false;
    }

    private void setFarInvulnerable(boolean value) {
        entityData.set(DATA_FAR_INVULNERABLE, value);
    }

    private void setCombatState(CombatState state) {
        if (getCombatState() == state) {
            return;
        }
        setSpecialState(getCombatState(), false);
        entityData.set(DATA_COMBAT_STATE, state.ordinal());
        setSpecialState(state, true);
        this.stateTicks = 0;
    }

    public enum CombatState {
        // 等待下一次攻击。
        IDLE,
        // 进入吼叫的起手阶段。
        ROAR,
        // 持续播放吼叫并推进登场阶段。
        ROARING,
        // 追赶玩家，按距离选择攻击。
        CHASE,
        // 沿起手方向释放冰刺，连续第三次同时向身后释放。
        ATTACK,
        // 锁定远处落点，抛出一组冰块。
        THROW,
        // 目标持续居高时咆哮，召唤暗影手包围目标。
        SHADOW_HAND;

        private static final IntFunction<CombatState> BY_ID = ByIdMap.sparse(Enum::ordinal, values(), IDLE);

        private static CombatState fromOrdinal(int ordinal) {
            return BY_ID.apply(ordinal);
        }
    }

    /// @param thrownIceCount          目标在抛冰距离外时，一次攻击生成的抛冰实体数量。
    /// @param roarIntervalTicks       两次咆哮起手之间的间隔，单位为刻。
    /// @param roarSlowRange           咆哮可施加缓慢的玩家搜索半径，单位格。
    /// @param roarSlowTicks           咆哮施加的缓慢持续时间，单位为刻。
    /// @param passiveHandBaseInterval 专家模式被动暗影手的基础间隔，单位为刻；额外间隔随当前生命比例增加。
    /// @param shadowHandCount         一次主动暗影手攻击生成的实体数量。
    /// @param highTargetTicks         目标持续位于高处多久后召唤暗影手，单位为刻。
    /// @param phaseChaseSpeed         穿墙追击的移动速度，单位为格/刻。
    public record Balance(
            int thrownIceCount, int roarIntervalTicks, double roarSlowRange, int roarSlowTicks,
            float passiveHandBaseInterval, int shadowHandCount, int highTargetTicks,
            double phaseChaseSpeed
    ) implements CreatureAttributeBuilder.BossBalance {}
}
