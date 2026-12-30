package org.confluence.mod.common.entity.monster;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.confluence.lib.common.LibAttributes;
import org.confluence.lib.util.LibEntityUtils;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.data.GamePhase;
import org.confluence.mod.common.data.map.CreatureDefinition;
import org.confluence.mod.common.data.map.GamePhase2AttributeModifiers;
import org.confluence.mod.common.data.saved.KillBoard;
import org.confluence.mod.common.entity.EnemyTargeting;
import org.confluence.mod.common.entity.ai.CombatLookControl;
import org.confluence.mod.common.entity.ai.CombatMoveControl;
import org.confluence.mod.common.entity.ai.EnemyGroundNavigation;
import org.confluence.mod.common.entity.ai.SweptContactAttack;
import org.confluence.mod.common.entity.ai.bt.BTNode;
import org.confluence.mod.common.entity.ai.bt.BTRoot;
import org.confluence.mod.common.entity.ai.bt.BTStatus;
import org.confluence.mod.common.entity.ai.bt.composite.SelectorNode;
import org.confluence.mod.common.entity.ai.bt.leaf.VanillaGoalAction;
import org.confluence.mod.common.entity.boss.BaseBoss;
import org.confluence.mod.common.entity.boss.BossOwnedEntity;
import org.confluence.mod.common.entity.monster.difficulty.CreatureDifficultyRules;
import org.confluence.mod.common.entity.monster.difficulty.CreatureDifficultyScaling;
import org.confluence.mod.common.init.ModDataMaps;
import org.confluence.mod.common.init.ModSoundEvents;
import org.confluence.mod.common.init.entity.ModEntities;
import org.jetbrains.annotations.Nullable;
import org.mesdag.portlib.wrapper.common.PortTags;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.*;

public abstract class BaseMonster extends Monster implements GeoEntity {
    private final Set<Enum<?>> activeStates = new LinkedHashSet<>();
    private final Map<Enum<?>, Set<Attribute>> stateMultiplierAttributes = new HashMap<>();
    private CreatureDefinition appliedDefinition;
    private CreatureDifficultyRules.Difficulty appliedDifficulty;
    private GamePhase appliedPhase;
    private GamePhase2AttributeModifiers appliedPhaseDefinition;
    protected final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private boolean behaviorTreeRegistered;
    private BTRoot behaviorTree;
    private NearestAttackableTargetGoal<Player> playerTargetGoal;
    private @Nullable RetaliationGoal retaliationGoal;
    private int contactAttackTicks = 20;
    private boolean performingContactAttack;
    private int contactTeleportTick = Integer.MIN_VALUE;
    private double defaultMaxHealth = Double.NaN;
    private double defaultAttackDamage;
    private double defaultArmor;
    private double defaultArmorPenetration, defaultArmorToughness;
    private final Map<Attribute, Double> defaultMultiplierAttributes = new HashMap<>();
    private double defaultMovementSpeed;
    private double defaultFollowRange;
    private double defaultKnockbackResistance;
    private double defaultScale;

    public BaseMonster(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        moveControl = new CombatMoveControl(this);
        lookControl = new CombatLookControl(this);
    }

    protected final void setSpecialState(Enum<?> state, boolean enabled) {
        if (level().isClientSide) return;
        if (enabled) {
            activeStates.add(state);
        } else if (!activeStates.remove(state)) {
            return;
        }
        applyStateAttributes(state, enabled);
    }

    public final CreatureDefinition.StateOverrides stateParameters(Enum<?> state) {
        var definition = ModEntities.creatureAttributes(getType());
        var defaults = definition == null ? null : definition.states().get(state);
        return creatureDefinition().state(state).withDefaults(defaults == null ? CreatureDefinition.StateOverrides.EMPTY : defaults.parameters().apply(this));
    }

    /// 读取实体注册处一次构建的招式参数，所有同类实例共用这一份定义。
    protected final <T extends CreatureAttributeBuilder.BossBalance> T bossBalance(Class<T> type) {
        return ModEntities.bossBalance(getType(), type);
    }

    protected final double stateAttributeValue(Enum<?> state, Attribute attribute, double base) {
        return CreatureDefinition.stateAttributeValue(this, state, attribute, base);
    }

    /// 无实体射弹的范围攻击也从登记状态取专家伤害，不在行为代码硬编码数值。
    protected final float specialAttackDamage(Enum<?> attack) {
        double base = getAttribute(Attributes.ATTACK_DAMAGE).getBaseValue();
        return (float) CreatureDifficultyScaling.projectileDamage(this, stateAttributeValue(attack, Attributes.ATTACK_DAMAGE, base), false);
    }

    /// 按当前接触属性派生特殊伤害，保留阶段与配置加成，仅替换接触难度倍率。
    protected final float specialAttackDamageFromAttribute(Enum<?> attack) {
        return (float) CreatureDifficultyScaling.projectileDamage(this,
                stateAttributeValue(attack, Attributes.ATTACK_DAMAGE, getAttributeValue(Attributes.ATTACK_DAMAGE)), true);
    }

    private void applyStateAttributes(Enum<?> state, boolean enabled) {
        double oldScale = getAttributeValue(Attributes.SCALE.value());
        var values = creatureDefinition().state(state).attributes();
        applyStateModifier(Attributes.ATTACK_DAMAGE, stateModifier(state, Attributes.ATTACK_DAMAGE), values.attackDamage(), enabled);
        applyStateModifier(Attributes.ARMOR, stateModifier(state, Attributes.ARMOR), values.armor(), enabled);
        applyStateModifier(LibAttributes.getArmorPenetration().value(), stateModifier(state, LibAttributes.getArmorPenetration().value()), values.armorPenetration(), enabled);
        applyStateModifier(Attributes.ARMOR_TOUGHNESS, stateModifier(state, Attributes.ARMOR_TOUGHNESS), values.armorToughness(), enabled);
        applyStateModifier(Attributes.MOVEMENT_SPEED, stateModifier(state, Attributes.MOVEMENT_SPEED), values.movementSpeed(), enabled);
        applyStateModifier(Attributes.KNOCKBACK_RESISTANCE, stateModifier(state, Attributes.KNOCKBACK_RESISTANCE), values.knockbackResistance(), enabled);
        applyStateModifier(Attributes.FOLLOW_RANGE, stateModifier(state, Attributes.FOLLOW_RANGE), values.followRange(), enabled);
        applyStateModifier(Attributes.MAX_HEALTH, stateModifier(state, Attributes.MAX_HEALTH), values.maxHealth(), enabled);
        applyStateModifier(Attributes.SCALE.value(), stateModifier(state, Attributes.SCALE.value()), values.scale(), enabled);
        var definition = ModEntities.creatureAttributes(getType());
        var declared = definition == null ? null : definition.states().get(state);
        if (declared != null) {
            for (Attribute attribute : declared.attributes().keySet()) {
                if (attribute == Attributes.ATTACK_DAMAGE || attribute == Attributes.ARMOR || attribute == Attributes.MOVEMENT_SPEED
                        || attribute == Attributes.KNOCKBACK_RESISTANCE || attribute == Attributes.FOLLOW_RANGE
                        || attribute == Attributes.MAX_HEALTH || attribute == Attributes.SCALE.value()
                        || attribute == Attributes.ARMOR_TOUGHNESS || attribute == LibAttributes.getArmorPenetration().value())
                    continue;
                applyStateModifier(attribute, stateModifier(state, attribute), -1, enabled);
            }
        }
        applyStateMultipliers(state, values, enabled);
        if (getHealth() > getMaxHealth()) setHealth(getMaxHealth());
        if (oldScale != getAttributeValue(Attributes.SCALE.value())) refreshDimensions();
        CreatureDifficultyScaling.apply(this, false);
    }

    /// 状态倍率与状态绝对覆盖分别保存，删除数据包项或退出状态会移除旧倍率。
    private void applyStateMultipliers(Enum<?> state, CreatureDefinition.AttributeOverrides values, boolean enabled) {
        var previous = stateMultiplierAttributes.remove(state);
        if (previous != null) previous.forEach(attribute -> {
            AttributeInstance instance = getAttribute(attribute);
            if (instance != null) instance.removeModifier(stateMultiplierId(state, attribute));
        });
        if (!enabled) return;
        Set<Attribute> applied = new HashSet<>();
        values.multipliers().forEach((id, multiplier) -> {
            if (!BuiltInRegistries.ATTRIBUTE.containsKey(id)) return;
            Attribute attribute = BuiltInRegistries.ATTRIBUTE.get(id);
            AttributeInstance instance = getAttribute(attribute);
            if (instance == null || multiplier == 1) return;
            instance.addTransientModifier(new AttributeModifier(stateMultiplierId(state, attribute), "Confluence state data multiplier", multiplier - 1, AttributeModifier.Operation.MULTIPLY_TOTAL));
            applied.add(attribute);
        });
        if (!applied.isEmpty()) stateMultiplierAttributes.put(state, applied);
    }

    private UUID stateMultiplierId(Enum<?> state, Attribute attribute) {
        String key = "confluence.state_multiplier." + state.getDeclaringClass().getName() + "." + state.name() + "." + attribute.getDescriptionId();
        return UUID.nameUUIDFromBytes(key.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    private AttributeModifier stateModifier(Enum<?> state, Attribute attribute) {
        String name = "confluence.state." + state.getDeclaringClass().getName() + "." + state.name() + "." + attribute.getDescriptionId();
        var definition = ModEntities.creatureAttributes(getType());
        var defaults = definition == null ? null : definition.states().get(state);
        var value = defaults == null ? null : defaults.attributes().get(attribute);
        if (value != null) {
            double amount = value.amount().applyAsDouble(this);
            if (value.absolute() && getAttribute(attribute) != null)
                amount -= getAttribute(attribute).getBaseValue();
            return new AttributeModifier(UUID.nameUUIDFromBytes(name.getBytes(java.nio.charset.StandardCharsets.UTF_8)), name, amount, value.operation());
        }
        return new AttributeModifier(UUID.nameUUIDFromBytes(name.getBytes(java.nio.charset.StandardCharsets.UTF_8)), name, 0, AttributeModifier.Operation.ADDITION);
    }

    private void applyStateModifier(Attribute attribute, AttributeModifier original, double override, boolean enabled) {
        AttributeInstance instance = getAttribute(attribute);
        if (instance == null) return;
        if (enabled) {
            AttributeModifier modifier = override >= 0
                    ? new AttributeModifier(original.getId(), original.getName(), override - instance.getBaseValue(), AttributeModifier.Operation.ADDITION)
                    : original;
            var existing = instance.getModifier(original.getId());
            if (existing != null && existing.getAmount() == modifier.getAmount() && existing.getOperation() == modifier.getOperation())
                return;
            instance.removeModifier(original.getId());
            if (modifier.getAmount() != 0) instance.addTransientModifier(modifier);
        } else {
            instance.removeModifier(original.getId());
        }
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new EnemyGroundNavigation(this, level);
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        if (!isNoGravity()) super.playStepSound(pos, state);
    }

    @Override
    public MobType getMobType() {
        // 药水和附魔按 MobType 判定，类型由实体标签决定。
        if (getType().is(PortTags.EntityTypes.UNDEAD)) return MobType.UNDEAD;
        if (getType().is(PortTags.EntityTypes.ARTHROPOD)) return MobType.ARTHROPOD;
        return super.getMobType();
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        if (shouldFloatInWater() && !getType().is(PortTags.EntityTypes.UNDEAD)) {
            goalSelector.addGoal(-1, new FloatGoal(this) {
                @Override
                public boolean canUse() {
                    return !isNoGravity() && !getType().is(PortTags.EntityTypes.UNDEAD) && super.canUse();
                }
            });
        }
        if (pursuesDistantAttacker()) {
            this.retaliationGoal = new RetaliationGoal();
            targetSelector.addGoal(0, retaliationGoal);
        } else {
            targetSelector.addGoal(2, new HurtByTargetGoal(this));
        }
        configurePlayerTargetLineOfSight(mustSeePlayerTarget());
    }

    /// 构造参数决定索敌视线规则的实体在自身字段完成初始化后调用此方法，避免超类构造期间读取未初始化状态。
    protected final void configurePlayerTargetLineOfSight(boolean mustSee) {
        if (playerTargetGoal != null) targetSelector.removeGoal(playerTargetGoal);
        playerTargetGoal = new PlayerTargetGoal(this, mustSee);
        targetSelector.addGoal(1, playerTargetGoal);
    }

    /// 原版 mustSee 控制锁定后的视线检查。只有能隔墙感知玩家的敌怪才跳过首次搜索的视线检查。
    protected boolean canSensePlayersThroughBlocks() {
        return false;
    }

    protected boolean canTargetPlayer(LivingEntity target) {
        return true;
    }

    public final void retaliate(LivingEntity attacker) {
        if (retaliationGoal != null && canAttack(attacker)) {
            retaliationGoal.target = attacker;
            // 留出两格移动余量，避免射手稍微后退就丢失目标。
            retaliationGoal.range = distanceTo(attacker) + 2.0;
        }
        setTarget(attacker);
    }

    /// 共用目标仲裁保留物种的视线、环境限制；被玩家攻击时允许反击该玩家。
    public final boolean canSelectPlayerTarget(Player player) {
        return (canTargetPlayer(player) || getLastHurtByMob() == player) && (!mustSeePlayerTarget() || getSensing().hasLineOfSight(player));
    }

    /// 在自己的实体基类仲裁目标，不修改原版 Mob；Boss 保留专用遭遇规则。
    @Override
    public void setTarget(@Nullable LivingEntity target) {
        // 仆从的 AI 和受击反击都沿用本体目标，本体停战时也不会自行寻找玩家。
        if (!level().isClientSide && this instanceof BossOwnedEntity dependent) {
            BaseBoss owner = dependent.getBossOwner();
            if (owner != null) {
                super.setTarget(owner.getAuthoritativeLivingTarget());
                return;
            }
        }
        super.setTarget(target != null && usesSharedTargeting() && EnemyTargeting.applies(this) ? selectCombatTarget(target) : target);
    }

    /// 伏击型敌怪受击后可以越过平时的感知范围追击伤害来源。
    protected boolean pursuesDistantAttacker() {
        return false;
    }

    protected boolean mustSeePlayerTarget() {
        return false;
    }

    protected boolean usesSharedTargeting() {
        return true;
    }

    @Override
    public void onAddedToWorld() {
        super.onAddedToWorld();
        if (!level().isClientSide && !behaviorTreeRegistered) {
            applyCreatureDefinition();
            behaviorTree = createSafeBehaviorTree();
            this.goalSelector.addGoal(0, behaviorTree);
            behaviorTreeRegistered = true;
        }
    }

    private BTRoot createSafeBehaviorTree() {
        try {
            BTRoot tree = Objects.requireNonNull(createBT(), () -> "Missing behavior tree for " + getType());
            /// 浮水只占用跳跃，移动与观察仍由原行为树执行，不能让浮水暂停整棵树。
            if (shouldFloatInWater() && !getType().is(PortTags.EntityTypes.UNDEAD))
                tree.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
            return tree;
        } catch (RuntimeException exception) {
            Confluence.LOGGER.error("Failed to create behavior tree for {}; the entity will remain passive instead of crashing the level", getType(), exception);
            return disabledBehaviorTree();
        }
    }

    private static BTRoot disabledBehaviorTree() {
        return new BTRoot() {
            @Override
            protected BTNode createTree() {
                return new BTNode() {
                    @Override
                    public BTStatus execute() {
                        return BTStatus.RUNNING;
                    }
                };
            }
        };
    }

    protected abstract BTRoot createBT();

    /// 陆行生物空闲时随机漫步、观察玩家或环顾四周。
    protected BTNode createDefaultIdleNode() {
        return SelectorNode.of(
                new VanillaGoalAction(new WaterAvoidingRandomStrollGoal(this, 1.0)),
                new VanillaGoalAction(new LookAtPlayerGoal(this, Player.class, 6.0F)),
                new VanillaGoalAction(new RandomLookAroundGoal(this)));
    }

    /// 陆行怪物族启用原版浮水；水生、飞行和固定位置怪物默认不参与。
    protected boolean shouldFloatInWater() {
        return false;
    }

    /// 推进由实体持有的接触攻击计时器。
    ///
    /// 接触伤害不属于某个追击动作：只要实体当前处于战斗状态，等待、施法或切换
    /// 行为都不会清空冷却。这里将相同语义放在实体基类中，同时默认关闭，避免让原本通过普通
    /// 近战目标执行伤害的陆地生物额外获得一次碰撞攻击。
    @Override
    public void tick() {
        if (!level().isClientSide && behaviorTreeRegistered && tickCount % 20 == 0) {
            if (creatureDefinition() != appliedDefinition) applyCreatureDefinition();
            GamePhase phase = KillBoard.INSTANCE.getGamePhase();
            GamePhase2AttributeModifiers phaseDefinition = ModDataMaps.getEntityData(ModDataMaps.GAME_PHASE_2_ATTRIBUTE_MODIFIERS, getType());
            if (phase != appliedPhase || phaseDefinition != appliedPhaseDefinition) {
                GamePhase2AttributeModifiers.applyModifiers(this, false);
                appliedPhase = phase;
                appliedPhaseDefinition = phaseDefinition;
            }
            var currentDifficulty = CreatureDifficultyScaling.difficulty(this);
            if (currentDifficulty != appliedDifficulty) {
                CreatureDifficultyScaling.apply(this, false);
                appliedDifficulty = currentDifficulty;
            }
        }
        if (!level().isClientSide) clearInvalidCombatTarget();
        if (getTarget() != null && usesSharedTargeting() && EnemyTargeting.applies(this)) {
            LivingEntity selected = selectCombatTarget(getTarget());
            if (selected != getTarget()) super.setTarget(selected);
        }
        super.tick();
        if (!level().isClientSide) clearInvalidCombatTarget();
        if (!usesPostMovementContactAttack()) {
            tickEntityContactAttack();
        }
    }

    /// 在 AI 执行前和接触伤害前清理失效目标，蓄力中的动作也不能继续追击创造玩家。
    // 普通敌怪仍排除创造玩家，只有工具指定 Boss 的绑定从属获得相同权限。
    @Override
    public boolean canAttack(LivingEntity target) {
        if (target instanceof Player player && EnemyTargeting.isDeveloperTarget(this, player))
            return target.isAlive() && !target.isRemoved() && target.level() == level() && EnemyTargeting.allowsTarget(this, target);
        return super.canAttack(target);
    }

    private void clearInvalidCombatTarget() {
        LivingEntity target = getTarget();
        if (target != null && (!target.isAlive() || target.isRemoved() || target.level() != level() || !canAttack(target)
                || target instanceof Player player && ((player.isCreative() && !EnemyTargeting.isDeveloperTarget(this, player)) || player.isSpectator()))) {
            setTarget(null);
        }
    }

    @Override
    public void teleportTo(double x, double y, double z) {
        super.teleportTo(x, y, z);
        contactTeleportTick = tickCount;
    }

    /// 推进一次连续接触攻击。直接改写位置的状态机可把调用延后到本 tick 位移完成之后。
    protected final void tickEntityContactAttack() {
        if (level().isClientSide || !isAlive()) {
            return;
        }
        // 冷却按世界时间持续流逝，不能在非攻击阶段暂停；否则下一次冲刺会继承旧冷却，
        // 高速越过目标后才恢复攻击能力。
        if (contactAttackTicks > 0) contactAttackTicks--;
        if (!hasEntityContactAttack() || getTarget() == null || contactAttackTicks > 0) return;

        var entities = SweptContactAttack.findTargets(
                this,
                contactTeleportTick == tickCount ? position() : new Vec3(xo, yo, zo),
                contactAttackInflation(),
                maximumContactSweepDistance(),
                this::canContactAttack
        );
        if (entities.isEmpty()) {
            return;
        }
        boolean attacked = false;
        for (Entity entity : entities) attacked |= doContactHurtTarget(entity);
        // 目标正处于受伤无敌帧等情况下不算命中，保持检测频率以免一次冲刺完全漏伤。
        contactAttackTicks = attacked ? contactAttackInterval() : 0;
    }

    /// 标记当前伤害调用的来源，不改变伤害类型、武器附魔或子类的攻击钩子。
    protected final boolean doContactHurtTarget(Entity target) {
        boolean previous = performingContactAttack;
        performingContactAttack = true;
        try {
            return doHurtTarget(target);
        } finally {
            performingContactAttack = previous;
        }
    }

    public final boolean isPerformingContactAttack() {
        return performingContactAttack;
    }

    protected boolean usesPostMovementContactAttack() {
        return false;
    }

    /// 由需要持续接触攻击的生物覆盖。
    protected boolean hasEntityContactAttack() {
        return false;
    }

    protected int contactAttackInterval() {
        return 20;
    }

    protected double contactAttackInflation() {
        return 0.0;
    }

    /// 超过该距离的单 tick 位移按传送处理，只检测落点，防止传送型生物沿路径误伤。
    protected double maximumContactSweepDistance() {
        return SweptContactAttack.DEFAULT_MAX_SWEEP_DISTANCE;
    }

    /// 接触攻击保留当前合法目标，同类实体只有被指定为目标时才可攻击。
    protected boolean canContactAttack(Entity entity) {
        if (!(entity instanceof LivingEntity living) || entity.getType() == getType() && entity != getTarget() || !canAttack(living)) {
            return false;
        }
        return living == getTarget() || living instanceof Player;
    }

    /// 提交持械瞄准请求，攻击判定读取已经完成的朝向。
    ///
    /// @param target     当前瞄准的生物
    /// @param yawSpeed   每刻最大水平转角，单位为度
    /// @param pitchSpeed 每刻最大俯仰转角，单位为度
    public final void aimAt(LivingEntity target, float yawSpeed, float pitchSpeed) {
        if (lookControl instanceof CombatLookControl control)
            control.aimAt(target, yawSpeed, pitchSpeed);
        else lookControl.setLookAt(target, yawSpeed, pitchSpeed);
    }

    /// 仅用于运动本身决定整个身体朝向的动作，例如冲锋、飞行和翻滚。
    public final void faceCombatDirection(Vec3 direction, float maximumYawChange, float maximumPitchChange) {
        if (lookControl instanceof CombatLookControl control) control.followMotion();
        LibEntityUtils.turnEntityTowards(this, direction, maximumYawChange, maximumPitchChange);
    }

    public final void faceCombatPosition(Vec3 targetPosition, float maximumYawChange, float maximumPitchChange) {
        faceCombatDirection(targetPosition.subtract(getEyePosition()), maximumYawChange, maximumPitchChange);
    }

    /// 与 1.21 的 Mob.stopInPlace 一致，取消路径和移动输入，保留外部击退。
    public void stopInPlace() {
        getNavigation().stop();
        setXxa(0);
        setYya(0);
        setSpeed(0);
    }

    /// 瞄准线须穿过目标的实际判定箱，避免转身尚未完成时开火。
    public final boolean isAimingAt(LivingEntity target) {
        return CombatLookControl.faces(this, target.getBoundingBox());
    }

    public final void faceCombatMovement(float maximumYawChange, float maximumPitchChange) {
        faceCombatDirection(getDeltaMovement(), maximumYawChange, maximumPitchChange);
    }

    /// 在保留当前运动惯性的前提下，将方向按每刻最大转角逐步转向目标。
    /// 冲刺类生物用它获得可预判但不僵硬的弧线，避免完全锁向或瞬间吸附目标。
    protected final Vec3 turnDirectionToward(Vec3 currentDirection, Vec3 desiredDirection, float maximumTurnDegrees) {
        if (desiredDirection.lengthSqr() < 1.0E-7D) {
            return currentDirection;
        }
        Vec3 desired = desiredDirection.normalize();
        if (currentDirection.lengthSqr() < 1.0E-7D) {
            return desired;
        }
        Vec3 current = currentDirection.normalize();
        double angle = Math.acos(Mth.clamp(current.dot(desired), -1.0D, 1.0D));
        double maximumTurn = maximumTurnDegrees * Mth.DEG_TO_RAD;
        if (angle <= maximumTurn || angle < 1.0E-7D) {
            return desired;
        }
        double sine = Math.sin(angle);
        if (Math.abs(sine) < 1.0E-6D) {
            Vec3 axis = Math.abs(current.y) < 0.9D
                    ? current.cross(new Vec3(0.0D, 1.0D, 0.0D)).normalize()
                    : current.cross(new Vec3(1.0D, 0.0D, 0.0D)).normalize();
            return current.scale(Math.cos(maximumTurn)).add(axis.scale(Math.sin(maximumTurn))).normalize();
        }
        double progress = maximumTurn / angle;
        double currentWeight = Math.sin((1.0D - progress) * angle) / sine;
        double desiredWeight = Math.sin(progress * angle) / sine;
        return current.scale(currentWeight).add(desired.scale(desiredWeight)).normalize();
    }

    protected final CreatureDefinition creatureDefinition() {
        return CreatureDefinition.get(getType());
    }

    /// 恢复 Java 注册默认值后重新应用当前数据包快照。
    ///
    /// 先恢复默认值保证删除覆盖文件后也能还原，而不是把上一次覆盖继续当成新的基础值。
    /// 生命百分比不强制保持：满血实体继续满血，受伤实体只在新上限更低时截断。
    private void applyCreatureDefinition() {
        appliedDefinition = creatureDefinition();
        float oldHealth = getHealth();
        float oldMaxHealth = getMaxHealth();
        float oldScale = getScale();
        boolean wasFullHealth = Math.abs(oldHealth - oldMaxHealth) < 0.001F;
        if (Double.isNaN(defaultMaxHealth)) {
            defaultMaxHealth = baseValue(Attributes.MAX_HEALTH);
            defaultAttackDamage = baseValue(Attributes.ATTACK_DAMAGE);
            defaultArmor = baseValue(Attributes.ARMOR);
            defaultArmorPenetration = baseValue(LibAttributes.getArmorPenetration().value());
            defaultArmorToughness = baseValue(Attributes.ARMOR_TOUGHNESS);
            defaultMovementSpeed = baseValue(Attributes.MOVEMENT_SPEED);
            defaultFollowRange = baseValue(Attributes.FOLLOW_RANGE);
            defaultKnockbackResistance = baseValue(Attributes.KNOCKBACK_RESISTANCE);
            defaultScale = baseValue(Attributes.SCALE.value());
        } else {
            setBaseValue(Attributes.MAX_HEALTH, defaultMaxHealth);
            setBaseValue(Attributes.ATTACK_DAMAGE, defaultAttackDamage);
            setBaseValue(Attributes.ARMOR, defaultArmor);
            setBaseValue(LibAttributes.getArmorPenetration().value(), defaultArmorPenetration);
            setBaseValue(Attributes.ARMOR_TOUGHNESS, defaultArmorToughness);
            setBaseValue(Attributes.MOVEMENT_SPEED, defaultMovementSpeed);
            setBaseValue(Attributes.FOLLOW_RANGE, defaultFollowRange);
            setBaseValue(Attributes.KNOCKBACK_RESISTANCE, defaultKnockbackResistance);
            setBaseValue(Attributes.SCALE.value(), defaultScale);
        }
        defaultMultiplierAttributes.forEach(this::setBaseValue);
        appliedDefinition.attributes().multipliers().keySet().forEach(id -> {
            if (BuiltInRegistries.ATTRIBUTE.containsKey(id)) {
                Attribute attribute = BuiltInRegistries.ATTRIBUTE.get(id);
                if (getAttribute(attribute) != null)
                    defaultMultiplierAttributes.putIfAbsent(attribute, baseValue(attribute));
            }
        });
        CreatureDefinition.applyAttributes(this);
        setHealth(wasFullHealth ? getMaxHealth() : Math.min(oldHealth, getMaxHealth()));
        if (Math.abs(oldScale - getScale()) > 0.0001F) {
            refreshDimensions();
        }
        if (behaviorTreeRegistered) {
            goalSelector.removeGoal(behaviorTree);
            behaviorTree = createSafeBehaviorTree();
            goalSelector.addGoal(0, behaviorTree);
        }
        activeStates.forEach(state -> applyStateAttributes(state, true));
        CreatureDifficultyScaling.apply(this, false);
        onCreatureDefinitionReload();
    }

    /// 数据包覆盖刷新后的扩展点。多部件实体可在这里同步碰撞箱或重建几何缓存。
    protected void onCreatureDefinitionReload() {}

    private double baseValue(net.minecraft.world.entity.ai.attributes.Attribute attribute) {
        AttributeInstance instance = getAttribute(attribute);
        return instance == null ? 0.0D : instance.getBaseValue();
    }

    private void setBaseValue(net.minecraft.world.entity.ai.attributes.Attribute attribute, double value) {
        AttributeInstance instance = getAttribute(attribute);
        if (instance != null) instance.setBaseValue(value);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSoundEvents.ROUTINE_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSoundEvents.ROUTINE_DEATH.get();
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {}

    private @Nullable LivingEntity selectCombatTarget(LivingEntity proposed) {
        if (retaliationGoal != null && retaliationGoal.canUse()) {
            return retaliationGoal.target;
        }
        return EnemyTargeting.select(this, proposed);
    }

    private static final class PlayerTargetGoal extends NearestAttackableTargetGoal<Player> {
        private PlayerTargetGoal(BaseMonster monster, boolean mustSee) {
            super(monster, Player.class, mustSee, monster::canTargetPlayer);
            if (!mustSee && monster.canSensePlayersThroughBlocks()) {
                targetConditions.ignoreLineOfSight();
            }
        }
    }

    /// 只扩展本次反击目标的追击距离，主动搜索仍使用原属性。
    private final class RetaliationGoal extends TargetGoal {
        private @Nullable LivingEntity target;
        private double range;

        private RetaliationGoal() {
            super(BaseMonster.this, BaseMonster.this.mustSeePlayerTarget());
            setFlags(EnumSet.of(Flag.TARGET));
        }

        @Override
        public boolean canUse() {
            if (target == null || !EnemyTargeting.valid(mob, target, getFollowDistance())) {
                this.target = null;
                return false;
            }
            return true;
        }

        @Override
        public void start() {
            super.start();
            mob.setTarget(target);
        }

        @Override
        public boolean canContinueToUse() {
            return mob.getTarget() == target && canUse() && super.canContinueToUse();
        }

        @Override
        public void stop() {
            this.target = null;
            this.range = 0;
            super.stop();
        }

        @Override
        protected double getFollowDistance() {
            return Math.max(range, super.getFollowDistance());
        }
    }
}
