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
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.confluence.lib.util.LibEntityUtils;
import org.confluence.lib.util.LibUtils;
import org.confluence.mod.common.data.saved.KillBoard;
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
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;

import java.util.function.IntFunction;

/// 独眼巨鹿 Boss。
///
/// 战斗流程由服务端状态机统一驱动：首次锁定玩家时依次播放咆哮准备和持续咆哮，
/// 随后在追击与冰击之间循环。冰击根据目标位置选择抛冰、暗影之手或地面冰柱；
/// 玩家离得过远时 Boss 会停止攻击并进入无敌状态，避免远距离无风险消耗。
///
/// 远距离追击时可穿越障碍，不破坏环境；脱战仍由 {@link BaseBoss} 统一计时。
/// 所有计时和弹幕生成都只在服务端执行，
/// 客户端仅根据同步状态选择动画和无敌纹理。
public class DeerClops extends BaseBoss {
    private static final EntityDataAccessor<Integer> DATA_COMBAT_STATE = SynchedEntityData.defineId(DeerClops.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_FAR_INVULNERABLE = SynchedEntityData.defineId(DeerClops.class, EntityDataSerializers.BOOLEAN);

    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("Walk");
    private static final RawAnimation STAND = RawAnimation.begin().thenLoop("Stand");
    private static final RawAnimation ICE = RawAnimation.begin().thenPlay("Ice");
    private static final RawAnimation ROAR = RawAnimation.begin().thenPlay("Roar");
    private static final RawAnimation ROARING = RawAnimation.begin().thenLoop("Roaring");

    /// 首次锁定目标后的咆哮预备与正式咆哮各持续的时间，单位 tick。
    private static final int INTRO_STAGE_TICKS = 10;
    /// 进入冰击动作到生成冰刺、抛冰或暗影之手的等待时间，单位 tick。
    private static final int ATTACK_WINDUP_TICKS = 12;
    /// 一次冰击动作的最短总时间，单位 tick；必须不小于蓄力时间。
    private static final int ATTACK_TOTAL_TICKS = 15;
    /// 一次冰击结束到允许再次开始攻击的基础间隔，单位 tick。
    private static final int ATTACK_COOLDOWN_TICKS = 30;
    /// 冰刺波逐 tick 扩张的轮数；最后一轮向前延伸约 27 格。
    private static final int ICE_WAVE_STEPS = 16;
    /// 追击时水平位移持续不足阈值多少 tick 后尝试越障跳跃。
    private static final int STUCK_TICKS_BEFORE_JUMP = 8;
    /// 一次越障跳跃后再次允许跳跃的间隔，单位 tick。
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
    private static final double THROWN_ICE_RANGE = 14.0;
    /// 穿墙追击要求的连续水平停滞时间，单位 tick；同时要求视线受阻或目标明显高于巨鹿。
    private static final int PHASE_STUCK_TICKS = 20;
    /// 近身目标高于巨鹿多少格时改用暗影之手，单位格。
    private static final double SHADOW_HAND_HEIGHT = 5.0;
    /// 越障跳跃设置的最低竖直初速度，单位格/tick。
    private static final double TRAVERSAL_JUMP_SPEED = 0.85;
    /// 越障跳跃补足的水平前进速度，单位格/tick。
    private static final double TRAVERSAL_FORWARD_SPEED = 0.28;

    /// 持续咆哮开始后施加缓慢的时刻，单位 tick。
    private static final int ROAR_SLOW_APPLY_TICK = 10;
    /// 持续咆哮动作的时长，单位 tick。
    private static final int ROAR_DURATION_TICKS = 20;
    /// 专家模式被动暗影手搜索玩家的距离，单位格。
    private static final double PASSIVE_HAND_TARGET_RANGE = 75.0;
    /// 被动暗影手按玩家当前速度预测位置的时间，单位 tick。
    private static final double PASSIVE_HAND_LEAD_TICKS = 10.0;
    /// 主动暗影手第一轮出生点与目标的水平距离，单位格。
    private static final double SHADOW_HAND_FORMATION_RADIUS = 4.5;
    /// 追击与穿墙时每 tick 允许的最大水平转角，单位度。
    private static final float COMBAT_TURN_DEGREES = 30.0F;
    /// 视线受阻判据之外，目标高于巨鹿多少格也允许穿墙追击。
    private static final double PHASE_TARGET_HEIGHT = 3.0;
    /// 冰刺近身冲击向水平两侧扩张的碰撞范围，单位格。
    private static final double FEET_HIT_PADDING = 0.75;
    /// 冰刺近身冲击的碰撞高度，单位格。
    private static final double FEET_HIT_HEIGHT = 2.2;

    /// 被动暗影手随机使用的外观或攻击变体数量。
    private static final int PASSIVE_HAND_VARIANTS = 3;

    private final Balance balance = bossBalance(Balance.class);
    private int stateTicks;
    private int attackCooldown;
    private boolean introComplete;
    private int iceWaveStep = -1;
    private int iceAttackCount;
    private Vec3 iceWaveOrigin = Vec3.ZERO;
    private Vec3 iceWaveDirection = Vec3.ZERO;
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
    public void tick() {
        super.tick();
        if (!isAlive() || level().isClientSide) {
            return;
        }
        if (traversalJumpCooldown > 0) {
            traversalJumpCooldown--;
        }

        tickIceWave();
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

    /// 按血量缩短暗影手间隔；多人按轮次分组，避免同一刻向所有玩家堆叠弹幕。
    private void tickPassiveShadowHands() {
        if (!isExpert() || !(level() instanceof ServerLevel serverLevel)) {
            passiveHandTicks = 0;
            return;
        }
        int interval = Math.round(balance.passiveHandBaseInterval() + balance.passiveHandBaseInterval() * getHealth() / getMaxHealth());
        if (++passiveHandTicks < interval) return;
        passiveHandTicks = 0;
        passiveHandWave = (passiveHandWave + 1) % 3;
        for (Player player : serverLevel.players()) {
            if (!isValidCurrentCombatPlayer(player) || distanceToSqr(player) > PASSIVE_HAND_TARGET_RANGE * PASSIVE_HAND_TARGET_RANGE
                    || Math.floorMod(player.getId(), 3) != passiveHandWave) continue;
            DeerclopsShadowHandProjectile hand = ModEntities.SHADOW_HAND.get().create(level());
            if (hand == null) continue;
            Vec3 center = player.getBoundingBox().getCenter();
            Vec3 origin = findShadowHandOrigin(center, 0, random.nextDouble() * Math.PI * 2.0, hand);
            Vec3 predicted = center.add(player.getDeltaMovement().scale(PASSIVE_HAND_LEAD_TICKS));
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
        if (++stateTicks < INTRO_STAGE_TICKS) {
            return;
        }
        if (state == CombatState.ROAR) {
            setCombatState(CombatState.ROARING);
        } else {
            introComplete = true;
            applyRoarSlow();
            attackCooldown = ATTACK_COOLDOWN_TICKS;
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
        if (getCombatState() == CombatState.ROARING) {
            navigation.stop();
            if (++stateTicks == ROAR_SLOW_APPLY_TICK) applyRoarSlow();
            if (stateTicks >= ROAR_DURATION_TICKS) setCombatState(CombatState.CHASE);
            return;
        }
        if (--roarCooldown <= 0 && getCombatState() == CombatState.CHASE) {
            roarCooldown = balance.roarIntervalTicks();
            setCombatState(CombatState.ROARING);
            playSound(ModSoundEvents.ROAR.get());
            return;
        }
        double distanceSqr = distanceToSqr(target);
        boolean outsideAttackRange = distanceSqr > MAXIMUM_ATTACK_RANGE * MAXIMUM_ATTACK_RANGE;
        setFarInvulnerable(outsideAttackRange);
        boolean blockedPursuit = stuckTicks >= PHASE_STUCK_TICKS
                && (!getSensing().hasLineOfSight(target) || target.getY() - getY() > PHASE_TARGET_HEIGHT);
        if (noPhysics || distanceSqr > PHASE_START_RANGE * PHASE_START_RANGE && blockedPursuit) {
            if (!noPhysics && level().noCollision(this)) lastSolidPosition = position();
            if (distanceSqr <= PHASE_END_RANGE * PHASE_END_RANGE && level().noCollision(this)) {
                finishPhasing();
            } else {
                navigation.stop();
                resetTraversalTracking();
                noPhysics = true;
                setNoGravity(true);
                setCombatState(CombatState.CHASE);
                Vec3 direction = target.position().subtract(position()).normalize();
                setDeltaMovement(direction.scale(balance.phaseChaseSpeed()));
                faceCombatDirection(direction.multiply(1.0, 0.0, 1.0), COMBAT_TURN_DEGREES, 0.0F);
                return;
            }
        }

        if (getCombatState() == CombatState.ATTACK) {
            navigation.stop();
            resetTraversalTracking();
            applyLockedAttackFacing();
            var parameters = stateParameters(CombatState.ATTACK);
            int windup = parameters.behavior().windupTicksOr(ATTACK_WINDUP_TICKS);
            if (++stateTicks == windup) {
                performIceAttack(target);
            }
            if (stateTicks >= Math.max(windup, parameters.durationOr(ATTACK_TOTAL_TICKS))) {
                attackCooldown = parameters.attackIntervalOr(ATTACK_COOLDOWN_TICKS);
                setCombatState(CombatState.CHASE);
            }
            return;
        }

        setCombatState(CombatState.CHASE);
        setXRot(0.0F);
        if (distanceSqr > PREFERRED_RANGE * PREFERRED_RANGE) {
            boolean pathStarted = navigation.moveTo(target, 1.0);
            tryTraversalJump(target, pathStarted);
        } else {
            navigation.stop();
            resetTraversalTracking();
            faceCombatDirection(target.position().subtract(position()).multiply(1.0, 0.0, 1.0), COMBAT_TURN_DEGREES, 0.0F);
        }
        if (outsideAttackRange) {
            return;
        }
        if (attackCooldown > 0) {
            attackCooldown--;
        } else {
            lockAttackFacing(target);
            setCombatState(CombatState.ATTACK);
        }
    }

    private void lockAttackFacing(LivingEntity target) {
        Vec3 direction = target.position().subtract(position()).multiply(1.0, 0.0, 1.0);
        if (direction.lengthSqr() < 1.0E-6) {
            direction = getLookAngle().multiply(1.0, 0.0, 1.0);
        }
        if (direction.lengthSqr() >= 1.0E-6) {
            attackFacingDirection = direction.normalize();
            attackFacingYaw = (float) Math.toDegrees(Math.atan2(-attackFacingDirection.x, attackFacingDirection.z));
        } else {
            attackFacingYaw = getYRot();
        }
        applyLockedAttackFacing();
    }

    private void applyLockedAttackFacing() {
        LibEntityUtils.setEntityYaw(this, attackFacingYaw);
        yRotO = attackFacingYaw;
        yBodyRotO = attackFacingYaw;
        yHeadRotO = attackFacingYaw;
    }

    private AttackResult performIceAttack(LivingEntity target) {
        Vec3 horizontalOffset = target.position().subtract(position()).multiply(1.0, 0.0, 1.0);
        if (horizontalOffset.length() >= THROWN_ICE_RANGE) {
            return new AttackResult(AttackPattern.THROWN_ICE, spawnThrownIce());
        } else if (target.getY() - getY() > SHADOW_HAND_HEIGHT) {
            return new AttackResult(AttackPattern.SHADOW_HAND, spawnShadowHands(target));
        } else {
            beginIcePillarWave(attackFacingDirection);
            return new AttackResult(AttackPattern.ICE_PILLAR, 0);
        }
    }

    private int spawnThrownIce() {
        int spawned = 0;
        for (int index = 0; index < balance.thrownIceCount(); index++) {
            DeerclopsThrownIceProjectile projectile = ModEntities.THROWN_ICE_PROJECTILE.get().create(level());
            if (projectile == null) {
                continue;
            }
            Vec3 origin = position().add(random.nextDouble() * 2.0 - 1.0, random.nextDouble() * 2.0 + 1.0, random.nextDouble() * 2.0 - 1.0);
            projectile.configure(this, origin, (float) getAttributeValue(Attributes.ATTACK_DAMAGE));
            if (level().addFreshEntity(projectile)) {
                spawned++;
            }
        }
        return spawned;
    }

    private int spawnShadowHands(LivingEntity target) {
        Vec3 center = target.position();
        double formationRotation = random.nextDouble() * Math.PI * 2.0;
        int spawned = 0;
        for (int index = 0; index < balance.shadowHandCount(); index++) {
            DeerclopsShadowHandProjectile projectile = ModEntities.SHADOW_HAND.get().create(level());
            if (projectile == null) {
                continue;
            }
            Vec3 origin = findShadowHandOrigin(center, index, formationRotation, projectile);
            Vec3 direction = center.subtract(origin);
            projectile.configure(this, origin, direction, (float) getAttributeValue(Attributes.ATTACK_DAMAGE));
            if (level().addFreshEntity(projectile)) {
                spawned++;
            }
        }
        return spawned;
    }

    /// 为暗影之手寻找不会一生成就卡进方块的位置。
    ///
    /// 随机球面点靠近洞壁或地面时可能使黑手生成后立刻撞墙消失。
    /// 因此先尝试球面取点，再退回五个均匀方向并逐格上移，保证一次攻击稳定形成
    /// 五向包夹，同时仍保持方向在生成时锁定、之后不自动追踪。
    private Vec3 findShadowHandOrigin(Vec3 center, int handIndex, double formationRotation, DeerclopsShadowHandProjectile projectile) {
        double formationAngle = formationRotation + handIndex * Math.PI * 0.5;
        Vec3 formationOrigin = center.add(Math.cos(formationAngle) * SHADOW_HAND_FORMATION_RADIUS, handIndex % 2 == 0 ? 2.0 : -2.0, Math.sin(formationAngle) * SHADOW_HAND_FORMATION_RADIUS);
        projectile.setPos(formationOrigin);
        if (isUsableShadowHandOrigin(projectile, formationOrigin)) {
            return formationOrigin;
        }

        for (int attempt = 0; attempt < 12; attempt++) {
            Vec3 origin = center.add(randomSphereOffset(5.0));
            projectile.setPos(origin);
            if (isUsableShadowHandOrigin(projectile, origin)) {
                return origin;
            }
        }

        double angle = handIndex * Math.PI * 2.0 / 5.0;
        Vec3 fallback = center.add(Math.cos(angle) * 5.0, 2.0, Math.sin(angle) * 5.0);
        for (int upward = 0; upward < 6; upward++) {
            Vec3 candidate = fallback.add(0.0, upward, 0.0);
            projectile.setPos(candidate);
            if (isUsableShadowHandOrigin(projectile, candidate)) {
                return candidate;
            }
        }

        /// 测试结构边缘或极窄洞穴中，目标所在区块可能是唯一已加载区块。
        /// 最终回退必须留在目标正上方，而不能重新返回已经判定为未加载的方位点。
        Vec3 verticalFallback = center.add((handIndex - 1.5) * 0.35, 3.0 + handIndex * 0.4, 0.0);
        projectile.setPos(verticalFallback);
        return verticalFallback;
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

    private void beginIcePillarWave(Vec3 horizontalOffset) {
        iceAttackCount++;
        Vec3 direction = horizontalOffset.normalize();
        if (direction.lengthSqr() < 1.0E-4) {
            direction = getLookAngle().multiply(1.0, 0.0, 1.0).normalize();
        }
        if (direction.lengthSqr() < 1.0E-4) {
            direction = new Vec3(0.0, 0.0, 1.0);
        }
        iceWaveOrigin = position();
        iceWaveDirection = direction;
        iceWaveStep = 0;
        DeerclopsIcePillarProjectile waveModel = ModEntities.ICE_PILLAR.get().create(level());
        if (waveModel != null) {
            // 模型原点后方仍有约一格长的近端冰刺；放到碰撞箱外，避免整道冰墙从巨鹿体内长出。
            double visualStart = getBbWidth() * 0.5 + 1.0;
            waveModel.configureWaveModel(this, position().add(direction.scale(visualStart)), direction);
            level().addFreshEntity(waveModel);
        }
    }

    private void tickIceWave() {
        if (iceWaveStep < 0) {
            return;
        }
        // 原作每第三次冰刺向两侧展开，近身玩家此时也会受到足下冲击。
        if (iceWaveStep == 0 && iceAttackCount % 3 == 0) {
            AABB body = getBoundingBox();
            AABB feet = new AABB(body.minX - FEET_HIT_PADDING, body.minY - 0.1, body.minZ - FEET_HIT_PADDING,
                    body.maxX + FEET_HIT_PADDING, body.minY + FEET_HIT_HEIGHT, body.maxZ + FEET_HIT_PADDING);
            for (LivingEntity victim : level().getEntitiesOfClass(LivingEntity.class, feet, this::canAttack))
                victim.hurt(damageSources().mobAttack(this), (float) getAttributeValue(Attributes.ATTACK_DAMAGE));
        }
        int rowWidth = iceWaveStep * 2 + 1;
        for (int column = 0; column < rowWidth; column++) {
            createIcePillar(column - 3, Math.max(column, 5), iceWaveOrigin, iceWaveDirection);
        }
        if (++iceWaveStep >= ICE_WAVE_STEPS) {
            iceWaveStep = -1;
        }
    }

    private void createIcePillar(int forwardOffset, int horizontalRange, Vec3 center, Vec3 direction) {
        DeerclopsIcePillarProjectile projectile = ModEntities.ICE_PILLAR.get().create(level());
        if (projectile == null) {
            return;
        }
        Vec3 side = direction.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
        Vec3 origin = center.add(direction.scale(forwardOffset))
                .add(random.nextDouble() - 0.5, random.nextDouble() - 0.5, random.nextDouble() - 0.5)
                .add(side.scale((random.nextDouble() - 0.5) * horizontalRange));
        projectile.configure(this, origin, (float) getAttributeValue(Attributes.ATTACK_DAMAGE));
        level().addFreshEntity(projectile);
    }

    private void finishPhasing() {
        if (!noPhysics) return;
        if (!level().noCollision(this) && lastSolidPosition != null && level().noCollision(this, getBoundingBox().move(lastSolidPosition.subtract(position()))))
            setPos(lastSolidPosition);
        noPhysics = false;
        setNoGravity(false);
        setDeltaMovement(Vec3.ZERO);
        lastSolidPosition = null;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("IntroComplete", introComplete);
        tag.putInt("AttackCooldown", attackCooldown);
        tag.putInt("IceWaveStep", iceWaveStep);
        tag.putInt("IceAttackCount", iceAttackCount);
        tag.putInt("PassiveHandTicks", passiveHandTicks);
        tag.putInt("PassiveHandWave", passiveHandWave);
        tag.putInt("RoarCooldown", roarCooldown);
        tag.putInt("TraversalJumpCooldown", traversalJumpCooldown);
        tag.putFloat("AttackFacingYaw", attackFacingYaw);
        saveVector(tag, "IceWaveOrigin", iceWaveOrigin);
        saveVector(tag, "IceWaveDirection", iceWaveDirection);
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
            introComplete = tag.getBoolean("IntroComplete");
            attackCooldown = tag.getInt("AttackCooldown");
            iceWaveStep = tag.getInt("IceWaveStep");
            iceAttackCount = tag.getInt("IceAttackCount");
            passiveHandTicks = tag.getInt("PassiveHandTicks");
            passiveHandWave = tag.getInt("PassiveHandWave");
            roarCooldown = tag.getInt("RoarCooldown");
            traversalJumpCooldown = tag.getInt("TraversalJumpCooldown");
            attackFacingYaw = tag.getFloat("AttackFacingYaw");
            iceWaveOrigin = loadVector(tag, "IceWaveOrigin");
            iceWaveDirection = loadVector(tag, "IceWaveDirection");
            attackFacingDirection = loadVector(tag, "AttackFacingDirection");
            setCombatState(CombatState.fromOrdinal(tag.getInt("State")));
            stateTicks = tag.getInt("StateTicks");
            noPhysics = tag.getBoolean("Phasing");
            setNoGravity(noPhysics);
            if (tag.contains("SolidX")) lastSolidPosition = loadVector(tag, "Solid");
        }
    }

    private void tickWithoutCombatTarget() {
        finishPhasing();
        navigation.stop();
        setFarInvulnerable(false);
        resetTraversalTracking();
        iceWaveStep = -1;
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
    boolean tryTraversalJump(LivingEntity target, boolean pathStarted) {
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
        hasImpulse = true;
        traversalJumpCooldown = TRAVERSAL_JUMP_COOLDOWN;
        stuckTicks = 0;
        navigation.stop();
        return true;
    }

    /// 只按水平位移判断追击是否停滞，避免正常起跳和落地的垂直运动把计数清零。
    private void updateTraversalStuckState() {
        if (!hasLastChasePosition) {
            lastChaseX = getX();
            lastChaseZ = getZ();
            hasLastChasePosition = true;
            stuckTicks = 0;
            return;
        }
        double deltaX = getX() - lastChaseX;
        double deltaZ = getZ() - lastChaseZ;
        if (deltaX * deltaX + deltaZ * deltaZ < 0.0025) {
            stuckTicks++;
        } else {
            stuckTicks = 0;
        }
        lastChaseX = getX();
        lastChaseZ = getZ();
    }

    private void resetTraversalTracking() {
        stuckTicks = 0;
        hasLastChasePosition = false;
    }

    public boolean isFarForInvulnerable() {
        return entityData.get(DATA_FAR_INVULNERABLE);
    }

    private void setFarInvulnerable(boolean value) {
        entityData.set(DATA_FAR_INVULNERABLE, value);
    }

    public CombatState getCombatState() {
        int state = entityData.get(DATA_COMBAT_STATE);
        return CombatState.fromOrdinal(state);
    }

    private void setCombatState(CombatState state) {
        if (getCombatState() == state) {
            return;
        }
        setSpecialState(getCombatState(), false);
        entityData.set(DATA_COMBAT_STATE, state.ordinal());
        setSpecialState(state, true);
        stateTicks = 0;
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
                    case ROAR -> ROAR;
                    case ROARING -> ROARING;
            case ATTACK -> ICE;
                    case IDLE, CHASE -> state.isMoving() ? WALK : STAND;
                })));
    }

    /// 客户端动画和测试共同使用的少量稳定战斗状态。
    public enum CombatState {
        // 等待下一次攻击。
        IDLE,
        // 进入吼叫的起手阶段。
        ROAR,
        // 持续播放吼叫并推进登场阶段。
        ROARING,
        // 追赶玩家，按距离选择攻击。
        CHASE,
        // 执行本轮冰击或暗影手攻击。
        ATTACK;

        private static final IntFunction<CombatState> BY_ID = ByIdMap.sparse(Enum::ordinal, values(), IDLE);

        private static CombatState fromOrdinal(int ordinal) {
            return BY_ID.apply(ordinal);
        }
    }

    /// 冰击的位置分支。该类型只描述本次已经选中的攻击方式，不承担状态机推进。
    enum AttackPattern {
        // 向远处目标抛射冰块。
        THROWN_ICE,
        // 生成暗影手攻击目标。
        SHADOW_HAND,
        // 沿地面生成冰柱波。
        ICE_PILLAR
    }

    /// 一次冰击的服务端提交结果。
    ///
    /// 弹幕实体会先进入世界的待加入队列，因此测试或诊断代码不应依赖同一 tick
    /// 的实体快照来判断生成是否成功。这里保留实际被 {@code addFreshEntity}
    /// 接受的数量，使调用方可以观察确定的提交结果；正常战斗逻辑无需使用返回值。
    record AttackResult(AttackPattern pattern, int spawnedEntities) {}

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

    /// @param thrownIceCount          目标在抛冰距离外时，一次攻击生成的抛冰实体数量。
    /// @param roarIntervalTicks       咆哮结束到下次咆哮的间隔，单位 tick。
    /// @param roarSlowRange           咆哮可施加缓慢的玩家搜索半径，单位格。
    /// @param roarSlowTicks           咆哮施加的缓慢持续时间，单位 tick。
    /// @param passiveHandBaseInterval 专家模式被动暗影手的基础间隔，单位 tick；额外间隔随当前生命比例增加。
    /// @param shadowHandCount         一次主动暗影手攻击生成的实体数量。
    /// @param phaseChaseSpeed         穿墙追击的移动速度，单位格/tick。
    public record Balance(
            int thrownIceCount, int roarIntervalTicks, double roarSlowRange, int roarSlowTicks,
            float passiveHandBaseInterval, int shadowHandCount, double phaseChaseSpeed
    ) implements CreatureAttributeBuilder.BossBalance {}
}
