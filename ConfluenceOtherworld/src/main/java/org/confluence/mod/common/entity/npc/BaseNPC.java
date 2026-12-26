package org.confluence.mod.common.entity.npc;

import PortLib.extensions.com.mojang.serialization.DataResult.PortDataResultExtension;
import com.google.common.collect.ImmutableList;
import com.mojang.serialization.Dynamic;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.sensing.Sensor;
import net.minecraft.world.entity.ai.sensing.SensorType;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import org.confluence.lib.util.LibUtils;
import org.confluence.mod.Confluence;
import org.confluence.mod.api.event.npc.NPCHabitatEvent;
import org.confluence.mod.api.event.npc.NPCHouseChangedEvent;
import org.confluence.mod.common.data.map.CreatureDefinition;
import org.confluence.mod.common.data.saved.Bestiary;
import org.confluence.mod.common.data.saved.HouseHandler;
import org.confluence.mod.common.data.spawner.HouseArrival;
import org.confluence.mod.common.data.spawner.NPCSpawner;
import org.confluence.mod.common.entity.ai.CombatLookControl;
import org.confluence.mod.common.entity.ai.CombatMoveControl;
import org.confluence.mod.common.entity.monster.CreatureAttributeBuilder;
import org.confluence.mod.common.entity.npc.ai.*;
import org.confluence.mod.common.entity.npc.chat.ChatLine;
import org.confluence.mod.common.entity.npc.chat.ChatManager;
import org.confluence.mod.common.entity.npc.chat.NPCChat;
import org.confluence.mod.common.entity.npc.house.House;
import org.confluence.mod.common.entity.npc.house.HouseValidater;
import org.confluence.mod.common.entity.npc.mood.MoodEnvironment;
import org.confluence.mod.common.entity.npc.mood.NPCMood;
import org.confluence.mod.common.entity.npc.trade.NPCTradeList;
import org.confluence.mod.common.entity.npc.trade.NPCTradeMenu;
import org.confluence.mod.common.entity.npc.trade.NPCTradeOffer;
import org.confluence.mod.common.entity.projectile.BaseBulletEntity;
import org.confluence.mod.common.entity.projectile.NPCWeaponProjectile;
import org.confluence.mod.common.entity.projectile.arrow.BaseArrowEntity;
import org.confluence.mod.common.init.ModEffects;
import org.confluence.mod.common.init.ModSecretSeeds;
import org.confluence.mod.common.init.entity.ModEntities;
import org.confluence.mod.common.init.entity.NpcEntities;
import org.confluence.mod.common.init.gun.GunSounds;
import org.confluence.mod.common.init.item.GunItems;
import org.confluence.mod.common.menu.NPCReforgeMenu;
import org.confluence.mod.common.menu.NPCServiceMenu;
import org.confluence.mod.network.s2c.OpenNPCDialogPacketS2C;
import org.confluence.mod.util.AchievementUtils;
import org.confluence.terra_furniture.common.entity.RideableEntityNull;
import org.jetbrains.annotations.Nullable;
import org.mesdag.portlib.event.PortEventHandler;
import org.mesdag.portlib.network.PortPacketDistributor;
import org.mesdag.portlib.wrapper.world.entity.ai.attributes.PortAttributeModifier;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.*;

/// 城镇 NPC 的公共实体基础。
public abstract class BaseNPC extends PathfinderMob implements GeoEntity {
    protected static final ImmutableList<SensorType<? extends Sensor<? super BaseNPC>>> SENSOR_TYPES = ImmutableList.of(SensorType.NEAREST_LIVING_ENTITIES, SensorType.NEAREST_PLAYERS, SensorType.HURT_BY);
    protected static final ImmutableList<MemoryModuleType<?>> MEMORY_TYPES = ImmutableList.of(
            MemoryModuleType.HOME,
            MemoryModuleType.WALK_TARGET,
            MemoryModuleType.LOOK_TARGET,
            MemoryModuleType.NEAREST_VISIBLE_LIVING_ENTITIES,
            MemoryModuleType.NEAREST_LIVING_ENTITIES,
            MemoryModuleType.HURT_BY_ENTITY
    );
    private static final EntityDataAccessor<CompoundTag> DATA_CHAT = SynchedEntityData.defineId(BaseNPC.class, EntityDataSerializers.COMPOUND_TAG);
    private static final EntityDataAccessor<CompoundTag> DATA_MOOD = SynchedEntityData.defineId(BaseNPC.class, EntityDataSerializers.COMPOUND_TAG);
    private static final EntityDataAccessor<Boolean> DATA_AWAITING_INTERACTION = SynchedEntityData.defineId(BaseNPC.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_SHIMMERED = SynchedEntityData.defineId(BaseNPC.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_HAS_COMBAT_TARGET = SynchedEntityData.defineId(BaseNPC.class, EntityDataSerializers.BOOLEAN);
    private static final UUID SKYBLOCK_ATTACK_MODIFIER = PortAttributeModifier.rl2uuid(Confluence.asResource("skyblock_town_attack"));
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("move.walk");
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("misc.idle");
    /// 心情值达到该值时购买价格已触底，对应“尽可能快乐”。
    private static final int HAPPIEST_MOOD = 134;
    private static final TicketType<Integer> RESCUE_RELOCATION = TicketType.create("confluence:npc_rescue", Integer::compareTo, 200);
    // 停止战斗或受击后，延迟五秒才开始自然回血。
    private static final int HEALTH_REGEN_COMBAT_DELAY = 100;
    private static final int FIND_HOUSE_INTERVAL_MASK = 511;

    protected final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    protected House house = House.EMPTY;
    protected NPCMood mood;
    @Nullable
    protected NPCChat currentChat;
    protected NPCSpawner.Region region = NPCSpawner.Region.ZERO;
    protected BlockPos spawnAtPos = BlockPos.ZERO;
    private final Map<ChatLine, Integer> chatCooldowns = new HashMap<>();
    private final CreatureAttributeBuilder.Definition registration;
    private boolean regionInitialized;
    private RescueEncounter encounter;
    private boolean spawnAtPosInitialized;
    private long homelessDeparture = Long.MAX_VALUE;
    private @Nullable BlockPos rescueDestination;
    private boolean rescueChunksRequested;
    private boolean relocatedFromAnotherDimension;
    private int chatForceCooldown = 50;
    private int chatDisplayTicks;
    @Nullable
    private Player interactingPlayer;
    private int dialogExpiresAt;
    private double healthRegenerationProgress;
    private int healthRegenerationDelay;

    public BaseNPC(EntityType<? extends BaseNPC> type, Level level) {
        super(type, level);
        moveControl = new CombatMoveControl(this);
        lookControl = new CombatLookControl(this);
        this.mood = new NPCMood(type);
        registration = ModEntities.creatureAttributes(type);
        if (registration == null || registration.npc() == null)
            throw new IllegalStateException("Missing NPC attributes for " + type);
        applySkyblockModifier();
        setHealth(getMaxHealth());
        ensureFixedWeapon();
        setPathfindingMalus(BlockPathTypes.DANGER_FIRE, -1.0F);
        setPathfindingMalus(BlockPathTypes.DAMAGE_FIRE, -1.0F);
        setPathfindingMalus(BlockPathTypes.DANGER_OTHER, -1.0F);
        setPathfindingMalus(BlockPathTypes.DAMAGE_OTHER, -1.0F);
        setPathfindingMalus(BlockPathTypes.LAVA, -1.0F);
    }

    public void scheduleRescueRelocation(BlockPos destination) {
        rescueDestination = destination.immutable();
        rescueChunksRequested = false;
    }

    /// 救援和异地分房共用迁移流程，不能留下指向原地点的寻路目标或回家坐标。
    public void relocateTo(BlockPos pos) {
        getNavigation().stop();
        getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
        setDeltaMovement(Vec3.ZERO);
        teleportTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        this.spawnAtPos = house.isValid() ? house.center() : pos.immutable();
        this.spawnAtPosInitialized = true;
        this.rescueDestination = null;
        NPCSpawner.INSTANCE.trackNPC(this);
    }

    public NPCMood getMood() {
        return mood;
    }

    /// 常住居民即使暂时无房，也会参与幸福度计算。
    public boolean isTownResident() {
        return NpcEntities.isResident(getType()) && !requiresRescue();
    }

    /// 空报告表示没有心情，和心情值为 100 的普通居民不同。
    public boolean hasMood() {
        return !entityData.get(DATA_MOOD).isEmpty();
    }

    public void setCurrentChat(@Nullable NPCChat chat) {
        this.currentChat = chat;
        this.chatDisplayTicks = chat == null ? 0 : 100;
        if (!level().isClientSide) {
            CompoundTag encoded = chat == null ? new CompoundTag() : NPCChat.CODEC.encodeStart(NbtOps.INSTANCE, chat).result().filter(CompoundTag.class::isInstance).map(CompoundTag.class::cast).orElseGet(CompoundTag::new);
            entityData.set(DATA_CHAT, encoded, true);
        }
    }

    @Nullable
    public NPCChat getCurrentChat() {
        return currentChat;
    }

    public int getChatDisplayTicks() {
        return chatDisplayTicks;
    }

    public void tickChatCooldowns(List<ChatLine> lines) {
        if (chatForceCooldown > 0) chatForceCooldown--;
        chatCooldowns.keySet().retainAll(lines);
        for (ChatLine line : lines) {
            chatCooldowns.putIfAbsent(line, Math.max(1, line.cooldownTicks()));
        }
        chatCooldowns.replaceAll((line, ticks) -> Math.max(0, ticks - 1));
    }

    public boolean canTriggerChat(ChatLine line) {
        return chatForceCooldown <= 0 && chatCooldowns.getOrDefault(line, Integer.MAX_VALUE) == 0;
    }

    public void markChatTriggered(ChatLine line) {
        chatForceCooldown = 50;
        chatCooldowns.put(line, Math.max(1, (int) (line.cooldownTicks() * (1.0F + random.nextFloat() * 0.5F))));
    }

    /// 住所按房屋中心的实际群系和世界层级判断，屋顶遮光不影响地表判定。
    public boolean canLiveAt(BlockPos pos) {
        boolean allowed = acceptsHabitat(pos);
        return PortEventHandler.postEventWithReturn(new NPCHabitatEvent(this, pos.immutable(), allowed)).isAllowed();
    }

    /// 城镇宠物可以和居民共住，访客及待救援者不占住房。
    public boolean canHaveHouse() {
        return !requiresRescue() && !NpcEntities.isVisitor(getType());
    }

    public boolean canOccupy(House candidate) {
        if (!canHaveHouse()) return false;
        NPCSpawner.Region destination = new NPCSpawner.Region(candidate.center());
        return canLiveAt(candidate.center()) && NPCSpawner.INSTANCE.canMoveIn(this, destination)
                && !HouseHandler.INSTANCE.isOccupiedByOther(level().dimension(), candidate, getUUID(), isTownPet());
    }

    public void setHouse(House house) {
        if (!canHaveHouse()) house = House.EMPTY;
        if (house.isValid() && !canOccupy(house)) return;
        if (!house.isValid() && this.house.isValid() && !canLiveAt(this.house.center())) {
            this.spawnAtPos = blockPosition();
        }
        House previous = this.house;
        this.house = house;
        if (house.isValid()) {
            this.rescueDestination = null;
            this.homelessDeparture = Long.MAX_VALUE;
            this.spawnAtPos = house.center();
            this.spawnAtPosInitialized = true;
            restrictTo(house.center(), 20);
            getBrain().setMemory(MemoryModuleType.HOME, GlobalPos.of(level().dimension(), house.center()));
            NPCSpawner.Region newRegion = new NPCSpawner.Region(house.center());
            NPCSpawner.INSTANCE.moveNPCToAnotherRegion(this, region, newRegion);
            AchievementUtils.noHobo_itCanTalk(this, newRegion);
        } else {
            getBrain().eraseMemory(MemoryModuleType.HOME);
            clearRestriction();
        }
        if (!level().isClientSide && !house.equals(previous)) {
            HouseHandler.INSTANCE.setHouse(this, house);
            PortEventHandler.postEvent(new NPCHouseChangedEvent(this, previous, house));
        }
    }

    public House getHouse() {
        return house;
    }

    public NPCNightRoutine getActiveNightRoutine() {
        return NPCNightRoutine.activeAt(level());
    }

    public boolean canFollowDailyRoutine() {
        return isAlive() && !requiresRescue() && rescueDestination == null && !isLeashed()
                && !isInWater() && hurtTime == 0 && getTarget() == null && getInteractingPlayer() == null;
    }

    public void setHomelessDeparture(long deadline) {
        homelessDeparture = deadline;
    }

    public boolean isTownPet() {
        return false;
    }

    public NPCSpawner.Region getRegion() {
        return region;
    }

    public void setRegion(NPCSpawner.Region region) {
        this.region = region;
        regionInitialized = true;
    }

    @Override
    public void handleEntityEvent(byte event) {
        if (event == RescueEncounter.CALL) {
            if (encounter == null) encounter = new RescueEncounter(this);
            encounter.highlight();
        } else super.handleEntityEvent(event);
    }

    /// 仅收到近距离呼救的客户端显示短暂轮廓。
    public boolean showsRescueOutline(Player player) {
        return shouldInteract() && isAlive() && encounter != null && encounter.isHighlighted(player);
    }

    public boolean shouldInteract() {
        return entityData.get(DATA_AWAITING_INTERACTION);
    }

    public void setShouldInteract(boolean should) {
        entityData.set(DATA_AWAITING_INTERACTION, should);
        if (!should) encounter = null;
    }

    /// 尚未完成首次救援的实体不能自行入住或因迁移获得永久解锁。
    public boolean requiresRescue() {
        return shouldInteract();
    }

    /// 只改变本实例的救援状态；存档解锁与区域迁移由生成管理器处理。
    public void setRescued() {
        setShouldInteract(false);
    }

    /// 查询独立于职业与性别的微光外观；不以实体类型转换代替这一状态。
    public boolean isShimmered() {
        return entityData.get(DATA_SHIMMERED);
    }

    /// 外观资格由注册处声明；其他 NPC 实现可以覆写，不依赖客户端资源决定服务端行为。
    public boolean supportsShimmerAppearance() {
        return NpcEntities.hasShimmerAppearance(getType());
    }

    /// 同步外观状态；缺少变种素材时渲染端仍回退普通外观，不改变实体数值。
    public void setShimmered(boolean shimmered) {
        entityData.set(DATA_SHIMMERED, shimmered && supportsShimmerAppearance());
    }

    /// 性别等实体变种转换先复制原生存档状态，保留名字、装备、效果及子类数据。
    /// 新实例保留自己的 UUID；区域和房屋账本只在成功加入世界后迁移。
    public void copyShimmerStateFrom(BaseNPC source) {
        CompoundTag state = source.saveWithoutId(new CompoundTag());
        state.remove("UUID");
        load(state);
        /// 原生存档只保存永久属性修饰器，补齐装备和效果带来的临时修饰器。
        getAttributes().assignValues(source.getAttributes());
        copyResidenceFrom(source);
        tickCount = source.tickCount;
        chatCooldowns.clear();
        chatCooldowns.putAll(source.chatCooldowns);
        chatForceCooldown = source.chatForceCooldown;
        chatDisplayTicks = source.currentChat == null ? 0 : source.chatDisplayTicks;
        healthRegenerationProgress = source.healthRegenerationProgress;
        healthRegenerationDelay = source.healthRegenerationDelay;
        CompoundTag chatState = source.currentChat == null ? new CompoundTag() : source.entityData.get(DATA_CHAT).copy();
        /// 新实体的客户端也使用剩余展示时间，不能因重新跟踪而把旧气泡重新播放完整一轮。
        if (source.currentChat != null) chatState.putInt("DisplayTicks", chatDisplayTicks);
        entityData.set(DATA_CHAT, chatState);
        currentChat = source.currentChat == null ? null : new NPCChat(source.currentChat.text(), source.currentChat.emoji(), source.currentChat.item().map(ItemStack::copy));
        CompoundTag moodState = source.entityData.get(DATA_MOOD).copy();
        mood.loadTag(moodState);
        entityData.set(DATA_MOOD, moodState);
    }

    /// 变体转换先复制住所与待救状态，不提前提交区域占用、解锁或入住成就。
    public void copyResidenceFrom(BaseNPC source) {
        setShouldInteract(source.shouldInteract());
        region = source.region;
        regionInitialized = source.regionInitialized;
        homelessDeparture = source.homelessDeparture;
        spawnAtPos = source.spawnAtPos;
        spawnAtPosInitialized = source.spawnAtPosInitialized;
        if (source.rescueDestination != null) scheduleRescueRelocation(source.rescueDestination);
        house = canHaveHouse() && source.house.isValid() && canLiveAt(source.house.center())
                ? new House(Optional.of(getUUID()), source.house.min(), source.house.max()) : House.EMPTY;
        if (house.isValid()) {
            restrictTo(house.center(), 20);
            getBrain().setMemory(MemoryModuleType.HOME, GlobalPos.of(level().dimension(), house.center()));
        } else {
            getBrain().eraseMemory(MemoryModuleType.HOME);
            clearRestriction();
        }
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        if (target instanceof Player || target instanceof BaseNPC) return false;
        return target.canBeSeenAsEnemy() && !NPCAttackBlacklist.contains(target.getType());
    }

    /// 在基础护甲和永久增益之外实时加入当前世界进度提供的 NPC 防御。
    @Override
    public int getArmorValue() {
        int armor = super.getArmorValue() + NPCCombatProgression.current().defense();
        if (hasEffect(ModEffects.DRYADS_BLESSING.get())) {
            armor += LibUtils.switchByDifficulty(level(), 2, 7, 12, 12);
        }
        return armor;
    }

    /// 自卫和紧急撤离都只接受能到达且远离威胁的落点。
    ///
    /// @param threat 威胁所在的世界坐标
    public @Nullable Path findRetreatPath(Vec3 threat) {
        Vec3 destination = DefaultRandomPos.getPosAway(this, 8, 4, threat);
        if (destination == null) return null;
        BlockPos end = BlockPos.containing(destination);
        if (Vec3.atBottomCenterOf(end).distanceToSqr(threat) <= position().distanceToSqr(threat))
            return null;
        Path path = getNavigation().createPath(end, 0);
        return path != null && path.canReach() ? path : null;
    }

    /// 威胁绕到身后时，原来的后撤路线可能已经指向敌人。
    public boolean isRetreatingFrom(Vec3 threat) {
        BlockPos end = getNavigation().getTargetPos();
        if (getNavigation().isDone() || end == null) return false;
        Vec3 route = Vec3.atBottomCenterOf(end).subtract(position());
        return route.x * (getX() - threat.x) + route.z * (getZ() - threat.z) > 0;
    }

    /// 子类可在睡眠、被束缚等状态下临时关闭自卫目标。
    public boolean canDefendSelf() {
        return !requiresRescue();
    }

    // 客户端使用同步状态控制自卫武器和战斗姿势，避免读取未同步的攻击目标。
    public boolean hasCombatTarget() {
        return isAlive() && entityData.get(DATA_HAS_COMBAT_TARGET);
    }

    @Override
    public CombatLookControl getLookControl() {
        return (CombatLookControl) lookControl;
    }

    /// 客户端只同步自卫状态，实际目标始终由 Mob 管理。
    public void setDefending(boolean defending) {
        entityData.set(DATA_HAS_COMBAT_TARGET, defending);
    }

    /// 同一职业的不同实体类型可以配置不同的自卫数值。
    public final CreatureAttributeBuilder.NpcStats npcStats() {
        return registration.npc();
    }

    public final NPCCombatValues combatValues() {
        return NPCCombatValues.resolve(this);
    }

    /// 每秒自然回复量，数据包优先。
    public final double healthRegeneration() {
        return creatureDefinition().behavior().healthRegenerationOr(npcStats().healthRegeneration());
    }

    /// 近战职业在准备攻击时停止后撤。
    public boolean holdsGround() {
        return false;
    }

    /// 每轮进入前摇时调用一次，供职业同步起手动作。
    public void beginAttack() {}

    /// 由自卫目标在完成瞄准和前摇后调用，非战斗居民没有出手动作。
    public void performAttack(NPCCombatTarget target, NPCCombatValues values) {}

    /// 连射默认重复首发动作，混合弹种的职业可单独实现后续出手。
    public void performFollowUp(NPCCombatTarget target, NPCCombatValues values) {
        performAttack(target, values);
    }

    /// 返回当前数据包重载轮次中该实体类型的数值覆盖。
    public CreatureDefinition creatureDefinition() {
        return CreatureDefinition.get(getType());
    }

    public List<NPCTradeOffer> selectTradeOffers(List<NPCTradeOffer> offers) {
        return offers;
    }

    /// 同一 NPC 的所有服务共用占用者，不能抢占其他玩家正在进行的交互。
    public boolean canStartInteraction(ServerPlayer player) {
        Player current = getInteractingPlayer();
        return hurtTime == 0 && isInteractionValid(player) && player.containerMenu == player.inventoryMenu
                && (current == null || current == player);
    }

    public boolean canTradeWith(ServerPlayer player) {
        return getInteractingPlayer() == player && isInteractionValid(player)
                && (player.containerMenu == player.inventoryMenu || ownsServiceMenu(player));
    }

    public void openTradeMenu(ServerPlayer player) {
        if (!canTradeWith(player)) return;
        var shop = NPCTradeList.getAvailableOffers(player, this);
        if (shop.offers().isEmpty()) return;
        NetworkHooks.openScreen(player, new SimpleMenuProvider((id, inv, ignored) -> new NPCTradeMenu(id, inv, this, shop.offers(), shop.revision()), getDisplayName()), buf -> buf.writeInt(getId()));
        bindServiceMenu(player);
    }

    public void openReforgeMenu(ServerPlayer player) {
        if (getType() != NpcEntities.GOBLIN_TINKERER.get() || !canTradeWith(player)) return;
        ItemStack carried = player.containerMenu.getCarried();
        player.containerMenu.setCarried(ItemStack.EMPTY);
        player.openMenu(new SimpleMenuProvider((id, inv, ignored) -> new NPCReforgeMenu(id, inv, this), Component.empty()));
        player.containerMenu.setCarried(carried);
        player.containerMenu.broadcastChanges();
        bindServiceMenu(player);
    }

    public @Nullable Player getInteractingPlayer() {
        Player player = interactingPlayer;
        if (player == null) return null;
        if (!isInteractionValid(player) || !ownsServiceMenu(player)
                && (player.containerMenu != player.inventoryMenu || tickCount >= dialogExpiresAt)) {
            interactingPlayer = null;
            return null;
        }
        return player;
    }

    public void endServiceSession(Player player, NPCServiceMenu closingMenu) {
        if (interactingPlayer != player) return;
        /// 旧菜单的延迟关闭不能撤销同一 NPC 已接续的新菜单。
        if (player.containerMenu instanceof NPCServiceMenu current
                && current != closingMenu && current.getNPC() == this) return;
        interactingPlayer = null;
        dialogExpiresAt = 0;
    }

    public void updateDialogSession(ServerPlayer player, boolean open) {
        if (interactingPlayer != player || ownsServiceMenu(player)) return;
        if (!open || !isInteractionValid(player) || player.containerMenu != player.inventoryMenu) {
            interactingPlayer = null;
        } else {
            dialogExpiresAt = tickCount + 60;
        }
    }

    /// 有效受击立即结束交互，让撤退和自卫目标接管；菜单按正常关闭流程归还物品。
    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide) {
            healthRegenerationDelay = HEALTH_REGEN_COMBAT_DELAY;
            healthRegenerationProgress = 0;
            leaveChair();
            Player player = interactingPlayer;
            interactingPlayer = null;
            dialogExpiresAt = 0;
            if (player instanceof ServerPlayer serverPlayer && ownsServiceMenu(player)) {
                serverPlayer.closeContainer();
            }
        }
        return hurt;
    }

    public void stopForInteraction() {
        leaveNightRest();
        getNavigation().stop();
        getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
        setSpeed(0.0F);
        setXxa(0.0F);
        setZza(0.0F);
        setJumping(false);
        Vec3 motion = getDeltaMovement();
        setDeltaMovement(0.0D, motion.y, 0.0D);
    }

    /// 卸载时记录最后所在区块，避免居民在两次定期登记之间走远后选房加载了旧位置。
    @Override
    public void onRemovedFromWorld() {
        if (!level().isClientSide && getRemovalReason() == RemovalReason.UNLOADED_TO_CHUNK) {
            if (isTemporaryRescue()) NPCSpawner.INSTANCE.forgetNPC(this);
            else NPCSpawner.INSTANCE.trackNPC(this);
        }
        super.onRemovedFromWorld();
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public boolean canBeLeashed(Player player) {
        return !isLeashed();
    }

    @Override
    public void tick() {
        if (level().isClientSide && deathTime > 0 && isAlive()) deathTime = 0;
        // 睡眠状态可能比当前目标先从存档恢复，起床仍以当前时钟和住所为准。
        if (!level().isClientSide && isSleeping()
                && (getActiveNightRoutine() != NPCNightRoutine.REST_AT_HOME || !canFollowDailyRoutine()
                || !house.isValid() || getSleepingPos().filter(house::contains).isEmpty())) {
            stopSleeping();
        }
        super.tick();
        if (level() instanceof ServerLevel server && isAlive() && shouldInteract() && tickCount % 20 == 0) {
            if (encounter == null) encounter = new RescueEncounter(this);
            encounter.tick(server);
        }
        if (!level().isClientSide && tickCount % 100 == 0) NPCSpawner.INSTANCE.trackNPC(this);
        if (chatDisplayTicks > 0 && --chatDisplayTicks == 0) setCurrentChat(null);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_CHAT.equals(key) && level().isClientSide) {
            CompoundTag encoded = entityData.get(DATA_CHAT);
            this.currentChat = encoded.isEmpty() ? null : NPCChat.CODEC.parse(NbtOps.INSTANCE, encoded).result().orElse(null);
            this.chatDisplayTicks = currentChat == null ? 0 : encoded.contains("DisplayTicks")
                    ? Math.max(0, Math.min(100, encoded.getInt("DisplayTicks"))) : 100;
        }
        if (DATA_MOOD.equals(key) && level().isClientSide) {
            mood.loadTag(entityData.get(DATA_MOOD));
        }
    }

    public boolean isSittingInChair() {
        return getVehicle() instanceof RideableEntityNull;
    }

    public void leaveNightRest() {
        if (isSleeping()) stopSleeping();
        leaveChair();
    }

    public void leaveChair() {
        if (isSittingInChair()) stopRiding();
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "movement", 5, state -> {
            return state.setAndContinue(state.isMoving() && !isSleeping() && !isSittingInChair() ? WALK : IDLE);
        }));
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (house.isValid()) {
            PortDataResultExtension.ifSuccess(House.CODEC.encodeStart(NbtOps.INSTANCE, house), t -> tag.put("House", t));
        }
        PortDataResultExtension.ifSuccess(NPCSpawner.Region.CODEC.encodeStart(NbtOps.INSTANCE, region), t -> tag.put("Region", t));
        if (homelessDeparture != Long.MAX_VALUE)
            tag.putLong("HomelessDeparture", homelessDeparture);
        tag.putBoolean("ShouldInteract", shouldInteract());
        tag.putBoolean("Shimmered", isShimmered());
        tag.putString("HomeDimension", level().dimension().location().toString());
        if (rescueDestination != null) tag.putLong("RescueDestination", rescueDestination.asLong());
        PortDataResultExtension.ifSuccess(BlockPos.CODEC.encodeStart(NbtOps.INSTANCE, spawnAtPos), t -> tag.put("SpawnAtPos", t));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        homelessDeparture = tag.contains("HomelessDeparture") ? tag.getLong("HomelessDeparture") : Long.MAX_VALUE;
        setShouldInteract(tag.getBoolean("ShouldInteract"));
        setShimmered(tag.getBoolean("Shimmered"));
        house = House.EMPTY;
        relocatedFromAnotherDimension = tag.contains("HomeDimension") && !tag.getString("HomeDimension").equals(level().dimension().location().toString());
        if (!relocatedFromAnotherDimension && tag.contains("RescueDestination")) {
            scheduleRescueRelocation(BlockPos.of(tag.getLong("RescueDestination")));
        }
        if (!relocatedFromAnotherDimension && tag.contains("House")) {
            House.CODEC.parse(NbtOps.INSTANCE, tag.get("House"))
                    .result().ifPresent(loaded -> {
                        house = canHaveHouse() ? loaded : House.EMPTY;
                        if (house.isValid()) {
                            spawnAtPos = house.center();
                            spawnAtPosInitialized = true;
                        }
                    });
        }
        if (tag.contains("Region")) {
            PortDataResultExtension.ifSuccess(NPCSpawner.Region.CODEC.parse(NbtOps.INSTANCE, tag.get("Region")), this::setRegion);
        }
        if (!relocatedFromAnotherDimension && tag.contains("SpawnAtPos")) {
            PortDataResultExtension.ifSuccess(BlockPos.CODEC.parse(NbtOps.INSTANCE, tag.get("SpawnAtPos")), r -> {
                this.spawnAtPos = r;
                this.spawnAtPosInitialized = true;
            });
        }
        if (relocatedFromAnotherDimension || !canHaveHouse()) {
            house = House.EMPTY;
            getBrain().eraseMemory(MemoryModuleType.HOME);
            if (relocatedFromAnotherDimension) spawnAtPosInitialized = false;
            clearRestriction();
        } else if (house.isValid()) {
            this.rescueDestination = null;
            restrictTo(house.center(), 20);
            getBrain().setMemory(MemoryModuleType.HOME, GlobalPos.of(level().dimension(), house.center()));
        }
    }

    public BlockPos getSpawnAtPos() {
        return spawnAtPos;
    }

    @Override
    public void onAddedToWorld() {
        super.onAddedToWorld();
        // 旧区块重新加载时，已经获救或在别处重新遇到的同职业不再重复出现。
        if (!level().isClientSide && isTemporaryRescue() && NPCSpawner.INSTANCE.isSupersededRescue(this)) {
            discard();
            return;
        }
        if (house.isValid()) setRegion(new NPCSpawner.Region(house.center()));
        else if (!regionInitialized) setRegion(new NPCSpawner.Region(blockPosition()));
        if (!level().isClientSide) {
            if (!canHaveHouse()) HouseHandler.INSTANCE.removeHouse(level().dimension(), getUUID());
            NPCSpawner.INSTANCE.normalizeRescueState(this);
            initName();
            applyCreatureDefinition();
            ensureFixedWeapon();
        }
        if (!spawnAtPosInitialized) {
            this.spawnAtPos = blockPosition();
            this.spawnAtPosInitialized = true;
        }
        if (!level().isClientSide && relocatedFromAnotherDimension) {
            NPCSpawner.INSTANCE.moveNPCToAnotherRegion(this, region, new NPCSpawner.Region(blockPosition()));
            relocatedFromAnotherDimension = false;
        }
        if (!level().isClientSide) {
            NPCSpawner.INSTANCE.applyBenedictions(this);
            NPCSpawner.INSTANCE.trackNPC(this);
        }
    }

    @Override
    public void die(DamageSource source) {
        boolean wasDead = dead;
        super.die(source);
        if (!wasDead && dead && level() instanceof ServerLevel level)
            onResidentDeath(level, source);
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide) {
            if (reason.shouldDestroy() || reason == RemovalReason.CHANGED_DIMENSION) {
                NPCSpawner.INSTANCE.forgetNPC(this);
            } else {
                NPCSpawner.INSTANCE.trackNPC(this);
            }
        }
        super.remove(reason);
    }

    /// 执行不叠加手持物品属性的固定伤害近战，避免固有武器重复计算伤害。
    public void melee(NPCCombatTarget target, NPCCombatValues values) {
        if (target.hitbox().hurt(damageSources().mobAttack(this), values.damage())) {
            target.owner().knockback(0.3, getX() - target.hitbox().getX(), getZ() - target.hitbox().getZ());
        }
        swing(InteractionHand.MAIN_HAND);
    }

    /// 发射不消耗物品的基础枪弹，并沿用枪弹轨迹、伤害类型和客户端表现。
    public void shootBullet(NPCCombatTarget target, NPCCombatValues values) {
        shootBullet(target, values.damage(), values.projectileSpeed());
    }

    /// 使用给定伤害和速度创建一枚不消耗物品的基础枪弹。
    public void shootBullet(NPCCombatTarget target, float damage, double speed) {
        BaseBulletEntity bullet = new BaseBulletEntity(this, GunItems.MUSKET_BULLET.toStack());
        bullet.setDamage(damage);
        bullet.setPenetrate(0);
        Vec3 velocity = target.aim(this).subtract(bullet.position()).normalize().scale(speed);
        bullet.setInitialVelocity(velocity);
        if (level().addFreshEntity(bullet)) {
            swing(InteractionHand.MAIN_HAND);
            playSound(GunSounds.getSound(getMainHandItem()), 1, 1);
        }
    }

    /// 发射使用公共泰拉箭实体的箭矢；向导在困难模式下可将其点燃。
    public void shootArrow(NPCCombatTarget target, NPCCombatValues values, boolean flaming) {
        AbstractArrow arrow = new BaseArrowEntity(ModEntities.BASE_ARROW.get(), this, new ItemStack(Items.ARROW), getMainHandItem());
        arrow.setBaseDamage(values.damage() / values.projectileSpeed());
        if (flaming) arrow.igniteForSeconds(5);
        target.shoot(this, arrow, values.projectileSpeed(), 1);
        playSound(SoundEvents.ARROW_SHOOT, 1, 1);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(DATA_CHAT, new CompoundTag());
        entityData.define(DATA_MOOD, new CompoundTag());
        entityData.define(DATA_SHIMMERED, false);
        entityData.define(DATA_AWAITING_INTERACTION, false);
        entityData.define(DATA_HAS_COMBAT_TARGET, false);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new GroundPathNavigation(this, level) {
            @Override
            protected PathFinder createPathFinder(int maxVisitedNodes) {
                this.nodeEvaluator = new NPCWalkNodeEvaluator();
                this.nodeEvaluator.setCanPassDoors(true);
                return new PathFinder(nodeEvaluator, maxVisitedNodes);
            }
        };
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new NPCTradeGoal(this));
        this.goalSelector.addGoal(2, new NPCHurtRetreatGoal(this));
        // 护士在优先级 3 治疗。让路可以抢占日常路径，但不能打断自卫和紧急撤离。
        this.goalSelector.addGoal(4, new NPCDefenseGoal(this));
        this.goalSelector.addGoal(5, new NPCShelterGoal(this, NPCShelterGoal.Trigger.INVASION));
        this.goalSelector.addGoal(6, new NPCYieldGoal(this));
        this.goalSelector.addGoal(7, new NPCReturnHomeGoal(this));
        this.goalSelector.addGoal(7, new NPCNightRestGoal(this));
        this.goalSelector.addGoal(8, new NPCShelterGoal(this, NPCShelterGoal.Trigger.RAIN));
        this.goalSelector.addGoal(9, new NPCChairRestGoal(this));
        this.goalSelector.addGoal(10, new NPCObserveSurroundingsGoal(this));
        this.goalSelector.addGoal(11, new WaterAvoidingRandomStrollGoal(this, 1.0));
        this.goalSelector.addGoal(12, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(13, new RandomLookAroundGoal(this));
        registerDoorGoal();
    }

    protected final void registerDoorGoal() {
        if (getNavigation() instanceof GroundPathNavigation navigation) {
            navigation.setCanOpenDoors(true);
            this.goalSelector.addGoal(0, new NPCDoorGoal(this));
        }
    }

    @Override
    protected Brain.Provider<?> brainProvider() {
        return Brain.provider(MEMORY_TYPES, SENSOR_TYPES);
    }

    @Override
    @SuppressWarnings("unchecked")
    protected Brain<?> makeBrain(Dynamic<?> dynamic) {
        Brain<BaseNPC> brain = (Brain<BaseNPC>) brainProvider().makeBrain(dynamic);
        registerBrainGoals(brain);
        return brain;
    }

    protected void registerBrainGoals(Brain<BaseNPC> brain) {}

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        ServerLevel level = (ServerLevel) level();
        Player interacting = getInteractingPlayer();
        tickRescueRelocation(level, interacting == null);
        if (interacting == null) tickBrain(level);
        else stopForInteraction();
        if (rescueDestination == null) tickFindHouse(level);
        if (level.getDayTime() >= homelessDeparture && !house.isValid()) {
            NPCSpawner.INSTANCE.onNPCRemoved(this);
            discard();
            return;
        }
        tickMood();
        tickHealthRegeneration();
        ChatManager.tickNPC(this);
        if (tickCount % 20 == 0) {
            ensureFixedWeapon();
        }

        // 由于NPCHouseBehaviors#walkToHouse疑似不能触发，于是在tick里判断
        // 过远时传送回自己的出生点
        if (rescueDestination == null && !isLeashed() && spawnAtPos != null &&
                (house == null || !house.contains(blockPosition())) &&
                level().getGameTime() % 100 == 2 && level().players().stream().noneMatch(player -> player.distanceToSqr(this) < 32 * 32)
        ) {
            double sqr = blockPosition().distSqr(spawnAtPos);
            if (sqr > 64 * 64 || (sqr > 500 && getActiveNightRoutine() != NPCNightRoutine.OFF)) {
                teleportTo(spawnAtPos.getX(), spawnAtPos.getY(), spawnAtPos.getZ());
            }
        }
    }

    protected void tickMood() {
        if ((tickCount + getId()) % 20 != 0) return;
        refreshMood();
    }

    @SuppressWarnings("unchecked")
    protected void tickBrain(ServerLevel level) {
        Brain<BaseNPC> brain = (Brain<BaseNPC>) getBrain();
        brain.tick(level, this);
    }

    /// 每 512 tick 重新验证已有房屋；无房时从当前位置尝试发现房屋。
    protected void tickFindHouse(ServerLevel level) {
        if (!canHaveHouse() || (tickCount & FIND_HOUSE_INTERVAL_MASK) != 0) return;
        BlockPos scanPos = house.isValid() ? house.center() : blockPosition();
        if (!level.isLoaded(scanPos)) return;

        House found = HouseValidater.scan(level, scanPos).make(getUUID());
        setHouse(found.isValid() && !canOccupy(found) ? House.EMPTY : found);
    }

    protected boolean acceptsHabitat(BlockPos pos) {
        return true;
    }

    protected final <T extends CreatureAttributeBuilder.NpcBalance> T npcBalance(Class<T> type) {
        if (!type.isInstance(npcStats().balance()))
            throw new IllegalStateException("Missing " + type.getName() + " for " + getType());
        return type.cast(npcStats().balance());
    }

    /// 自卫时展示的武器，可随世界进度切换。
    protected Item defenseWeapon() {
        return Items.AIR;
    }

    protected final void throwWeapon(NPCCombatTarget target, NPCCombatValues values, ItemStack item, ResourceLocation effect) {
        throwWeapon(target, values, item, effect, NPCWeaponProjectile.DEFAULT_LIFETIME_TICKS);
    }

    /// 投掷虚拟弹药，寿命以刻计。
    protected final void throwWeapon(NPCCombatTarget target, NPCCombatValues values, ItemStack item, ResourceLocation effect, int lifetime) {
        var projectile = new NPCWeaponProjectile(this, item, values.damage(), effect, lifetime);
        target.shoot(this, projectile, values.projectileSpeed(), 1);
        swing(InteractionHand.MAIN_HAND);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer sp) {
            initName();
            if (hand == InteractionHand.OFF_HAND || !canStartInteraction(sp))
                return InteractionResult.SUCCESS;
            boolean awaitingRescue = requiresRescue();
            recordInteraction(sp);
            if (isTownPet() && player.getItemInHand(hand).isEmpty()) {
                AchievementUtils.awardAchievement(sp, "feeling_petty");
            }
            if (hasMood() && getMood().getValue() >= HAPPIEST_MOOD) {
                AchievementUtils.awardAchievement(sp, "leading_landlord");
            }

            var shop = NPCTradeList.getAvailableOffers(sp, this);
            int deaths = this instanceof NurseNPC ? sp.getStats().getValue(Stats.CUSTOM.get(Stats.DEATHS)) : 0;
            PortPacketDistributor.sendToPlayer(sp, new OpenNPCDialogPacketS2C(
                    getId(), !shop.offers().isEmpty(), awaitingRescue && !requiresRescue(), canHaveHouse() && !getHouse().isValid(), deaths));
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    protected void recordInteraction(ServerPlayer player) {
        setCustomNameVisible(hasCustomName());
        refreshMood();
        interactingPlayer = player;
        dialogExpiresAt = tickCount + 60;
        stopForInteraction();
        /// 首次救援统一处理，睡姿渔夫与待救城镇 NPC 不再各自维护解锁链路。
        NPCSpawner.INSTANCE.completeRescue(this, player);
        // 图鉴记录
        if (!Bestiary.INSTANCE.containsKey(this)) Bestiary.INSTANCE.updateEntry(this, false);
    }

    protected final void initName() {
        if (hasCustomName()) return;
        String name = NPCNames.Loader.getInstance().getRandomName(getType(), getRandom1211());
        if (name != null) setCustomName(Component.literal(name));
    }

    protected void onResidentDeath(ServerLevel level, DamageSource source) {
        NPCSpawner.INSTANCE.onNPCRemoved(this);
    }

    private void tickRescueRelocation(ServerLevel level, boolean canRelocate) {
        if (rescueDestination == null || isLeashed()) return;
        // 解救后玩家可能立即回城。交谈期间续期，避免对话结束时救援现场或目标区块已卸载。
        if (!rescueChunksRequested || !canRelocate && tickCount % 100 == 0) {
            rescueChunksRequested = true;
            level.getChunkSource().addRegionTicket(RESCUE_RELOCATION, chunkPosition(), 2, getId(), true);
            level.getChunkSource().addRegionTicket(RESCUE_RELOCATION, new ChunkPos(rescueDestination), 4, getId(), true);
        }
        if (!canRelocate || tickCount % 20 != 0 || !level.isLoaded(rescueDestination)) return;
        // 获救已确定归属。优先入住空房，没有空房时也要回到重生点所在区域等候分房。
        var arrival = HouseArrival.find(level, rescueDestination, this);
        if (arrival.isPresent()) {
            arrival.get().assignTo(this);
            relocateTo(arrival.get().position());
        } else {
            NPCSpawner.findSafeSpawnLocation(level, rescueDestination, this).ifPresent(this::relocateTo);
        }
    }

    private void refreshMood() {
        ServerLevel level = (ServerLevel) level();
        if (!isTownResident() || ModSecretSeeds.DONT_DIG_UP.match(level) || ModSecretSeeds.GET_FIXED_BOI.match(level)) {
            if (hasMood()) {
                CompoundTag empty = new CompoundTag();
                mood.loadTag(empty);
                entityData.set(DATA_MOOD, empty);
            }
            return;
        }
        mood.evaluate(this, MoodEnvironment.around(this, level));
        CompoundTag state = mood.toTag();
        if (!state.equals(entityData.get(DATA_MOOD))) entityData.set(DATA_MOOD, state);
    }

    /// 按注册默认值或数据包覆盖累计自然恢复，支持低于每秒 1 点的精确速率。
    private void tickHealthRegeneration() {
        if (getTarget() != null && getTarget().isAlive()) {
            healthRegenerationDelay = HEALTH_REGEN_COMBAT_DELAY;
            healthRegenerationProgress = 0;
            return;
        }
        if (healthRegenerationDelay > 0) {
            healthRegenerationDelay--;
            return;
        }
        if (!isAlive()) return;
        if (getHealth() >= getMaxHealth()) {
            healthRegenerationProgress = 0;
            return;
        }
        healthRegenerationProgress += healthRegeneration() / 20.0;
        int amount = (int) healthRegenerationProgress;
        if (amount <= 0) return;
        heal(Math.min(getMaxHealth() - getHealth(), amount));
        healthRegenerationProgress -= amount;
    }

    /// 恢复职业固有武器，并处理困难模式武器切换。
    private void ensureFixedWeapon() {
        Item weapon = defenseWeapon();
        if (getMainHandItem().is(weapon)) return;
        setItemSlot(EquipmentSlot.MAINHAND, weapon == net.minecraft.world.item.Items.AIR ? ItemStack.EMPTY : new ItemStack(weapon));
        setDropChance(EquipmentSlot.MAINHAND, 0);
    }

    /// 先恢复注册默认值再应用数据包覆盖，使删除覆盖文件也能回到默认状态。
    private void applyCreatureDefinition() {
        float oldHealth = getHealth();
        float oldMaxHealth = getMaxHealth();
        boolean wasFullHealth = Math.abs(oldHealth - oldMaxHealth) < 0.001F;
        restoreRegisteredAttributes();
        CreatureDefinition.applyAttributes(this);
        setHealth(wasFullHealth ? getMaxHealth() : Math.min(oldHealth, getMaxHealth()));
    }

    /// 将注册 profile 中的全部实体属性默认值写入属性实例。
    private void restoreRegisteredAttributes() {
        UUID obsoleteModifier = PortAttributeModifier.rl2uuid(Confluence.asResource("game_phase_modifier"));
        removeAttributeModifier(Attributes.MAX_HEALTH, obsoleteModifier);
        var defaults = registration.attributes();
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(defaults.getBaseValue(Attributes.MAX_HEALTH));
        AttributeInstance attack = getAttribute(Attributes.ATTACK_DAMAGE);
        attack.setBaseValue(defaults.getBaseValue(Attributes.ATTACK_DAMAGE));
        getAttribute(Attributes.ARMOR).setBaseValue(defaults.getBaseValue(Attributes.ARMOR));
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(defaults.getBaseValue(Attributes.MOVEMENT_SPEED));
        getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(defaults.getBaseValue(Attributes.FOLLOW_RANGE));
        getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(defaults.getBaseValue(Attributes.KNOCKBACK_RESISTANCE));
        applySkyblockModifier();
    }

    private void applySkyblockModifier() {
        AttributeInstance attack = getAttribute(Attributes.ATTACK_DAMAGE);
        // 天空之岛：城镇 NPC 攻击力 +50%（wiki 另有的攻速加成暂未建模）。
        attack.removeModifier(SKYBLOCK_ATTACK_MODIFIER);
        if (level() instanceof ServerLevel serverLevel && ModSecretSeeds.SKYBLOCK.match(serverLevel)) {
            attack.addPermanentModifier(new AttributeModifier(SKYBLOCK_ATTACK_MODIFIER, "Skyblock town attack", 0.5, AttributeModifier.Operation.MULTIPLY_BASE));
        }
    }

    /// 移除旧版 NPC 阶段属性修饰器；属性不存在时安全跳过。
    private void removeAttributeModifier(Attribute attribute, UUID id) {
        AttributeInstance instance = getAttribute(attribute);
        if (instance != null) instance.removeModifier(id);
    }

    private boolean isInteractionValid(Player player) {
        return isAlive() && player.isAlive() && !player.isRemoved()
                && (!(player instanceof ServerPlayer serverPlayer) || !serverPlayer.hasDisconnected())
                && player.level() == level() && player.distanceToSqr(this) <= 64.0D;
    }

    private boolean ownsServiceMenu(Player player) {
        return player.containerMenu instanceof NPCServiceMenu menu && menu.getNPC() == this;
    }

    private void bindServiceMenu(ServerPlayer player) {
        if (!ownsServiceMenu(player)) return;
        interactingPlayer = player;
        dialogExpiresAt = 0;
        stopForInteraction();
    }

    private boolean isTemporaryRescue() {
        return requiresRescue() && RescueEncounter.isUndergroundVisitor(getType());
    }
}
