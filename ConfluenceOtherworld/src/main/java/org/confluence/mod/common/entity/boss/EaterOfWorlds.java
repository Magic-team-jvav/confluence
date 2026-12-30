package org.confluence.mod.common.entity.boss;

import it.unimi.dsi.fastutil.objects.ObjectLinkedOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import org.confluence.lib.ConfluenceMagicLib;
import org.confluence.lib.common.LibAttributes;
import org.confluence.lib.util.LibDateUtils;
import org.confluence.lib.util.LibUtils;
import org.confluence.mod.api.event.boss.BossEncounterEvent;
import org.confluence.mod.client.effect.particle.DestroyerDebrisParticle;
import org.confluence.mod.common.data.saved.KillBoard;
import org.confluence.mod.common.data.saved.MeteoriteTracker;
import org.confluence.mod.common.entity.EnemyTargeting;
import org.confluence.mod.common.entity.ai.BossMinionCoordinator;
import org.confluence.mod.common.entity.ai.bt.BTNode;
import org.confluence.mod.common.entity.ai.bt.BTRoot;
import org.confluence.mod.common.entity.ai.bt.leaf.WaitAction;
import org.confluence.mod.common.entity.monster.CreatureAttributeBuilder;
import org.confluence.mod.common.entity.monster.WormSegment;
import org.confluence.mod.common.entity.monster.difficulty.CreatureDifficultyScaling;
import org.confluence.mod.common.entity.projectile.HostileParticleProjectile;
import org.confluence.mod.common.init.ModTags;
import org.confluence.mod.common.init.entity.BossEntities;
import org.confluence.mod.common.init.entity.ModEntities;
import org.confluence.mod.common.init.entity.MonsterEntities;
import org.confluence.mod.common.item.common.TreasureBagItem;
import org.confluence.mod.util.AchievementUtils;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.function.IntFunction;

/// 由可独立破坏体节和可分裂链条组成的世界吞噬怪战斗实体。
///
/// 体节被摧毁后，剩余链条会重新选举头尾并继续战斗；Boss 栏则由主头部统一汇总。
public class EaterOfWorlds extends BaseWormBoss {
    public static final int INITIAL_SEGMENT_COUNT = 60;
    /// 失去目标后每 tick 保留的移动速度比例。
    private static final double IDLE_MOMENTUM = 0.8;
    private static final float ALIGN_TURN_DEGREES = 12.0F;
    private static final float DASH_TURN_DEGREES = 5.5F;

    private static final String ENCOUNTER_TAG = "Encounter";
    private static final String PRIMARY_TAG = "PrimaryHead";
    private static final String SEGMENT_COUNT_TAG = "ActiveSegmentCount";
    private static final String SEGMENT_HEALTHS_TAG = "SegmentHealths";
    private static final String MOVEMENT_PHASE_TAG = "MovementPhase";
    private static final String MOVEMENT_TICKS_TAG = "MovementTicks";
    private static final String DASH_VELOCITY_TAG = "DashVelocity";
    /// 头部最小转弯半径，以实际体节间距为单位。
    private static final double TURN_RADIUS_SEGMENTS = 2.5;

    private static final EntityDataAccessor<Optional<UUID>> ENCOUNTER_UUID = SynchedEntityData.defineId(EaterOfWorlds.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Boolean> PRIMARY_HEAD = SynchedEntityData.defineId(EaterOfWorlds.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<BlockPos> DEBRIS_ORIGIN = SynchedEntityData.defineId(EaterOfWorlds.class, EntityDataSerializers.BLOCK_POS);
    /// 头部出土时通知客户端生成完整方块飞溅的事件编号。
    private static final byte DEBRIS_EVENT = 73;
    /// 同一头部两次出土飞溅的最短间隔，单位 tick。
    private static final int DEBRIS_INTERVAL = 10;
    // 仅保存当前服务端世界内同一场世界吞噬者的多个分裂头；弱键避免卸载世界被静态表持有。
    private static final Map<ServerLevel, Map<UUID, EncounterState>> ENCOUNTERS = new WeakHashMap<>();

    private final Balance balance = bossBalance(Balance.class);
    private final List<Float> segmentHealths = new ArrayList<>();
    private int activeSegmentCount = INITIAL_SEGMENT_COUNT;
    private boolean restructuring;
    private boolean headDeathRuleHandled;
    private MovementPhase movementPhase = MovementPhase.ALIGN;
    private Vec3 dashVelocity = Vec3.ZERO;
    private int movementTicks;
    private int lastDebrisTick = -DEBRIS_INTERVAL;
    private int clientLerpSteps;
    private double clientLerpX;
    private double clientLerpY;
    private double clientLerpZ;
    private float clientLerpYaw;
    private float clientLerpPitch;

    public EaterOfWorlds(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 800;
        this.explosionResistance = 1.0F;
        resetSegmentHealths(INITIAL_SEGMENT_COUNT);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ENCOUNTER_UUID, Optional.empty());
        builder.define(PRIMARY_HEAD, true);
        builder.define(DEBRIS_ORIGIN, BlockPos.ZERO);
    }

    @Override
    public void onAddedToLevel() {
        if (!level().isClientSide && getEncounterUUID() == null) {
            setEncounterUUID(getUUID());
        }
        super.onAddedToLevel();
        registerEncounterHead();
    }

    @Override
    protected int getSegmentCount() {
        return activeSegmentCount;
    }

    @Override
    protected EntityType<? extends BossWormPart> getSegmentType() {
        return BossEntities.EATER_OF_WORLDS_SEGMENT.get();
    }

    double segmentCombatAttribute(boolean tail, Holder<Attribute> attribute, double base) {
        double expert = tail ? stateAttributeValue(BodySection.TAIL, attribute, base) : base;
        if (attribute == Attributes.ATTACK_DAMAGE)
            return expert * CreatureDifficultyScaling.attackMultiplier(this);
        if (attribute == Attributes.ARMOR_TOUGHNESS)
            return CreatureDifficultyScaling.difficulty(this).toughness(expert);
        return expert;
    }

    private float segmentMaxHealth() {
        return (float) (segmentAttribute(Attributes.MAX_HEALTH) * CreatureDifficultyScaling.healthMultiplier(this));
    }

    private static float segmentAttribute(Holder<Attribute> attribute) {
        return (float) DefaultAttributes.getSupplier(BossEntities.EATER_OF_WORLDS_SEGMENT.get())
                .getBaseValue(attribute);
    }

    private float encounterMaxHealth() {
        return getMaxHealth() + segmentMaxHealth() * INITIAL_SEGMENT_COUNT;
    }

    @Override
    public boolean sharesHurtAnimation() {return false;}

    @Override
    protected float getInitialSegmentHealth(int index) {
        return index >= 1 && index <= segmentHealths.size()
                ? segmentHealths.get(index - 1)
                : segmentMaxHealth();
    }

    @Override
    protected float getSegmentSpacing() {
        // 体节模型沿前后轴长 1 格，渲染倍率为 2.2；中心距必须与显示长度一致。
        return 2.2F;
    }

    /// 出生时使用盘曲链，而不是把六十个碰撞体叠在头部中心。
    ///
    /// 每一节都以头部反向为基准逐渐增加偏航角；这样完整身体在有限区块内展开，
    /// 同时首刻就具备正确间距，不会产生模型堆叠和批量接触伤害。
    @Override
    protected Vec3 getInitialSegmentPosition(int index, Vec3 previousPosition) {
        Vec3 direction = getLookAngle().multiply(1.0, 0.0, 1.0);
        if (direction.lengthSqr() <= 1.0E-7) {
            direction = new Vec3(0.0, 0.0, 1.0);
        }
        float curve = (0.2F - index * 0.08F / INITIAL_SEGMENT_COUNT) * index;
        // 每节稍向下偏，再按固定间距排列成螺旋。
        Vec3 step = direction.normalize().scale(-1.0D).yRot(curve).add(0.0D, -0.3D, 0.0D);
        return previousPosition.add(step.normalize().scale(getEffectiveSegmentSpacing()));
    }

    @Override
    protected boolean hurtSegment(BossWormPart segment, DamageSource source, float amount) {
        if (WormSegment.isWormDamage(source)) return false;
        if (restructuring || segment.getOwner() != this || segment.isInvulnerableTo(source) || amount <= 0.0F) {
            return false;
        }
        if (source.getEntity() instanceof Player player) {
            registerCombatParticipant(player);
        }
        int index = segment.getSegmentIndex();
        if (index < 1 || index > segmentHealths.size()
                || index > segments.size()
                || segments.get(index - 1) != segment
                || segment.isRemoved()) {
            return false;
        }

        amount = reduceResistedDamage(source, amount);
        float appliedDamage = source.is(DamageTypeTags.BYPASSES_ARMOR) ? amount
                : CombatRules.getDamageAfterAbsorb(segment, amount, source, LibAttributes.applyArmorPenetration(segment, source, (float) segment.getAttributeValue(Attributes.ARMOR)), (float) segment.getAttributeValue(Attributes.ARMOR_TOUGHNESS));
        if (appliedDamage <= 0.0F) return false;
        float remaining = Math.max(0.0F, segmentHealths.get(index - 1) - appliedDamage);
        segmentHealths.set(index - 1, remaining);
        segment.setPartHealth(remaining);
        segment.indicateHurt();
        if (level() instanceof ServerLevel serverLevel) {
            segment.playSound(SoundEvents.GENERIC_HURT, 0.8F, 0.9F + random.nextFloat() * 0.2F);
            Vec3 center = segment.getBoundingBox().getCenter();
            double spreadX = Math.max(0.15D, segment.getBbWidth() * 0.22D);
            double spreadY = Math.max(0.15D, segment.getBbHeight() * 0.22D);
            serverLevel.sendParticles(ParticleTypes.DAMAGE_INDICATOR,
                    center.x, center.y, center.z, 5,
                    spreadX, spreadY, spreadX, 0.05D);
            serverLevel.sendParticles(ParticleTypes.CRIT,
                    center.x, center.y, center.z, 8,
                    spreadX, spreadY, spreadX, 0.12D);
        }
        if (source.getEntity() instanceof LivingEntity attacker && canAttack(attacker))
            setTarget(attacker);
        if (remaining <= 0.0F) {
            if (level() instanceof ServerLevel serverLevel) {
                Vec3 center = segment.getBoundingBox().getCenter();
                serverLevel.sendParticles(ParticleTypes.POOF,
                        center.x, center.y, center.z, 18,
                        segment.getBbWidth() * 0.35D,
                        segment.getBbHeight() * 0.35D,
                        segment.getBbWidth() * 0.35D, 0.08D);
            }
            dropSegmentLoot(segment, source);
            splitAt(index, source);
        }
        return true;
    }

    private void dropSegmentLoot(BossWormPart segment, DamageSource source) {
        if (!(level() instanceof ServerLevel serverLevel) || !serverLevel.getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT))
            return;
        LootParams.Builder params = new LootParams.Builder(serverLevel)
                .withParameter(LootContextParams.ORIGIN, segment.position())
                .withParameter(LootContextParams.THIS_ENTITY, segment)
                .withParameter(LootContextParams.DAMAGE_SOURCE, source)
                .withOptionalParameter(LootContextParams.DIRECT_ATTACKING_ENTITY, source.getDirectEntity())
                .withOptionalParameter(LootContextParams.ATTACKING_ENTITY, source.getEntity());
        if (source.getEntity() instanceof ServerPlayer player) {
            params.withParameter(LootContextParams.LAST_DAMAGE_PLAYER, player).withLuck(player.getLuck());
        }
        LootTable table = serverLevel.getServer().reloadableRegistries().getLootTable(BossEntities.EATER_OF_WORLDS.get().getDefaultLootTable());
        for (ItemStack stack : table.getRandomItems(params.create(LootContextParamSets.ENTITY))) {
            serverLevel.addFreshEntity(new ItemEntity(serverLevel, segment.getX(), segment.getY(), segment.getZ(), stack));
        }
    }

    /// 世界吞噬怪不能使用原版地面导航。
    ///
    /// 它始终在三维空间中穿过方块移动，因此行为树只保留生命周期时钟，具体移动由
    /// 本类的服务端状态机统一处理。这样不会在地面路径创建失败后静止。
    @Override
    protected BTRoot createBT() {
        return new BTRoot() {
            @Override
            protected BTNode createTree() {
                return new WaitAction(20);
            }
        };
    }

    private void splitAt(int destroyedIndex, DamageSource source) {
        if (!(level() instanceof ServerLevel) || destroyedIndex < 1 || destroyedIndex > activeSegmentCount || restructuring)
            return;
        restructuring = true;
        try {
            List<Float> frontHealths = new ArrayList<>(segmentHealths.subList(0, destroyedIndex - 1));
            List<BossWormPart> frontParts = new ArrayList<>(segments.subList(0, destroyedIndex - 1));
            List<BossWormPart> oldParts = new ArrayList<>(segments);
            EaterOfWorlds rearHead = null;

            boolean rearTakesPrimaryRole = isMainBody() && frontHealths.isEmpty();
            if (destroyedIndex < activeSegmentCount) {
                BossWormPart rearHeadPart = segments.get(destroyedIndex);
                float rearHeadHealth = segmentHealths.get(destroyedIndex);
                List<Float> rearHealths = new ArrayList<>(segmentHealths.subList(destroyedIndex + 1, segmentHealths.size()));
                List<BossWormPart> rearParts = new ArrayList<>(segments.subList(destroyedIndex + 1, segments.size()));
                rearHead = spawnSplitHead(rearHeadPart.position(), rearHeadPart.getYRot(), rearHeadPart.getXRot(),
                        rearHeadHealth, rearHealths, rearParts, rearTakesPrimaryRole, true);
                if (rearHead == null) {
                    frontHealths.add(rearHeadHealth);
                    frontHealths.addAll(rearHealths);
                    frontParts.add(rearHeadPart);
                    frontParts.addAll(rearParts);
                }
            }

            segments.clear();
            segments.addAll(frontParts);
            for (BossWormPart part : oldParts) {
                if (!frontParts.contains(part) && part.getOwner() == this) part.discard();
            }

            // 断口前只剩头部时，该孤立节点不再构成一条有效链。后半条已接管主头职责时，
            // 直接结束旧头而不触发整场 Boss 的死亡结算。
            if (frontHealths.isEmpty() && rearHead != null) {
                spawnHeadDeathEater(source);
                discardSegments();
                activeSegmentCount = 0;
                segmentHealths.clear();
                if (isMainBody()) setPrimaryHead(false);
                discard();
                return;
            }

            retainWithHealths(frontHealths, frontParts);

            // 头后方只剩被摧毁的最后一节时，整条链已经没有身体，按头节点死亡结束。
            if (frontHealths.isEmpty()) {
                setHealth(0.0F);
                die(source);
            }
        } finally {
            restructuring = false;
        }
    }

    /// 前半链保留原实体与位置，仅刷新独立生命、索引和尾节标记。
    private void retainWithHealths(List<Float> healths, List<BossWormPart> parts) {
        activeSegmentCount = Math.min(INITIAL_SEGMENT_COUNT, healths.size());
        segmentHealths.clear();
        for (int index = 0; index < activeSegmentCount; index++) {
            segmentHealths.add(Mth.clamp(healths.get(index), 0.0F, segmentMaxHealth()));
        }
        segments.clear();
        segments.addAll(parts);
        for (int index = 0; index < segments.size(); index++) {
            segments.get(index).rebindTo(this, index + 1, index + 1 == activeSegmentCount);
        }
    }

    private @Nullable EaterOfWorlds spawnSplitHead(Vec3 position, float yaw, float pitch, float headHealth,
                                                   List<Float> bodyHealths, List<BossWormPart> bodyParts,
                                                   boolean primary, boolean divergeFromSource) {
        if (!(level() instanceof ServerLevel serverLevel)) return null;
        EaterOfWorlds head = BossEntities.EATER_OF_WORLDS.get().create(level());
        if (head == null) return null;

        head.setPos(position);
        head.setRot(yaw, pitch);
        head.setEncounterUUID(getEncounterUUID() == null ? getUUID() : getEncounterUUID());
        head.setPrimaryHead(false);
        head.activeSegmentCount = Math.min(INITIAL_SEGMENT_COUNT, bodyHealths.size());
        head.segmentHealths.clear();
        for (int index = 0; index < head.activeSegmentCount; index++) {
            head.segmentHealths.add(Mth.clamp(bodyHealths.get(index), 0.0F, segmentMaxHealth()));
        }
        BossMultiplayerEnhancement.copyEncounterScaling(this, head);
        head.setHealth(Mth.clamp(headHealth, 0.1F, (float) head.getMaxHealth()));
        head.inheritEncounterState(this);
        Vec3 inheritedVelocity = getDeltaMovement();
        LivingEntity splitTarget = head.getTarget();
        Vec3 initialVelocity = inheritedVelocity;
        if (divergeFromSource && splitTarget != null) {
            Vec3 towardTarget = head.getEncounterApproachPoint(splitTarget).subtract(position);
            if (towardTarget.lengthSqr() > 1.0E-7D) {
                initialVelocity = towardTarget.normalize().scale(balance.pursuitSpeed());
                head.faceCombatDirection(initialVelocity, 180.0F, 180.0F);
            }
        }
        head.setDeltaMovement(initialVelocity);
        head.setPersistenceRequired();
        /// 加入世界前绑定原有身体，避免 onAddedToWorld 创建整条替代链。
        List<Integer> previousIndices = bodyParts.stream().map(BossWormPart::getSegmentIndex).toList();
        head.segments.addAll(bodyParts);
        for (int index = 0; index < bodyParts.size(); index++) {
            bodyParts.get(index).rebindTo(head, index + 1, index + 1 == bodyParts.size());
        }
        if (!serverLevel.addFreshEntity(head)) {
            // 新头加入失败时归还身体，不能因清理新头而误删原链。
            head.segments.clear();
            for (int index = 0; index < bodyParts.size(); index++) {
                int oldIndex = previousIndices.get(index);
                bodyParts.get(index).rebindTo(this, oldIndex, oldIndex == activeSegmentCount);
            }
            head.discard();
            return null;
        }
        head.initSegments();
        head.setPrimaryHead(primary);
        if (primary) {
            for (ServerPlayer viewer : bossEvent.getPlayers()) head.addBossBarPlayer(viewer);
        }
        NeoForge.EVENT_BUS.post(new BossEncounterEvent.Inherited(head, this));
        return head;
    }

    @Override
    public void die(DamageSource source) {
        if (!level().isClientSide) spawnHeadDeathEater(source);
        if (!level().isClientSide && !restructuring && activeSegmentCount > 0 && !segments.isEmpty()) {
            BossWormPart promotedPart = segments.get(0);
            List<Float> remainingBody = new ArrayList<>(segmentHealths.subList(1, segmentHealths.size()));
            List<BossWormPart> remainingParts = new ArrayList<>(segments.subList(1, segments.size()));
            EaterOfWorlds promoted = spawnSplitHead(promotedPart.position(), promotedPart.getYRot(), promotedPart.getXRot(),
                    segmentHealths.get(0), remainingBody, remainingParts, isMainBody(), false);
            if (promoted != null) {
                segments.removeAll(remainingParts);
                setPrimaryHead(false);
                discard();
                return;
            }
        }

        if (!level().isClientSide && isMainBody()) {
            EaterOfWorlds successor = encounterHeads().stream()
                    .filter(candidate -> candidate != this && candidate.isAlive())
                    .findFirst().orElse(null);
            if (successor != null) {
                transferPrimaryRoleTo(successor);
            }
        }
        super.die(source);
        if (level() instanceof ServerLevel serverLevel && !isAlive() && shouldShowMessage()) {
            if (serverLevel.getDifficulty() != Difficulty.PEACEFUL && tryBeginDeathRewardSettlement()) {
                KillBoard.INSTANCE.defeat(getType());
                if (LibDateUtils.isWithinDayTime(LibDateUtils._00$00, LibDateUtils._04$30, serverLevel)
                        || !MeteoriteTracker.INSTANCE.spawnAtNextNight && serverLevel.random.nextBoolean()) {
                    MeteoriteTracker.INSTANCE.spawnAtNextNight = true;
                }
                for (var player : getOnlineCombatParticipants()) {
                    TreasureBagItem.createItemEntity(this, player);
                    AchievementUtils.awardAchievement(player, "worm_fodder");
                }
            }
        }
    }

    private void spawnHeadDeathEater(DamageSource source) {
        if (headDeathRuleHandled) return;
        headDeathRuleHandled = true;
        if (!isFtw() || !(level() instanceof ServerLevel serverLevel)) return;

        var eater = MonsterEntities.EATER_OF_SOULS.get().create(serverLevel);
        if (eater == null) return;
        eater.moveTo(getX(), getY(), getZ(), getYRot(), getXRot());

        LivingEntity inheritedTarget = getTarget();
        if (inheritedTarget == null || !inheritedTarget.isAlive() || !eater.canAttack(inheritedTarget)) {
            inheritedTarget = source.getEntity() instanceof LivingEntity attacker
                    && attacker.isAlive() && eater.canAttack(attacker)
                    ? attacker
                    : null;
        }
        if (inheritedTarget != null) {
            eater.setTarget(inheritedTarget);
            BossMinionCoordinator.faceTargetImmediately(eater, inheritedTarget);
        }

        // 注册表目前只有标准噬魂怪实体；生成点和目标继承集中在这里，后续增加大型变体时
        // 只需替换实体工厂，不会污染普通体节断裂逻辑。
        if (!serverLevel.addFreshEntity(eater)) eater.discard();
    }

    private void transferPrimaryRoleTo(EaterOfWorlds successor) {
        if (successor == this) return;
        successor.setPrimaryHead(true);
        for (ServerPlayer viewer : bossEvent.getPlayers()) successor.addBossBarPlayer(viewer);
        setPrimaryHead(false);
    }

    public @Nullable UUID getEncounterUUID() {
        return entityData.get(ENCOUNTER_UUID).orElse(null);
    }

    private void setEncounterUUID(UUID uuid) {
        entityData.set(ENCOUNTER_UUID, Optional.of(uuid));
    }

    private void setPrimaryHead(boolean primary) {
        entityData.set(PRIMARY_HEAD, primary);
        if (level().isClientSide) return;
        if (level() instanceof ServerLevel serverLevel && getEncounterUUID() != null) {
            EncounterState state = encounterState(serverLevel, getEncounterUUID());
            if (primary) {
                state.primaryHeadId = getUUID();
            } else if (getUUID().equals(state.primaryHeadId)) {
                state.primaryHeadId = null;
            }
        }
        if (!primary) {
            removeAllBossBarPlayers();
        } else if (level() instanceof ServerLevel serverLevel) {
            for (ServerPlayer player : serverLevel.players()) {
                if (distanceToSqr(player) <= 16384.0) addBossBarPlayer(player);
            }
        }
    }

    @Override
    public boolean isMainBody() {
        return entityData.get(PRIMARY_HEAD);
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        if (!isMainBody()) removeBossBarPlayer(player);
    }

    @Override
    protected float getBossBarProgress() {
        if (!isMainBody()) return super.getBossBarProgress();
        float remainingHealth = 0.0F;
        for (EaterOfWorlds head : encounterHeads()) remainingHealth += head.chainHealth();
        return remainingHealth / encounterMaxHealth();
    }

    @Override
    protected float getBossBarMaximumHealth() {
        return isMainBody() ? encounterMaxHealth() : super.getBossBarMaximumHealth();
    }

    private float chainHealth() {
        float total = getHealth();
        for (float health : segmentHealths) total += health;
        return total;
    }

    private List<EaterOfWorlds> encounterHeads() {
        UUID encounter = getEncounterUUID();
        if (encounter == null) return isAlive() ? List.of(this) : List.of();
        if (!(level() instanceof ServerLevel serverLevel)) {
            return level().getEntitiesOfClass(EaterOfWorlds.class, getBoundingBox().inflate(512.0),
                    candidate -> candidate.isAlive() && encounter.equals(candidate.getEncounterUUID()));
        }

        EncounterState state = encounterState(serverLevel, encounter);
        state.headIds.add(getUUID());
        List<EaterOfWorlds> heads = new ArrayList<>(state.headIds.size());
        var iterator = state.headIds.iterator();
        while (iterator.hasNext()) {
            UUID headId = iterator.next();
            var entity = serverLevel.getEntity(headId);
            if (entity instanceof EaterOfWorlds candidate
                    && candidate.isAlive()
                    && encounter.equals(candidate.getEncounterUUID())) {
                heads.add(candidate);
            } else {
                iterator.remove();
                if (headId.equals(state.primaryHeadId)) state.primaryHeadId = null;
            }
        }
        heads.sort(Comparator.comparing(EaterOfWorlds::getUUID));
        return heads;
    }

    private void registerEncounterHead() {
        if (!(level() instanceof ServerLevel serverLevel) || getEncounterUUID() == null) return;
        EncounterState state = encounterState(serverLevel, getEncounterUUID());
        shareCombatParticipants(state.participants);
        state.headIds.add(getUUID());
        EaterOfWorlds currentPrimary = resolveLoadedHead(serverLevel, state.primaryHeadId, getEncounterUUID());
        if (isMainBody()) {
            if (currentPrimary != null && currentPrimary != this)
                currentPrimary.setPrimaryHead(false);
            setPrimaryHead(true);
        } else if (currentPrimary == null) {
            // 分裂后的任意已加载链都必须能维持整场战斗；原主头稍后加载时会重新接管。
            setPrimaryHead(true);
        }
    }

    private void unregisterEncounterHead() {
        if (!(level() instanceof ServerLevel serverLevel) || getEncounterUUID() == null) return;
        Map<UUID, EncounterState> levelStates = ENCOUNTERS.get(serverLevel);
        if (levelStates == null) return;
        EncounterState state = levelStates.get(getEncounterUUID());
        if (state == null) return;
        state.headIds.remove(getUUID());
        if (getUUID().equals(state.primaryHeadId)) state.primaryHeadId = null;
        if (state.primaryHeadId == null) {
            var iterator = state.headIds.iterator();
            while (iterator.hasNext()) {
                UUID candidateId = iterator.next();
                EaterOfWorlds candidate = resolveLoadedHead(serverLevel, candidateId, getEncounterUUID());
                if (candidate != null) {
                    candidate.setPrimaryHead(true);
                    break;
                }
                iterator.remove();
            }
        }
        if (state.headIds.isEmpty()) levelStates.remove(getEncounterUUID());
        if (levelStates.isEmpty()) ENCOUNTERS.remove(serverLevel);
    }

    private static @Nullable EaterOfWorlds resolveLoadedHead(ServerLevel level, @Nullable UUID headId, UUID encounterId) {
        if (headId == null) return null;
        return level.getEntity(headId) instanceof EaterOfWorlds head
                && head.isAlive()
                && encounterId.equals(head.getEncounterUUID())
                ? head : null;
    }

    private static EncounterState encounterState(ServerLevel level, UUID encounter) {
        return ENCOUNTERS.computeIfAbsent(level, ignored -> new java.util.HashMap<>())
                .computeIfAbsent(encounter, ignored -> new EncounterState());
    }

    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        if (!level().isClientSide) unregisterEncounterHead();
    }

    private void resetSegmentHealths(int count) {
        segmentHealths.clear();
        for (int index = 0; index < count; index++) segmentHealths.add(segmentMaxHealth());
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        UUID encounter = getEncounterUUID();
        if (encounter != null) tag.putUUID(ENCOUNTER_TAG, encounter);
        tag.putBoolean(PRIMARY_TAG, isMainBody());
        tag.putInt(SEGMENT_COUNT_TAG, activeSegmentCount);
        ListTag healths = new ListTag();
        for (float health : segmentHealths) healths.add(FloatTag.valueOf(health));
        tag.put(SEGMENT_HEALTHS_TAG, healths);
        tag.putInt(MOVEMENT_PHASE_TAG, movementPhase.ordinal());
        tag.putInt(MOVEMENT_TICKS_TAG, movementTicks);
        if (movementPhase == MovementPhase.DASH || movementPhase == MovementPhase.WINDUP)
            saveVector(tag, DASH_VELOCITY_TAG, dashVelocity);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID(ENCOUNTER_TAG)) setEncounterUUID(tag.getUUID(ENCOUNTER_TAG));
        entityData.set(PRIMARY_HEAD, !tag.contains(PRIMARY_TAG) || tag.getBoolean(PRIMARY_TAG));
        activeSegmentCount = tag.contains(SEGMENT_COUNT_TAG)
                ? Mth.clamp(tag.getInt(SEGMENT_COUNT_TAG), 0, INITIAL_SEGMENT_COUNT)
                : INITIAL_SEGMENT_COUNT;
        ListTag healths = tag.getList(SEGMENT_HEALTHS_TAG, FloatTag.TAG_FLOAT);
        segmentHealths.clear();
        for (int index = 0; index < activeSegmentCount; index++) {
            float maximum = segmentMaxHealth();
            float health = index < healths.size() ? healths.getFloat(index) : maximum;
            segmentHealths.add(Mth.clamp(health, 0.0F, maximum));
        }
        this.movementPhase = MovementPhase.fromOrdinal(tag.getInt(MOVEMENT_PHASE_TAG));
        this.movementTicks = Math.max(0, tag.getInt(MOVEMENT_TICKS_TAG));
        this.dashVelocity = loadVector(tag, DASH_VELOCITY_TAG);
    }

    @Override
    protected BossEvent.BossBarColor getBossBarColor() {
        return BossEvent.BossBarColor.PURPLE;
    }

    @Override
    protected double getCombatPlayerRange() {
        // 分裂后的多条链可能同时位于竞技场两端；实际距离由所有头部和体节
        // 的最近锚点共同判定，因此这里需要覆盖整场遭遇。
        return 512.0D;
    }

    @Override
    protected double combatAnchorDistanceSqr(LivingEntity target) {
        double nearest = super.combatAnchorDistanceSqr(target);
        UUID encounter = getEncounterUUID();
        if (encounter == null || !(level() instanceof ServerLevel)) return nearest;

        for (EaterOfWorlds head : encounterHeads()) {
            if (head == this) continue;
            nearest = Math.min(nearest, head.distanceToSqr(target));
            for (BossWormPart segment : head.segments) {
                if (segment.isAlive()) nearest = Math.min(nearest, segment.distanceToSqr(target));
            }
        }
        return nearest;
    }

    @Override
    public void tick() {
        BlockPos previousPos = blockPosition();
        BlockState previousState = !level().isClientSide && LibUtils.hasChunkAt(level(), previousPos) ? level().getBlockState(previousPos) : Blocks.AIR.defaultBlockState();
        if (isAlive() && !level().isClientSide) {
            acquireTargetFromHeadRange();
            restoreEncounterTargetBeforeLifecycle();
        }
        super.tick();
        if (!isAlive()) return;
        if (level().isClientSide) {
            tickClientInterpolation();
            return;
        }
        synchronizeEncounterTarget();
        tickWormMovement();
        tickEmergenceDebris(previousPos, previousState);
        tickHeadSpit();
        updateSegmentChain();
        tickEntityContactAttack();
    }

    /// 仅头部从有碰撞的方块进入空气时触发；分裂后的头部各自检测，不改动地形。
    private void tickEmergenceDebris(BlockPos previousPos, BlockState previousState) {
        if (!(level() instanceof ServerLevel server) || tickCount - lastDebrisTick < DEBRIS_INTERVAL
                || previousState.getCollisionShape(level(), previousPos).isEmpty()
                || !LibUtils.hasChunkAt(server, blockPosition()) || !level().getBlockState(blockPosition()).isAir())
            return;
        lastDebrisTick = tickCount;
        entityData.set(DEBRIS_ORIGIN, previousPos);
        server.getChunkSource().broadcastAndSend(this,
                new ClientboundSetEntityDataPacket(getId(), List.of(SynchedEntityData.DataValue.create(DEBRIS_ORIGIN, entityData.get(DEBRIS_ORIGIN)))));
        level().broadcastEntityEvent(this, DEBRIS_EVENT);
    }

    @Override
    public void handleEntityEvent(byte event) {
        if (level().isClientSide && event == DEBRIS_EVENT) {
            DestroyerDebrisParticle.spawn(entityData.get(DEBRIS_ORIGIN), getBbWidth() * 0.5);
        } else super.handleEntityEvent(event);
    }

    /// 按 TerraEntity 的实际索敌语义，从每条已加载头部周围 300 格直接选择玩家。
    ///
    /// 公共 Boss 生命周期使用整场锚点距离维持既有目标，适合处理超长链条和分裂遭遇；
    /// 初次获取目标不能反过来依赖整条链的所有部件坐标，否则一个尚未初始化或异常的部件
    /// 就可能让距离结果失效。这里先以头部的有限坐标完成搜索，再交给遭遇层同步到其他头部。
    private void acquireTargetFromHeadRange() {
        if (!(level() instanceof ServerLevel serverLevel)) return;
        if (getAuthoritativeLivingTarget() != null && !(getAuthoritativeLivingTarget() instanceof Player))
            return;
        if (getTarget() instanceof Player current && isDirectlyTargetable(current)) return;

        double maximumAggro = Double.NEGATIVE_INFINITY;
        double nearestDistanceSqr = Double.POSITIVE_INFINITY;
        Player selected = null;
        for (ServerPlayer player : serverLevel.players()) {
            if (!isDirectlyTargetable(player)) continue;
            var aggro = player.getAttribute(ConfluenceMagicLib.AGGRO);
            double aggroValue = aggro == null ? 0.0D : aggro.getValue();
            double distanceSqr = distanceToSqr(player);
            int aggroComparison = Double.compare(aggroValue, maximumAggro);
            int distanceComparison = Double.compare(distanceSqr, nearestDistanceSqr);
            if (aggroComparison > 0
                    || (aggroComparison == 0 && distanceComparison < 0)
                    || (aggroComparison == 0 && distanceComparison == 0
                    && (selected == null || player.getUUID().compareTo(selected.getUUID()) < 0))) {
                maximumAggro = aggroValue;
                nearestDistanceSqr = distanceSqr;
                selected = player;
            }
        }
        if (selected == null) return;

        setTarget(selected);
        registerCombatParticipant(selected);
        UUID encounter = getEncounterUUID();
        if (encounter != null) {
            encounterState(serverLevel, encounter).targetId = selected.getUUID();
        }
    }

    private boolean isDirectlyTargetable(Player player) {
        return isEligibleCombatPlayer(player) && distanceToSqr(player) < balance.targetSearchRange() * balance.targetSearchRange();
    }

    @Override
    protected boolean usesPostMovementContactAttack() {
        return true;
    }

    /// 分裂头可能先于主头进入本 tick。公共 Boss 生命周期运行前先从遭遇记录恢复目标，
    /// 避免各头因实体执行顺序不同而各自累计脱战计时。
    private void restoreEncounterTargetBeforeLifecycle() {
        if (!(level() instanceof ServerLevel serverLevel) || getEncounterUUID() == null) return;
        EncounterState state = encounterState(serverLevel, getEncounterUUID());
        LivingEntity sharedTarget = resolveEncounterTarget(serverLevel, state);
        if (sharedTarget == null) sharedTarget = selectCombatTarget(getTarget());
        if (sharedTarget != null) {
            state.targetId = sharedTarget.getUUID();
            inheritEncounterTarget(sharedTarget);
        }
    }

    private void synchronizeEncounterTarget() {
        if (!isMainBody() || !(level() instanceof ServerLevel serverLevel) || getEncounterUUID() == null)
            return;
        List<EaterOfWorlds> heads = encounterHeads();
        EncounterState state = encounterState(serverLevel, getEncounterUUID());
        LivingEntity sharedTarget = getAuthoritativeLivingTarget();
        if (sharedTarget == null) sharedTarget = resolveEncounterTarget(serverLevel, state);
        if (sharedTarget == null) {
            for (EaterOfWorlds head : heads) {
                sharedTarget = head.getAuthoritativeLivingTarget();
                if (sharedTarget != null) break;
            }
        }
        state.targetId = sharedTarget == null ? null : sharedTarget.getUUID();
        if (sharedTarget == null) return;

        for (EaterOfWorlds head : heads) {
            head.inheritEncounterTarget(sharedTarget);
        }
    }

    private @Nullable LivingEntity resolveEncounterTarget(ServerLevel level, EncounterState state) {
        if (state.targetId == null || !(level.getEntity(state.targetId) instanceof LivingEntity target))
            return null;
        return canInheritEncounterTarget(target) ? target : null;
    }

    private boolean canInheritEncounterTarget(LivingEntity target) {
        if (target instanceof Player player) return isValidCurrentCombatPlayer(player);
        double range = getCombatPlayerRange();
        return EnemyTargeting.allowsTarget(this, target) && combatAnchorDistanceSqr(target) < range * range;
    }

    private void inheritEncounterTarget(LivingEntity target) {
        if (!canInheritEncounterTarget(target)) return;
        if (target instanceof Player player) registerCombatParticipant(player);
        if (getTarget() != target) setTarget(target);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return super.hurt(source, reduceResistedDamage(source, amount));
    }

    /// 专家以上只减免指定爆炸物及蜜蜂的伤害，本体与体节采用同一规则。
    private float reduceResistedDamage(DamageSource source, float amount) {
        Entity direct = source.getDirectEntity();
        return isExpert() && direct != null && direct.getType().is(ModTags.EntityTypes.EATER_RESISTED_PROJECTILES)
                ? amount * 0.2F : amount;
    }

    private void tickHeadSpit() {
        if (!isExpert() || getTarget() == null || !getTarget().isAlive() || !hasLineOfSight(getTarget()))
            return;
        int chance = Math.round(30.0F + 100.0F * getHealth() / getMaxHealth());
        if (random.nextInt(chance) == 0) shootVileSpit(getBoundingBox().getCenter());
    }

    void shootVileSpit(Vec3 origin) {
        LivingEntity target = getTarget();
        if (target == null) return;
        HostileParticleProjectile projectile = ModEntities.VILE_SPIT_PROJECTILE.get().create(level());
        if (projectile == null) return;
        projectile.configure(this, origin, target, (float) getAttributeValue(Attributes.ATTACK_DAMAGE));
        if (!level().addFreshEntity(projectile)) projectile.discard();
    }

    private void tickWormMovement() {
        LivingEntity target = getTarget();
        if (target == null || !target.isAlive()) {
            beginPhase(MovementPhase.ALIGN);
            setDeltaMovement(getDeltaMovement().scale(IDLE_MOMENTUM));
            return;
        }

        this.movementTicks++;
        switch (movementPhase) {
            case DIVE -> {
                Vec3 dive = getLookAngle().scale(3.0).add(0, -6.0, 0);
                steerAndAdvance(position().add(dive), pursuitSpeed(), ALIGN_TURN_DEGREES);
                if (movementTicks >= balance.diveTicks()) beginPhase(MovementPhase.ALIGN);
            }
            case ALIGN -> approach(target);
            case WINDUP -> {
                steerAndAdvance(position().add(dashVelocity), balance.windupSpeed(), ALIGN_TURN_DEGREES);
                if (movementTicks >= balance.windupTicks()) beginPhase(MovementPhase.DASH);
            }
            case DASH -> {
                steerAndAdvance(position().add(dashVelocity), dashVelocity.length(), DASH_TURN_DEGREES);
                if (movementTicks >= balance.dashTicks()) beginPhase(MovementPhase.DIVE);
            }
        }
    }

    private void approach(LivingEntity target) {
        Vec3 center = getBoundingBox().getCenter();
        Vec3 offset = target.getBoundingBox().getCenter().subtract(center);
        double distance = offset.length();
        Vec3 aim = getEncounterApproachPoint(target).subtract(center);
        // 近身错过目标时先拉开转弯距离，避免绕着目标打转。
        if (distance < 6.0 && offset.dot(getLookAngle()) < distance * 0.5) {
            steerAndAdvance(position().add(getLookAngle()), pursuitSpeed(), ALIGN_TURN_DEGREES);
            return;
        }
        double catchUp = Mth.clamp((distance - 8.0) / 10.0, 0.0, 1.0);
        double speed = Mth.lerp(catchUp, pursuitSpeed(), dashSpeed());
        steerAndAdvance(position().add(aim), speed, ALIGN_TURN_DEGREES);
        if (
                movementTicks >= balance.alignTicks() && distance >= 4.0 && distance <= balance.dashRange()
                        && angleBetween(getLookAngle(), aim) < Math.PI / 12.0
        ) {
            this.dashVelocity = aim.normalize().scale(dashSpeed());
            beginPhase(MovementPhase.WINDUP);
        }
    }

    private double pursuitSpeed() {
        return balance.pursuitSpeed() * (isFtw() ? 1.5 / 1.1 : 1.0);
    }

    private double dashSpeed() {
        return balance.dashSpeed() * (isFtw() ? 1.5 / 1.1 : 1.0);
    }

    private Vec3 getEncounterApproachPoint(LivingEntity target) {
        Vec3 center = target.getBoundingBox().getCenter();
        double distance = center.distanceTo(getBoundingBox().getCenter());
        Vec3 velocity = target.getKnownMovement();
        double leadTicks = Math.min(6.0, distance / dashSpeed());
        Vec3 lead = velocity.normalize().scale(Math.min(3.0, velocity.length() * leadTicks));
        Vec3 aim = center.add(lead);
        // 分裂头从不同方向接近，进入冲刺范围前逐渐收回侧向偏移。
        double spread = Mth.clamp(distance - balance.dashRange(), 0.0, 6.0);
        if (spread == 0 || encounterHeads().size() <= 1) return aim;
        int hash = getUUID().hashCode();
        double angle = Math.floorMod(hash, 12) * Mth.TWO_PI / 12.0;
        double vertical = (Math.floorMod(hash >>> 8, 5) - 2) * 0.25;
        return aim.add(Math.cos(angle) * spread, vertical * spread, Math.sin(angle) * spread);
    }

    private void steerAndAdvance(Vec3 destination, double speed, float maximumTurnDegrees) {
        double radius = getEffectiveSegmentSpacing() * TURN_RADIUS_SEGMENTS;
        float turn = (float) Math.min(maximumTurnDegrees, Math.toDegrees(speed / radius));
        steerInThreeDimensions(destination, speed, turn);
        Vec3 movement = getDeltaMovement();
        if (movement.lengthSqr() > 1.0E-7) {
            setPos(position().add(movement));
            this.hasImpulse = true;
        }
        // 本刻已直接移动头部，避免下一刻原版移动再应用一次速度。
        setDeltaMovement(Vec3.ZERO);
    }

    private void beginPhase(MovementPhase phase) {
        this.movementPhase = phase;
        this.movementTicks = 0;
    }

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch,
                       int steps) {
        if (!level().isClientSide || distanceToSqr(x, y, z) > 4096.0D) {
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
        clientLerpSteps = Math.max(1, steps);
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

    @Override
    public boolean canAttack(LivingEntity target) {
        return !(target instanceof EaterOfWorlds) && super.canAttack(target);
    }

    public enum BodySection {
        /// 尾部体节，使用尾部参数。
        TAIL
    }

    private enum MovementPhase {
        // 冲刺结束后减速下潜，完成整段回转再追击。
        DIVE,
        // 调整朝向，追击满最短时间且目标进入起冲范围后蓄力。
        ALIGN,
        // 沿蓄力时锁定的方向直冲，结束后下潜。
        DASH,
        // 减速并保持冲刺方向，给目标留出横向躲避的时间。
        WINDUP;

        private static final IntFunction<MovementPhase> BY_ID = ByIdMap.continuous(Enum::ordinal, values(), ByIdMap.OutOfBoundsStrategy.CLAMP);

        private static MovementPhase fromOrdinal(int ordinal) {
            return BY_ID.apply(ordinal);
        }
    }

    private static final class EncounterState {
        private final LinkedHashSet<UUID> headIds = new LinkedHashSet<>();
        private final Set<UUID> participants = new ObjectLinkedOpenHashSet<>();
        private @Nullable UUID primaryHeadId;
        private @Nullable UUID targetId;
    }

    /// @param diveTicks         冲刺后下潜回转的时间，单位为刻。
    /// @param alignTicks        再次蓄力前的最短追击时间，单位为刻。
    /// @param windupTicks       锁定方向后的蓄力时间，单位为刻。
    /// @param dashTicks         每次直冲的持续时间，单位为刻。
    /// @param pursuitSpeed      下潜和近距离追击速度，单位为格/刻。
    /// @param windupSpeed       蓄力时的前进速度，单位为格/刻。
    /// @param dashSpeed         冲刺速度及远距离追击速度上限，单位为格/刻。
    /// @param dashRange         锁定冲刺的最大距离，单位为格。
    /// @param targetSearchRange 重新索敌的最大距离，单位为格。
    public record Balance(
            int diveTicks, int alignTicks, int windupTicks, int dashTicks,
            double pursuitSpeed, double windupSpeed, double dashSpeed, double dashRange,
            double targetSearchRange
    ) implements CreatureAttributeBuilder.BossBalance {}
}
