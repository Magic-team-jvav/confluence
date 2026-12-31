package org.confluence.mod.common.data.spawner;

import PortLib.extensions.com.mojang.serialization.DataResult.PortDataResultExtension;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import it.unimi.dsi.fastutil.objects.*;
import net.minecraft.Util;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import org.confluence.lib.color.GlobalColors;
import org.confluence.lib.common.LibAttributes;
import org.confluence.lib.common.data.saved.IGlobalData;
import org.confluence.lib.util.LibCodecUtils;
import org.confluence.lib.util.LibDateUtils;
import org.confluence.lib.util.LibUtils;
import org.confluence.mod.Confluence;
import org.confluence.mod.api.event.npc.NPCRescuedEvent;
import org.confluence.mod.api.event.npc.TownResidentEvent;
import org.confluence.mod.common.ModCommonConfigs;
import org.confluence.mod.common.data.saved.HouseHandler;
import org.confluence.mod.common.data.saved.KillBoard;
import org.confluence.mod.common.entity.boss.Skeletron;
import org.confluence.mod.common.entity.npc.*;
import org.confluence.mod.common.entity.npc.OldManNPC.DungeonResident;
import org.confluence.mod.common.init.entity.BossEntities;
import org.confluence.mod.common.init.entity.NpcEntities;
import org.confluence.mod.util.ModUtils;
import org.confluence.mod.util.OverworldUtils;
import org.jetbrains.annotations.Nullable;
import org.mesdag.portlib.event.PortEventHandler;
import org.mesdag.portlib.wrapper.world.entity.ai.attributes.PortAttributeModifier;

import java.util.*;

/// 普通居民以玩家重生点所在区域为家，地牢老人按入口单独登记。
public enum NPCSpawner implements IGlobalData {
    INSTANCE;
    public static final int CURRENT_VERSION = 1;
    /// 城镇环境所需的附近 NPC 数量门槛。
    public static final int TOWN_NPC_THRESHOLD = 3;
    public static final Codec<Map<Region, Reference2BooleanMap<EntityType<?>>>> DECEASED_RESIDENTS_CODEC;
    public static final Codec<Set<EntityType<?>>> NPC_SPAWNED_CODEC;
    private static final Codec<Map<EntityType<?>, Either<UUID, Region>>> FIRST_ARRIVALS_CODEC;

    static {
        Codec<EntityType<?>> entityTypeCodec = BuiltInRegistries.ENTITY_TYPE.byNameCodec();
        DECEASED_RESIDENTS_CODEC = LibCodecUtils.notStringKeyMap(
                "region", Region.CODEC,
                "alive", LibCodecUtils.reference2BooleanMap(entityTypeCodec));
        NPC_SPAWNED_CODEC = entityTypeCodec.listOf().xmap(ReferenceOpenHashSet::new, ReferenceArrayList::new);
        FIRST_ARRIVALS_CODEC = Codec.unboundedMap(entityTypeCodec, Codec.either(UUIDUtil.CODEC, Region.CODEC));
    }

    private final ResidentRegistry residents = new ResidentRegistry();
    private final Set<UUID> removalNotified = new ObjectOpenHashSet<>();
    /// 老人按地牢入口独立保存，不能以城镇 region 或全世界的 NPC 类型判重。
    private final Map<GlobalPos, DungeonResident> dungeonResidents = new Object2ObjectOpenHashMap<>();
    /// 跨维度救援先保存玩家 UUID，回到主世界后改存首次入住区域。成功入住后删除。
    private final Map<EntityType<?>, Either<UUID, Region>> firstArrivals = new Reference2ObjectOpenHashMap<>();
    private Map<Region, Reference2BooleanMap<EntityType<?>>> deceasedResidents = new Object2ObjectOpenHashMap<>();
    /// 已解锁职业回归时无需再次满足首次到访条件。
    private boolean raidWon;
    private Set<EntityType<?>> npcSpawned = new ReferenceOpenHashSet<>();
    private boolean isAdvancedCombatTechniquesUsed = false; // 先进战斗技术
    private boolean isAdvancedCombatTechniquesVolumeTwoUsed = false; // 先进战斗技术：卷二
    private long lastHomelessArrivalDay = Long.MIN_VALUE;
    private boolean isPeddlersSatchelUsed = false; // 商贩背包

    public void trackNPC(BaseNPC npc) {
        if (npc.level().isClientSide || npc instanceof OldManNPC) return;
        if (npc.isDeadOrDying() || npc.deathTime > 0 || removalNotified.contains(npc.getUUID())) {
            return;
        }
        if (npc.isRemoved() && npc.getRemovalReason() != Entity.RemovalReason.UNLOADED_TO_CHUNK) {
            return;
        }
        residents.track(npc);
    }

    /// 只移除这一实体，不会清除同区域其他同类 NPC 的占用。
    public void forgetNPC(BaseNPC npc) {
        if (npc.level().isClientSide || npc instanceof OldManNPC) return;
        residents.remove(npc.getUUID());
        HouseHandler.INSTANCE.removeHouse(npc.level().dimension(), npc.getUUID());
    }

    public Iterable<EntityType<?>> getNpcSpawned() {
        return npcSpawned;
    }

    /// 按注册处声明的职业归属查询永久解锁，兼容存档中已有的性别变种记录。
    public boolean isNPCUnlocked(EntityType<?> type) {
        return npcSpawned.stream().anyMatch(spawned -> NpcEntities.isSameProfession(spawned, type));
    }

    /// 异地救援只登记首次入住资格。重复救援不能改写归属。
    public boolean unlockForRescuer(EntityType<? extends BaseNPC> type, UUID rescuer) {
        if (isNPCUnlocked(type) || isNpcAliveAnywhere(type)) return false;
        addSpawned(type);
        firstArrivals.put(NpcEntities.getProfession(type), Either.left(rescuer));
        return true;
    }

    public boolean isAnglerRescued() {
        return isNPCUnlocked(NpcEntities.ANGLER.get());
    }

    /// 已解锁的旧待救实例恢复正常状态，不迁移住所或重复发送抵达消息。
    public void normalizeRescueState(BaseNPC npc) {
        if (npc.level().isClientSide || !npc.isAlive() || !npc.requiresRescue() || !isNPCUnlocked(npc.getType()))
            return;
        npc.setRescued();
        trackNPC(npc);
    }

    /// 玩家首次救援才解锁并加入玩家所属区域；其他同族实例只更新自身救援状态。
    public void completeRescue(BaseNPC npc, ServerPlayer player) {
        if (npc.level().isClientSide || !npc.isAlive() || !npc.requiresRescue()) return;
        if (isNPCUnlocked(npc.getType())) {
            normalizeRescueState(npc);
            return;
        }
        npc.setRescued();
        addSpawned(npc.getType());
        BlockPos destination = getNpcSpawnPos(player);
        moveNPCToAnotherRegion(npc, npc.getRegion(), new Region(destination));
        npc.scheduleRescueRelocation(destination);
        for (ServerLevel level : player.server.getAllLevels()) {
            for (Entity entity : level.getAllEntities()) {
                if (entity instanceof BaseNPC other && NpcEntities.isSameProfession(other.getType(), npc.getType())) {
                    normalizeRescueState(other);
                }
            }
        }
        PortEventHandler.postEvent(new NPCRescuedEvent(player, npc, destination.immutable()));
        broadcastMessageToRegion(npc.level(), npc, Component.translatable("event.confluence.npc.arrived",
                npc.getType().getDescription(), npc.getName()).withColor(GlobalColors.NPC_ARRIVED.get()));
    }

    public void setAdvancedCombatTechniquesUsed(boolean used) {
        this.isAdvancedCombatTechniquesUsed = used;
    }

    public boolean isAdvancedCombatTechniquesUsed() {
        return isAdvancedCombatTechniquesUsed;
    }

    public void setAdvancedCombatTechniquesVolumeTwoUsed(boolean used) {
        this.isAdvancedCombatTechniquesVolumeTwoUsed = used;
    }

    public boolean isAdvancedCombatTechniquesVolumeTwoUsed() {
        return isAdvancedCombatTechniquesVolumeTwoUsed;
    }

    public void setPeddlersSatchelUsed(boolean used) {
        this.isPeddlersSatchelUsed = used;
    }

    public boolean isPeddlersSatchelUsed() {
        return isPeddlersSatchelUsed;
    }

    /// 返回指定区域内已获救的常驻职业，排除访客和城镇宠物。region 为 null 时汇总整个主世界。
    public Set<EntityType<?>> getResidentProfessions(@Nullable Region region) {
        return residents.professions(region, NpcEntities::isResident);
    }

    /// 派对女孩的到来按主世界总人口判定。同一职业只计一次，计入老人、旅商和城镇宠物，排除骷髅商人。
    public int getTownPopulation() {
        Set<EntityType<?>> population = residents.professions(null, NpcEntities::countsForTown);
        if (
                dungeonResidents.entrySet().stream().anyMatch(entry ->
                        entry.getKey().dimension() == OverworldUtils.dimension()
                                && entry.getValue().hasOldMan())
        ) {
            population.add(NpcEntities.OLD_MAN.get());
        }
        return population.size();
    }

    public boolean hasWonRaid() {
        return raidWon;
    }

    public @Nullable EntityType<?> getResidentType(UUID uuid) {
        return residents.type(uuid);
    }

    /// 按房屋所在维度和住户 UUID 查询已获救的常驻居民。区块可未加载，无有效记录时返回 null。
    public @Nullable EntityType<?> getTownResidentType(ResourceKey<Level> dimension, UUID uuid) {
        return residents.townResidentType(dimension, uuid);
    }

    /// 返回居民最后登记的维度和位置，未登记时返回 null。区块卸载后仍保留记录。
    public @Nullable GlobalPos getResidentLocation(UUID uuid) {
        return residents.location(uuid);
    }

    /// 按玩家当前位置所在的区域筛选可分房的居民和城镇宠物，每个职业对应一个实体 UUID。
    public Map<EntityType<?>, UUID> getHousingCandidates(ServerPlayer player) {
        return residents.housingCandidates(player);
    }

    /// 同一职业在不同区域可分别入住，区块卸载不释放名额。
    public boolean hasNPCAlive(Region region, EntityType<?> entityType) {
        return residents.contains(OverworldUtils.dimension(), region, entityType);
    }

    /// @param npc 正在加载的地下待救实体
    /// @return 同职业已获救或已有其他实例占用时返回 true
    public boolean isSupersededRescue(BaseNPC npc) {
        return isNPCUnlocked(npc.getType()) || residents.type(npc.getUUID()) == null && isNpcAliveAnywhere(npc.getType());
    }

    public boolean isNpcAliveAnywhere(EntityType<?> entityType) {
        return residents.containsAnywhere(entityType);
    }

    public boolean canMoveIn(BaseNPC npc, Region region) {
        return region.equals(npc.getRegion()) || !residents.contains(npc.level().dimension(), region, npc.getType());
    }

    public static boolean isNpcNearby(Level level, BlockPos pos, EntityType<?> entityType, double radius) {
        AABB area = new AABB(pos).inflate(radius);
        for (BaseNPC npc : level.getEntitiesOfClass(BaseNPC.class, area)) {
            if (npc.isAlive() && NpcEntities.isSameProfession(npc.getType(), entityType))
                return true;
        }
        return false;
    }

    public boolean isNpcAlreadyPresent(ServerLevel level, BlockPos pos, EntityType<?> entityType) {
        return residents.contains(level.dimension(), new Region(pos), entityType);
    }

    /// 城镇判定使用附近的实际人口，不使用整个区域的在册职业数。
    public boolean isTown(int nearbyResidents) {
        return nearbyResidents >= TOWN_NPC_THRESHOLD;
    }

    /// 请柬允许已故居民回归。白天立即在使用地点附近尝试安置一名已解锁的居民。
    public void inviteResidents(ServerLevel level, BlockPos pos) {
        Region region = new Region(pos);
        deceasedResidents.remove(region);
        if (LibDateUtils.isDay(level)) tryCandidates(level, pos, region, returningResidents());
    }

    /// 临时访客不参与日后的城镇居民补充。
    public void addSpawned(EntityType<?> entityType) {
        if (!NpcEntities.isVisitor(entityType)) npcSpawned.add(entityType);
    }

    public void moveNPCToAnotherRegion(BaseNPC living, Region from, Region to) {
        if (!from.equals(to)) living.setRegion(to);
        trackNPC(living);
        applyBenedictions(living);
    }

    public void onNPCAdded(BaseNPC living) {
        onNPCAdded(living, false);
    }

    public void applyBenedictions(BaseNPC living) {
        if (isAdvancedCombatTechniquesUsed()) {
            applyAdvancedCombatTechniques(living, Confluence.asResource("advanced_combat_techniques"));
        }
        if (isAdvancedCombatTechniquesVolumeTwoUsed()) {
            applyAdvancedCombatTechniques(living, Confluence.asResource("advanced_combat_techniques_volume_two"));
        }
    }

    /// [考据](https://terraria.wiki.gg/zh/wiki/%E7%8A%B6%E6%80%81%E8%AE%AF%E6%81%AF#NPC)
    /// - 当 NPC 死亡时，会显示讯息“<NPC的类型><NPC的名字>被杀死了……”。
    ///   - 渔夫、公主、或城镇宠物死亡时，会改为显示讯息“<渔夫/宠物/公主的名字>已离开！”。
    ///   - 两种情况下，都会使用 #ff1919 颜色。
    public void onNPCRemoved(BaseNPC living) {
        if (!removalNotified.add(living.getUUID())) return;
        if (living instanceof OldManNPC oldMan) {
            dungeonEntityRemoved(oldMan);
            return;
        }
        if (!living.isAlive() && !living.requiresRescue()) {
            deceasedResidents.computeIfAbsent(living.getRegion(), ignored -> new Reference2BooleanOpenHashMap<>())
                    .put(living.getType(), true);
        }
        forgetNPC(living);
        if (!living.requiresRescue())
            PortEventHandler.postEvent(new TownResidentEvent.Departed(living));
        if (living.shouldInteract() || living.getType() == NpcEntities.SKELETON_MERCHANT.get())
            return;
        if ((living.isAlive() ? ModCommonConfigs.BROADCAST_NPC_MSG.get() : ModCommonConfigs.BROADCAST_NPC_DEATH_MSG.get())
                && living.getType() != NpcEntities.OLD_MAN.get()) {
            MutableComponent message;
            if (living.isAlive()) {
                if (living instanceof TravelingMerchantNPC) {
                    message = Component.translatable("event.confluence.traveling_merchant.departed", living.getName());
                } else if (living.hasCustomName()) {
                    message = Component.translatable("event.confluence.npc.departed", living.getType().getDescription(), living.getName());
                } else {
                    message = Component.translatable("event.confluence.npc.departed.unnamed", living.getType().getDescription());
                }
                message.withColor(GlobalColors.NPC_ARRIVED.get());
            } else if (living.isTownPet() || living.getType() == NpcEntities.PRINCESS.get()) {
                message = Component.translatable("event.confluence.npc.left", living.getName()).withColor(GlobalColors.NPC_SLAIN.get());
            } else if (living instanceof AnglerNPC angler) {
                if (!angler.isWakeUp()) return; // 渔夫未唤醒时死亡不广播
                message = Component.translatable("event.confluence.npc.left", living.getName()).withColor(GlobalColors.NPC_SLAIN.get());
            } else if (!living.hasCustomName()) {
                message = Component.translatable("event.confluence.npc.slain.unnamed", living.getType().getDescription()).withColor(GlobalColors.NPC_SLAIN.get());
            } else {
                message = Component.translatable("event.confluence.npc.slain", living.getType().getDescription(), living.getName()).withColor(GlobalColors.NPC_SLAIN.get());
            }
            broadcastMessageToRegion(living.level(), living, message);
        }
    }

    @Override
    public void decode(CompoundTag tag) {
        firstArrivals.clear();
        if (tag.contains("FirstArrivals")) {
            FIRST_ARRIVALS_CODEC.parse(NbtOps.INSTANCE, tag.get("FirstArrivals")).result().ifPresent(firstArrivals::putAll);
        }
        lastHomelessArrivalDay = tag.contains("HomelessArrivalDay") ? tag.getLong("HomelessArrivalDay") : Long.MIN_VALUE;
        residents.decode(tag);
        deceasedResidents.clear();
        removalNotified.clear();
        dungeonResidents.clear();
        for (Tag element : tag.getList("DungeonResidents", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) element;
            GlobalPos.CODEC.parse(NbtOps.INSTANCE, entry.get("Entrance")).result().ifPresent(entrance -> {
                DungeonResident resident = new DungeonResident();
                resident.read(entry);
                dungeonResidents.put(entrance, resident);
            });
        }
        if (tag.contains("DeceasedResidents"))
            PortDataResultExtension.ifSuccess(DECEASED_RESIDENTS_CODEC.parse(NbtOps.INSTANCE, tag.get("DeceasedResidents")), result -> this.deceasedResidents = new Object2ObjectOpenHashMap<>(result));
        raidWon = tag.getBoolean("RaidWon");
        PortDataResultExtension.ifSuccess(NPC_SPAWNED_CODEC.parse(NbtOps.INSTANCE, tag.get("NpcSpawned")), result -> this.npcSpawned = new ReferenceOpenHashSet<>(result));
        this.isAdvancedCombatTechniquesUsed = tag.getBoolean("AdvancedCombatTechniquesUsed");
        this.isAdvancedCombatTechniquesVolumeTwoUsed = tag.getBoolean("AdvancedCombatTechniquesVolumeTwoUsed");
        this.isPeddlersSatchelUsed = tag.getBoolean("PeddlersSatchelUsed");
    }

    @Override
    public void encode(CompoundTag tag) {
        FIRST_ARRIVALS_CODEC.encodeStart(NbtOps.INSTANCE, firstArrivals).result().ifPresent(nbt -> tag.put("FirstArrivals", nbt));
        tag.putLong("HomelessArrivalDay", lastHomelessArrivalDay);
        residents.encode(tag);
        ListTag dungeons = new ListTag();
        dungeonResidents.forEach((entrance, resident) -> {
            CompoundTag entry = new CompoundTag();
            GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE, entrance).result().ifPresent(value -> entry.put("Entrance", value));
            resident.write(entry);
            dungeons.add(entry);
        });
        tag.put("DungeonResidents", dungeons);
        tag.putInt("Version", CURRENT_VERSION);
        // 旧的职业标记没有居民 UUID，不能据此判断死亡或搬迁。
        tag.remove("NpcAlive");
        PortDataResultExtension.ifSuccess(DECEASED_RESIDENTS_CODEC.encodeStart(NbtOps.INSTANCE, deceasedResidents), nbt -> tag.put("DeceasedResidents", nbt));
        tag.putBoolean("RaidWon", raidWon);
        PortDataResultExtension.ifSuccess(NPC_SPAWNED_CODEC.encodeStart(NbtOps.INSTANCE, npcSpawned), nbt -> tag.put("NpcSpawned", nbt));
        tag.putBoolean("AdvancedCombatTechniquesUsed", isAdvancedCombatTechniquesUsed);
        tag.putBoolean("AdvancedCombatTechniquesVolumeTwoUsed", isAdvancedCombatTechniquesVolumeTwoUsed);
        tag.putBoolean("PeddlersSatchelUsed", isPeddlersSatchelUsed);
    }

    @Override
    public String serializeKey() {
        return "confluence:npc_spawner";
    }

    @Override
    public void clear() {
        residents.clear();
        deceasedResidents.clear();
        removalNotified.clear();
        dungeonResidents.clear();
        raidWon = false;
        npcSpawned.clear();
        firstArrivals.clear();
        lastHomelessArrivalDay = Long.MIN_VALUE;
        this.isAdvancedCombatTechniquesUsed = false;
        this.isAdvancedCombatTechniquesVolumeTwoUsed = false;
        this.isPeddlersSatchelUsed = false;
    }

    /// 醉酒世界的初始居民是派对女孩。
    public void trySpawnGuide(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        if (level.dimension() != OverworldUtils.dimension()) return;
        BlockPos pos = getNpcSpawnPos(player);
        var type = GuideNPC.initialResident(level);
        if (!hasNPCAlive(new Region(pos), type)) spawnAtPos(level, pos, type);
    }

    public void checkNpcRespawn(ServerLevel level) {
        if (!raidWon)
            raidWon = level.getServer().getPlayerList().getPlayers().stream().anyMatch(player -> player.getStats().getValue(Stats.CUSTOM.get(Stats.RAID_WIN)) > 0);
        if (ModUtils.shouldDenyNatureSpawn()) return;
        Set<Region> processedRegions = new ObjectOpenHashSet<>();
        List<ServerPlayer> players = level.players();
        int start = players.isEmpty() ? 0 : (int) ((level.getGameTime() / ModCommonConfigs.NPC_SPAWN_INTERVAL.get()) % players.size());
        for (int index = 0; index < players.size(); index++) {
            ServerPlayer player = players.get((start + index) % players.size());
            if (player.isSpectator()) continue;
            SkeletonMerchantNPC.trySpawnNearby(player);
            if (!LibDateUtils.isDay(LibDateUtils.getDayTime(level))) continue;
            BlockPos pos = getNpcSpawnPos(player);
            Region region = new Region(pos);
            if (processedRegions.contains(region)) continue;
            // 只有成功生成才占用本轮名额，不能挡住同区域其他玩家的资格检查。
            if (trySpawnForPlayer(player, pos, region)) processedRegions.add(region);
        }
    }

    /// 只检查玩家附近已加载的地牢；初次发现昼夜均可，死亡或召唤后等下一个白天。
    public void tickDungeonResidents(ServerLevel level) {
        if (level.getGameTime() % 40 != 0 || !ModCommonConfigs.DO_NPC_SPAWNING.get()
                || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)
                || KillBoard.INSTANCE.isDefeated(BossEntities.SKELETRON.get())) return;
        OldManNPC.visitEntrances(level, pos -> dungeonResidents.computeIfAbsent(pos, key -> new DungeonResident()));
        dungeonResidents.forEach((entrance, resident) -> resident.trySpawn(level, entrance));
    }

    public void oldManSummoned(OldManNPC oldMan, Skeletron boss) {
        GlobalPos entrance = oldMan.getDungeonEntrance();
        if (entrance == null) return;
        dungeonResidents.computeIfAbsent(entrance, key -> new DungeonResident()).summoned(boss, oldMan.level().getDayTime());
    }

    /// 区块卸载不调用；真正移除后只更新对应入口，不影响其他地牢。
    public void dungeonEntityRemoved(Entity entity) {
        for (DungeonResident resident : dungeonResidents.values()) resident.removed(entity);
    }

    public boolean spawnAtPos(ServerLevel level, BlockPos pos, EntityType<?> entityType) {
        if (!canAutomaticallyReturn(new Region(pos), entityType)) return false;
        if (!NpcEntities.allowsArrival(entityType)) return false;
        EntityType<?> profession = NpcEntities.getProfession(entityType);
        var destination = firstArrivals.get(profession);
        if (destination != null && (level.dimension() != OverworldUtils.dimension()
                || destination.right().filter(region -> region.isOnRegion(pos)).isEmpty()))
            return false;
        if (isNpcAlreadyPresent(level, pos, entityType)) return false;
        if (!(entityType.create(level) instanceof BaseNPC npc)) return false;
        // 普通城镇刷新使用醒姿尺寸定位，不能在加入世界后才改变碰撞箱。
        if (npc instanceof AnglerNPC angler) angler.setWakeUp(true);
        Optional<HouseArrival> arrival = NpcEntities.isVisitor(entityType) ? Optional.empty() : HouseArrival.find(level, pos, npc);
        Optional<BlockPos> safePos = arrival.map(HouseArrival::position);
        boolean starter = entityType == NpcEntities.GUIDE.get() || entityType == GuideNPC.initialResident(level);
        if (!starter && arrival.isEmpty() && NpcEntities.requiresVacantHouse(entityType)) {
            return false;
        }
        long elapsedSinceDawn = Math.floorMod(level.getDayTime() - LibDateUtils._04$30, 24000L);
        long day = level.getDayTime() - elapsedSinceDawn;
        boolean temporary = arrival.isEmpty() && !starter && !NpcEntities.isVisitor(entityType) && !npc.isTownPet()
                && LibDateUtils.isDay(level) && level.getGameRules().getBoolean(GameRules.RULE_DAYLIGHT)
                && day != lastHomelessArrivalDay;
        if (safePos.isEmpty() && (NpcEntities.isVisitor(entityType) || starter || temporary)) {
            safePos = findSafeSpawnLocation(level, pos, npc);
        }
        if (safePos.isEmpty()) return false;
        npc.setPos(safePos.get().getBottomCenter());
        if (!level.noCollision(npc)) return false;
        if (!level.addFreshEntity(npc)) return false;
        if (temporary) {
            lastHomelessArrivalDay = day;
            npc.setHomelessDeparture(day + Math.floorMod(LibDateUtils._19$30 - LibDateUtils._04$30, 24000));
        }
        arrival.ifPresent(value -> value.assignTo(npc));
        firstArrivals.remove(profession);
        onNPCAdded(npc, temporary);
        return true;
    }

    /// 保留旧 API 的非空返回约定；自动生成使用 findSafeSpawnLocation，失败时不生成。
    public static BlockPos adjustSpawnLocation(ServerLevel level, BlockPos pos, BaseNPC npc) {
        return findSafeSpawnLocation(level, pos, npc).orElse(pos);
    }

    public static Optional<BlockPos> findSafeSpawnLocation(ServerLevel level, BlockPos origin, BaseNPC npc) {
        Region region = new Region(origin);
        // 普通城镇 NPC 只找地表。地下重生点只提供水平坐标，不在地下寻找空腔。
        for (int radius = 0; radius <= 16; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.abs(dx) != radius && Math.abs(dz) != radius) continue;
                    BlockPos column = origin.offset(dx, 0, dz);
                    if (!region.isOnRegion(column) || !LibUtils.hasChunkAt(level, column)) continue;
                    BlockPos candidate = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
                    if (npc.canLiveAt(candidate) && isSafeSpawnLocation(level, candidate, npc))
                        return Optional.of(candidate);
                }
            }
        }
        return Optional.empty();
    }

    public static BlockPos getNpcSpawnPos(ServerPlayer player) {
        return player.getRespawnPosition() == null || player.getRespawnDimension() != player.serverLevel().dimension() ? player.serverLevel().getSharedSpawnPos() : player.getRespawnPosition();
    }

    public static Region getNpcSpawnRegion(ServerPlayer player) {
        return new Region(getNpcSpawnPos(player));
    }

    public static void broadcastMessageToRegion(Level level, BaseNPC npc, Component message) {
        if (level.isClientSide || !(npc.isAlive() ? ModCommonConfigs.BROADCAST_NPC_MSG.get() : ModCommonConfigs.BROADCAST_NPC_DEATH_MSG.get()))
            return;
        Region region = npc.getRegion();
        for (Player player : level.players()) {
            if (region.isOnRegion(player.chunkPosition()) || npc.distanceToSqr(player) < 96 * 96) {
                player.sendSystemMessage(message);
            }
        }
    }

    /// 调用前需检查是否已使用过先进战斗技术
    public static void applyAdvancedCombatTechniques(BaseNPC living, ResourceLocation id) {
        float oldHealth = living.getHealth();
        float oldMaxHealth = living.getMaxHealth();
        boolean wasFullHealth = Math.abs(oldHealth - oldMaxHealth) < 0.001F;
        UUID uuid = PortAttributeModifier.rl2uuid(id);
        AttributeInstance maxHealth = living.getAttribute(Attributes.MAX_HEALTH);
        if (maxHealth != null) {
            maxHealth.addOrReplacePermanentModifier(new AttributeModifier(uuid, id.getPath(), 250, AttributeModifier.Operation.ADDITION));
        }
        AttributeInstance armor = living.getAttribute(Attributes.ARMOR);
        if (armor != null) {
            armor.addOrReplacePermanentModifier(new AttributeModifier(uuid, id.getPath(), 8, AttributeModifier.Operation.ADDITION));
        }
        AttributeInstance attackDamage = living.getAttribute(LibAttributes.getAttackDamage());
        if (attackDamage != null) {
            attackDamage.removeModifier(uuid); // 清理旧存档中由书卷直接施加的伤害加成。
        }
        living.setHealth(wasFullHealth ? living.getMaxHealth() : Math.min(oldHealth, living.getMaxHealth()));
    }

    public static void respawnNPC(ServerLevel level) {
        if (!INSTANCE.firstArrivals.isEmpty() && level.dimension() == OverworldUtils.dimension()) {
            INSTANCE.firstArrivals.replaceAll((type, destination) -> {
                UUID rescuer = destination.left().orElse(null);
                if (rescuer != null && level.getEntity(rescuer) instanceof ServerPlayer player) {
                    return Either.right(getNpcSpawnRegion(player));
                }
                return destination;
            });
        }
        long time = level.getGameTime();
        boolean rescue = time % (30 * 20) == 0;
        boolean town = time % ModCommonConfigs.NPC_SPAWN_INTERVAL.get() == 0;
        if ((!rescue && !town) || !ModCommonConfigs.DO_NPC_SPAWNING.get()
                || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) return;
        if (rescue && !ModUtils.shouldDenyNatureSpawn()) {
            for (ServerPlayer player : level.players()) {
                if (player.isAlive() && !player.isSpectator() && RescueEncounter.isUndergroundVisitorArea(player))
                    RescueEncounter.trySpawn(player);
            }
        }
        if (town) INSTANCE.checkNpcRespawn(level);
    }

    public static boolean isSafeSpawnLocation(ServerLevel level, BlockPos pos, BaseNPC npc) {
        AABB bounds = npc.getDimensions(Pose.STANDING).makeBoundingBox(pos.getBottomCenter());
        BlockPos min = BlockPos.containing(bounds.minX, bounds.minY - 1, bounds.minZ);
        BlockPos max = BlockPos.containing(bounds.maxX, bounds.maxY, bounds.maxZ);
        if (min.getY() < level.getMinBuildHeight() || max.getY() >= level.getMaxBuildHeight()
                || !level.getWorldBorder().isWithinBounds(bounds)
                || !LibUtils.hasChunksAt(level, min, max)) return false;
        var floor = level.getBlockState(pos.below());
        if (!floor.isFaceSturdy(level, pos.below(), Direction.UP) || floor.is(BlockTags.LEAVES) || floor.is(BlockTags.LOGS))
            return false;
        for (BlockPos check : BlockPos.betweenClosed(min, max)) {
            var state = level.getBlockState(check);
            if (!state.getFluidState().isEmpty()) return false;
        }
        return level.noCollision(npc, bounds);
    }

    private void onNPCAdded(BaseNPC living, boolean homelessArrival) {
        if (!living.getHouse().isValid()) living.setRegion(new Region(living.chunkPosition()));
        removalNotified.remove(living.getUUID());
        trackNPC(living);
        applyBenedictions(living);
        if (living.requiresRescue()) return;
        addSpawned(living.getType());
        PortEventHandler.postEvent(new TownResidentEvent.Arrived(living, homelessArrival));
        String key = homelessArrival ? "event.confluence.npc.homeless_arrived." + living.getRandom().nextInt(6) : "event.confluence.npc.arrived";
        broadcastMessageToRegion(living.level(), living, Component.translatable(key, living.getType().getDescription(), living.getName()).withColor(GlobalColors.NPC_ARRIVED.get()));
    }

    private boolean trySpawnForPlayer(ServerPlayer player, BlockPos pos, Region region) {
        return TravelingMerchantNPC.tryVisit(player, pos, region)
                || MechanicNPC.trySpawnRescue(player)
                || trySpawnResident(player, pos, region)
                || AnglerNPC.trySpawnRescue(player)
                || TownSlimeNPC.tryMoveIn(player.serverLevel(), pos, region);
    }

    /// 每天只有一个无房名额，首次到访的居民和已解锁的居民一起抽签。
    private boolean trySpawnResident(ServerPlayer player, BlockPos pos, Region region) {
        Set<EntityType<?>> candidates = returningResidents();
        NpcEntities.collectResidents(player, region, candidates);
        return tryCandidates(player.serverLevel(), pos, region, candidates);
    }

    private Set<EntityType<?>> returningResidents() {
        Set<EntityType<?>> candidates = new ReferenceOpenHashSet<>();
        for (EntityType<?> type : npcSpawned) {
            if (NpcEntities.isResident(type)) candidates.add(NpcEntities.getProfession(type));
        }
        return candidates;
    }

    private boolean tryCandidates(ServerLevel level, BlockPos pos, Region region, Set<EntityType<?>> candidates) {
        candidates.removeIf(type -> hasNPCAlive(region, type));
        ObjectArrayList<EntityType<?>> order = new ObjectArrayList<>(candidates);
        Util.shuffle(order, level.getRandom());
        for (EntityType<?> type : order) {
            if (spawnAtPos(level, pos, type)) return true;
        }
        return false;
    }

    private boolean canAutomaticallyReturn(Region region, EntityType<?> type) {
        if (ModCommonConfigs.NPC_AUTO_RESPAWN.get() || type == NpcEntities.TRAVELING_MERCHANT.get()
                || type == NpcEntities.SKELETON_MERCHANT.get()) return true;
        Reference2BooleanMap<EntityType<?>> deceased = deceasedResidents.get(region);
        return deceased == null || deceased.reference2BooleanEntrySet().stream()
                .noneMatch(entry -> entry.getBooleanValue() && NpcEntities.isSameProfession(entry.getKey(), type));
    }

    public record Region(int x, int z) {
        public static final int SIZE_IN_CHUNKS = 16;
        public static final Region ZERO = new NPCSpawner.Region(BlockPos.ZERO);
        public static final Codec<Region> CODEC = Codec.LONG.xmap(Region::new, Region::toLong);

        public Region(BlockPos pos) {
            this(convertChunk2Region(SectionPos.blockToSectionCoord(pos.getX())), convertChunk2Region(SectionPos.blockToSectionCoord(pos.getZ())));
        }

        public Region(long packed) {
            this(convertChunk2Region(ChunkPos.getX(packed)), convertChunk2Region(ChunkPos.getZ(packed)));
        }

        public Region(ChunkPos pos) {
            this(convertChunk2Region(pos.x), convertChunk2Region(pos.z));
        }

        public boolean isOnRegion(BlockPos pos) {
            return isOnRegion(SectionPos.blockToSectionCoord(pos.getX()), SectionPos.blockToSectionCoord(pos.getZ()));
        }

        public boolean isOnRegion(ChunkPos pos) {
            return isOnRegion(pos.x, pos.z);
        }

        public boolean isOnRegion(int chunkX, int chunkZ) {
            return chunkX >= x && chunkX < x + SIZE_IN_CHUNKS && chunkZ >= z && chunkZ < z + SIZE_IN_CHUNKS;
        }

        public static int convertChunk2Region(int c) {
            return ((c + 8) >> 4 << 4) - 8;
        }

        public static long convertChunk2Region(int cx, int cz) {
            return ChunkPos.asLong(convertChunk2Region(cx), convertChunk2Region(cz));
        }

        public static long convertChunk2Region(long packed) {
            return convertChunk2Region(ChunkPos.getX(packed), ChunkPos.getZ(packed));
        }

        public static long convertChunk2Region(ChunkPos pos) {
            return convertChunk2Region(pos.x, pos.z);
        }

        public long toLong() {
            return ChunkPos.asLong(x, z);
        }

        @Override
        public boolean equals(Object o) {
            if (o == this) return true;
            return o instanceof Region that && that.x == x && that.z == z;
        }

        @Override
        public int hashCode() {
            return ChunkPos.hash(x, z);
        }

        @Override
        public String toString() {
            return "Region(x=[" + x + ", " + (x + 15) + "], z=[" + z + ", " + (z + 15) + "])";
        }
    }
}
