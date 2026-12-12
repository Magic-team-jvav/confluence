package org.confluence.mod.common.data.spawner;

import PortLib.extensions.com.mojang.serialization.DataResult.PortDataResultExtension;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import it.unimi.dsi.fastutil.objects.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.Tags;
import org.confluence.lib.color.GlobalColors;
import org.confluence.lib.common.LibAttributes;
import org.confluence.lib.common.data.saved.IGlobalData;
import org.confluence.lib.common.worldgen.structure.SimpleTemplatePiece;
import org.confluence.lib.util.LibCodecUtils;
import org.confluence.lib.util.LibDateUtils;
import org.confluence.lib.util.LibUtils;
import org.confluence.mod.Confluence;
import org.confluence.mod.api.event.npc.NPCRescuedEvent;
import org.confluence.mod.api.event.npc.TownResidentEvent;
import org.confluence.mod.common.ModCommonConfigs;
import org.confluence.mod.common.attachment.ExtraInventory;
import org.confluence.mod.common.data.saved.Bestiary;
import org.confluence.mod.common.data.saved.HouseHandler;
import org.confluence.mod.common.data.saved.KillBoard;
import org.confluence.mod.common.entity.boss.Skeletron;
import org.confluence.mod.common.entity.npc.AnglerNPC;
import org.confluence.mod.common.entity.npc.BaseNPC;
import org.confluence.mod.common.entity.npc.OldManNPC;
import org.confluence.mod.common.entity.npc.TravelingMerchantNPC;
import org.confluence.mod.common.gameevent.GameEventSystem;
import org.confluence.mod.common.gameevent.GoblinArmyGameEvent;
import org.confluence.mod.common.gameevent.PartyGameEvent;
import org.confluence.mod.common.gameevent.SolarEclipseGameEvent;
import org.confluence.mod.common.init.ModSecretSeeds;
import org.confluence.mod.common.init.ModTags;
import org.confluence.mod.common.init.entity.BossEntities;
import org.confluence.mod.common.init.entity.DevelopmentSpawnPolicy;
import org.confluence.mod.common.init.entity.NpcEntities;
import org.confluence.mod.common.item.common.CoinItem;
import org.confluence.mod.common.worldgen.structure.DungeonStructure;
import org.confluence.mod.util.ModUtils;
import org.confluence.mod.util.OverworldUtils;
import org.confluence.mod.util.PlayerUtils;
import org.mesdag.portlib.event.PortEventHandler;
import org.mesdag.portlib.wrapper.world.entity.ai.attributes.PortAttributeModifier;

import java.util.*;
import java.util.function.Predicate;

/// 注：NPC默认生成在对应玩家出生点
public enum NPCSpawner implements IGlobalData {
    INSTANCE;
    public static final int CURRENT_VERSION = 1;
    /// NPC「已存在」判定半径（方块）。玩家活动区跨 region 时，同一个 NPC 会在相邻 region 被
    /// 重复生成；除了 region 标记之外再按附近真实实体做一次兜底检查。
    public static final int NPC_PRESENCE_CHECK_RADIUS = 128;
    /// 城镇环境所需的附近 NPC 数量门槛。
    public static final int TOWN_NPC_THRESHOLD = 3;
    public static final Codec<Map<Region, Reference2BooleanMap<EntityType<?>>>> NPC_ALIVE_CODEC;
    public static final Codec<Set<EntityType<?>>> NPC_SPAWNED_CODEC;

    static {
        Codec<EntityType<?>> entityTypeCodec = BuiltInRegistries.ENTITY_TYPE.byNameCodec();
        NPC_ALIVE_CODEC = LibCodecUtils.notStringKeyMap(
                "region", Region.CODEC,
                "alive", LibCodecUtils.reference2BooleanMap(entityTypeCodec));
        NPC_SPAWNED_CODEC = entityTypeCodec.listOf().xmap(ReferenceOpenHashSet::new, ReferenceArrayList::new);
    }

    private Map<Region, Reference2BooleanMap<EntityType<?>>> npcAlive = new Object2ObjectOpenHashMap<>();
    private Map<Region, Reference2BooleanMap<EntityType<?>>> deceasedResidents = new Object2ObjectOpenHashMap<>();
    /// UUID 记录保留卸载实体；旧区域表继续作为可修改的兼容接口与旧存档保守占用。
    private final Map<UUID, ResidentRecord> residents = new HashMap<>();
    private final Set<UUID> removalNotified = new HashSet<>();

    private record ResidentRecord(EntityType<?> type, Region region, GlobalPos location,
                                  boolean rescued) {}

    public void trackNPC(BaseNPC npc) {
        if (npc.level().isClientSide || npc instanceof OldManNPC || !npc.isAlive() || npc.deathTime > 0
                || removalNotified.contains(npc.getUUID())) return;
        ResidentRecord next = new ResidentRecord(npc.getType(), npc.getRegion(),
                GlobalPos.of(npc.level().dimension(), npc.blockPosition()),
                !npc.requiresRescue());
        ResidentRecord previous = residents.put(npc.getUUID(), next);
        if (previous != null && (!previous.region.equals(next.region) || previous.type != next.type
                || previous.location.dimension() != next.location.dimension()))
            refreshResidentPresence(previous);
        if (next.location.dimension() == OverworldUtils.dimension())
            getRegionAliveDetails(next.region).put(next.type, true);
    }

    /// 只移除这一实体，不会清除同区域其他同类 NPC 的占用。
    public void forgetNPC(BaseNPC npc) {
        if (npc.level().isClientSide || npc instanceof OldManNPC) return;
        ResidentRecord previous = residents.remove(npc.getUUID());
        if (previous != null) refreshResidentPresence(previous);
        else refreshResidentPresence(new ResidentRecord(npc.getType(), npc.getRegion(),
                GlobalPos.of(npc.level().dimension(), npc.blockPosition()), false));
    }

    private void refreshResidentPresence(ResidentRecord previous) {
        if (previous.location.dimension() != OverworldUtils.dimension()) return;
        boolean occupied = residents.values().stream().anyMatch(record -> record.type == previous.type
                && record.region.equals(previous.region) && record.location.dimension() == previous.location.dimension());
        getRegionAliveDetails(previous.region).put(previous.type, occupied);
    }

    /// 老人按地牢入口独立保存，不能以城镇 region 或全世界的 NPC 类型判重。
    private final Map<GlobalPos, DungeonResident> dungeonResidents = new Object2ObjectOpenHashMap<>();
    /// 生成过的NPC，可用于NPC复活而无需再次满足条件
    private Set<EntityType<?>> npcSpawned = new ReferenceOpenHashSet<>();
    private boolean isAdvancedCombatTechniquesUsed = false; // 先进战斗技术
    private boolean isAdvancedCombatTechniquesVolumeTwoUsed = false; // 先进战斗技术：卷二
    private long lastHomelessArrivalDay = Long.MIN_VALUE;
    private boolean isPeddlersSatchelUsed = false; // 商贩背包

    public Iterable<EntityType<?>> getNpcSpawned() {
        return npcSpawned;
    }

    /// 按注册处声明的职业归属查询永久解锁，兼容存档中已有的性别变种记录。
    public boolean isNPCUnlocked(EntityType<?> type) {
        return npcSpawned.stream().anyMatch(spawned -> NpcEntities.isSameProfession(spawned, type));
    }

    /// 保留渔夫救援查询入口，实际进度由统一解锁判断提供。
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

    public int getAliveNpcCount(Region region, Predicate<EntityType<?>> filter) {
        return getAliveNpcCount(region, filter, false);
    }

    private int getAliveNpcCount(Region region, Predicate<EntityType<?>> filter, boolean includePets) {
        Reference2BooleanMap<EntityType<?>> map = npcAlive.get(region);
        if (map == null) return 0;
        int count = 0;
        Set<EntityType<?>> professions = new ReferenceOpenHashSet<>();
        for (Reference2BooleanMap.Entry<EntityType<?>> entry : map.reference2BooleanEntrySet()) {
            if (entry.getBooleanValue() &&
                    entry.getKey() != NpcEntities.SKELETON_MERCHANT.get() &&
                    (includePets || NpcEntities.TOWN_SLIMES.stream().noneMatch(type -> type.get() == entry.getKey())) &&
                    filter.test(entry.getKey()) && professions.add(NpcEntities.getProfession(entry.getKey()))
            ) {
                count++;
            }
        }
        return count;
    }

    public Reference2BooleanMap<EntityType<?>> getRegionAliveDetails(Region region) {
        return npcAlive.computeIfAbsent(region, region1 -> new Reference2BooleanOpenHashMap<>());
    }

    public EntityType<?> getResidentType(UUID uuid) {
        ResidentRecord resident = residents.get(uuid);
        return resident == null ? null : resident.type();
    }

    public boolean hasNPCAlive(Region region, EntityType<?> entityType) {
        Reference2BooleanMap<EntityType<?>> map = npcAlive.get(region);
        if (map == null) return false;
        return map.reference2BooleanEntrySet().stream().anyMatch(entry -> entry.getBooleanValue()
                && NpcEntities.isSameProfession(entry.getKey(), entityType));
    }

    /// 任意 region 的存活标记。
    ///
    /// 保留全局查询接口；普通城镇生成不使用它限制其他区域的同类 NPC。
    public boolean isNpcAliveAnywhere(EntityType<?> entityType) {
        return npcAlive.keySet().stream().anyMatch(region -> hasNPCAlive(region, entityType));
    }

    /// 附近是否已经存在该类型的真实实体。
    ///
    /// `npcAlive` 是持久化的布尔表，可能因实体卸载 / 死亡未走 {@link #onNPCRemoved} 而失真，
    /// 所以唯一性判定要拿真实实体兜底一次。
    public static boolean isNpcNearby(Level level, BlockPos pos, EntityType<?> entityType, double radius) {
        AABB area = new AABB(pos).inflate(radius);
        for (BaseNPC npc : level.getEntitiesOfClass(BaseNPC.class, area)) {
            if (npc.isAlive() && NpcEntities.isSameProfession(npc.getType(), entityType))
                return true;
        }
        return false;
    }

    /// 按所属区域防重复，并用已加载实体兜底；不同区域允许存在同类 NPC。
    public boolean isNpcAlreadyPresent(ServerLevel level, BlockPos pos, EntityType<?> entityType) {
        Region region = new Region(pos);
        if (hasNPCAlive(region, entityType)) return true;
        for (Entity entity : level.getAllEntities()) {
            if (entity instanceof BaseNPC npc && npc.isAlive() && NpcEntities.isSameProfession(npc.getType(), entityType)
                    && region.equals(npc.getRegion())) return true;
        }
        return false;
    }

    /// 城镇门槛以附近实际人口判断，不使用整片区域的职业存活表。
    public boolean isTown(int nearbyResidents) {
        return nearbyResidents >= TOWN_NPC_THRESHOLD;
    }

    /// 只更新区域占用；活着、搬家或认房不等于已经完成首次解锁。
    public void setNPCAlive(Region region, EntityType<?> entityType, boolean alive) {
        if (alive) {
            getRegionAliveDetails(region).put(entityType, true);
        } else {
            Reference2BooleanMap<EntityType<?>> map = npcAlive.get(region);
            if (map != null && map.getBoolean(entityType)) {
                map.put(entityType, false);
            }
        }
    }

    /// 旅商与老人不会加进去
    public void addSpawned(EntityType<?> entityType) {
        if (entityType != NpcEntities.TRAVELING_MERCHANT.get() && entityType != NpcEntities.OLD_MAN.get()
                && entityType != NpcEntities.SKELETON_MERCHANT.get()) {
            npcSpawned.add(entityType);
        }
    }

    public void moveNPCToAnotherRegion(BaseNPC living, Region from, Region to) {
        trackNPC(living);
        if (!from.equals(to)) {
            forgetNPC(living);
        }
        living.setRegion(to);
        trackNPC(living);
        applyBenedictions(living);
    }

    public void onNPCAdded(BaseNPC living) {
        onNPCAdded(living, false);
    }

    private void onNPCAdded(BaseNPC living, boolean homelessArrival) {
        living.setRegion(new Region(living.chunkPosition()));
        removalNotified.remove(living.getUUID());
        trackNPC(living);
        applyBenedictions(living);
        if (living.requiresRescue()) return;
        addSpawned(living.getType());
        PortEventHandler.postEvent(new TownResidentEvent.Arrived(living, homelessArrival));
        String key = homelessArrival ? "event.confluence.npc.homeless_arrived." + living.getRandom().nextInt(6) : "event.confluence.npc.arrived";
        broadcastMessageToRegion(living.level(), living, Component.translatable(key, living.getType().getDescription(), living.getName()).withColor(GlobalColors.NPC_ARRIVED.get()));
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
        HouseHandler.INSTANCE.removeHouse(living.level().dimension(), living.getUUID());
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
            } else if (living.isTownPet()) {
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
        lastHomelessArrivalDay = tag.contains("HomelessArrivalDay") ? tag.getLong("HomelessArrivalDay") : Long.MIN_VALUE;
        residents.clear();
        deceasedResidents.clear();
        removalNotified.clear();
        for (Tag element : tag.getList("ResidentRecords", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) element;
            if (!entry.hasUUID("UUID")) continue;
            ResourceLocation typeId = ResourceLocation.tryParse(entry.getString("Type"));
            if (typeId == null) continue;
            BuiltInRegistries.ENTITY_TYPE.getOptional(typeId).ifPresent(type ->
                    GlobalPos.CODEC.parse(NbtOps.INSTANCE, entry.get("Location")).result().ifPresent(location ->
                            residents.put(entry.getUUID("UUID"), new ResidentRecord(type,
                                    new Region(entry.getLong("Region")), location, entry.getBoolean("Rescued")))));
        }
        dungeonResidents.clear();
        for (Tag element : tag.getList("DungeonResidents", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) element;
            GlobalPos.CODEC.parse(NbtOps.INSTANCE, entry.get("Entrance")).result().ifPresent(entrance -> {
                DungeonResident resident = new DungeonResident();
                if (entry.hasUUID("OldMan")) resident.oldMan = entry.getUUID("OldMan");
                if (entry.hasUUID("Skeletron")) resident.skeletron = entry.getUUID("Skeletron");
                resident.respawnAfter = entry.getLong("RespawnAfter");
                dungeonResidents.put(entrance, resident);
            });
        }
        PortDataResultExtension.ifSuccess(NPC_ALIVE_CODEC.parse(NbtOps.INSTANCE, tag.get("NpcAlive")), result -> this.npcAlive = new Object2ObjectOpenHashMap<>(result));
        if (tag.contains("DeceasedResidents"))
            PortDataResultExtension.ifSuccess(NPC_ALIVE_CODEC.parse(NbtOps.INSTANCE, tag.get("DeceasedResidents")), result -> this.deceasedResidents = new Object2ObjectOpenHashMap<>(result));
        PortDataResultExtension.ifSuccess(NPC_SPAWNED_CODEC.parse(NbtOps.INSTANCE, tag.get("NpcSpawned")), result -> this.npcSpawned = new ObjectOpenHashSet<>(result));
        this.isAdvancedCombatTechniquesUsed = tag.getBoolean("AdvancedCombatTechniquesUsed");
        this.isAdvancedCombatTechniquesVolumeTwoUsed = tag.getBoolean("AdvancedCombatTechniquesVolumeTwoUsed");
        this.isPeddlersSatchelUsed = tag.getBoolean("PeddlersSatchelUsed");
    }

    @Override
    public void encode(CompoundTag tag) {
        tag.putLong("HomelessArrivalDay", lastHomelessArrivalDay);
        ListTag records = new ListTag();
        residents.forEach((uuid, record) -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("UUID", uuid);
            entry.putString("Type", BuiltInRegistries.ENTITY_TYPE.getKey(record.type).toString());
            entry.putLong("Region", record.region.toLong());
            entry.putBoolean("Rescued", record.rescued);
            GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE, record.location).result().ifPresent(value -> entry.put("Location", value));
            records.add(entry);
        });
        tag.put("ResidentRecords", records);
        ListTag residents = new ListTag();
        dungeonResidents.forEach((entrance, resident) -> {
            CompoundTag entry = new CompoundTag();
            GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE, entrance).result().ifPresent(value -> entry.put("Entrance", value));
            if (resident.oldMan != null) entry.putUUID("OldMan", resident.oldMan);
            if (resident.skeletron != null) entry.putUUID("Skeletron", resident.skeletron);
            entry.putLong("RespawnAfter", resident.respawnAfter);
            residents.add(entry);
        });
        tag.put("DungeonResidents", residents);
        tag.putInt("Version", CURRENT_VERSION);
        Iterator<Map.Entry<Region, Reference2BooleanMap<EntityType<?>>>> iterator = npcAlive.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<Region, Reference2BooleanMap<EntityType<?>>> next = iterator.next();
            next.getValue().reference2BooleanEntrySet().removeIf(entry -> !entry.getBooleanValue());
            if (next.getValue().isEmpty()) {
                iterator.remove();
            }
        }
        PortDataResultExtension.ifSuccess(NPC_ALIVE_CODEC.encodeStart(NbtOps.INSTANCE, npcAlive), nbt -> tag.put("NpcAlive", nbt));
        PortDataResultExtension.ifSuccess(NPC_ALIVE_CODEC.encodeStart(NbtOps.INSTANCE, deceasedResidents), nbt -> tag.put("DeceasedResidents", nbt));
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
        npcAlive.clear();
        npcSpawned.clear();
        lastHomelessArrivalDay = Long.MIN_VALUE;
        this.isAdvancedCombatTechniquesUsed = false;
        this.isAdvancedCombatTechniquesVolumeTwoUsed = false;
        this.isPeddlersSatchelUsed = false;
    }

    /// 醉酒世界则会生成派对女孩
    /// todo 其它秘密种子的特殊生成
    public void trySpawnGuide(ServerPlayer player) {
        ServerLevel serverLevel = player.serverLevel();
        if (serverLevel.dimension() == OverworldUtils.dimension()) {
            BlockPos pos = getNpcSpawnPos(player);
            Region region = new Region(pos);
            if (ModSecretSeeds.DRUNK_WORLD.match(player.server)) {
                if (!hasNPCAlive(region, NpcEntities.PARTY_GIRL.get())) {
                    spawnAtPos(serverLevel, pos, NpcEntities.PARTY_GIRL.get());
                }
            } else {
                if (!hasNPCAlive(region, NpcEntities.GUIDE.get())) {
                    spawnAtPos(serverLevel, pos, NpcEntities.GUIDE.get());
                }
            }
        }
    }

    public void checkNpcRespawn(ServerLevel serverLevel) {
        if (ModUtils.shouldDenyNatureSpawn()) return;
        Set<Region> processedRegions = new ObjectOpenHashSet<>();
        List<ServerPlayer> players = serverLevel.players();
        int start = players.isEmpty() ? 0 : (int) ((serverLevel.getGameTime() / ModCommonConfigs.NPC_SPAWN_INTERVAL.get()) % players.size());
        for (int index = 0; index < players.size(); index++) {
            ServerPlayer player = players.get((start + index) % players.size());
            if (player.isSpectator()) continue;
            trySpawnUndergroundVisitor(player);
            if (!LibDateUtils.isDay(LibDateUtils.getDayTime(serverLevel))) continue;
            BlockPos pos = getNpcSpawnPos(player);
            Region region = new Region(pos);
            if (processedRegions.contains(region)) continue;
            /// 只有成功生成才占用本轮名额，不能挡住同区域其他玩家的资格检查。
            if (trySpawnForPlayer(player, pos, region)) processedRegions.add(region);
        }
    }

    private boolean trySpawnForPlayer(ServerPlayer player, BlockPos pos, Region region) {
        ServerLevel serverLevel = player.serverLevel();
        if (trySpawnTravelingMerchant(player, pos, region)) return true;
        if (trySpawnClothier(player, pos, region)) return true;
        if (trySpawnMechanic(player, pos, region)) return true;
        for (EntityType<?> entityType : npcSpawned) {
            if (NpcEntities.TOWN_SLIMES.stream().anyMatch(pet -> pet.get() == entityType)) continue;
            if (!DevelopmentSpawnPolicy.allowsAutomaticSpawn(entityType)) continue;
            if (!hasNPCAlive(region, entityType) && spawnAtPos(serverLevel, pos, entityType)) {
                return true;
            }
        }
        if (trySpawnMerchant(player, pos, region)) return true;
        if (trySpawnNurse(player, pos, region)) return true;
        if (trySpawnDemolitionist(player, pos, region)) return true;
        if (trySpawnDyeTrader(player, pos, region)) return true;
        if (trySpawnAngler(player)) return true;
        if (trySpawnZoologist(player, pos, region)) return true;
        if (trySpawnDryad(player, pos, region)) return true;
        if (trySpawnPainter(player, pos, region)) return true;
        // 高尔夫球手
        if (trySpawnArmsDealer(player, pos, region)) return true;
        // 酒馆老板
        // 发型师
        if (trySpawnWitchDoctor(player, pos, region)) return true;
        if (trySpawnPartyGirl(player, pos, region)) return true;
        // 税收官
        if (trySpawnTruffle(player, pos, region)) return true;
        // 海盗
        if (trySpawnSteampumker(serverLevel, region, pos)) return true;
        if (trySpawnCyborg(serverLevel, region, pos)) return true;
        for (var pet : NpcEntities.TOWN_SLIMES) {
            if (isNPCUnlocked(pet.get()) && !hasNPCAlive(region, pet.get()) && spawnAtPos(serverLevel, pos, pet.get()))
                return true;
        }
        if (trySpawnNerdySlime(serverLevel, region, pos)) return true;
        if (trySpawnCoolSlime(serverLevel, pos, region)) return true;

        return false;
    }

    private boolean trySpawnCyborg(ServerLevel serverLevel, Region region, BlockPos pos) {
        return !hasNPCAlive(region, NpcEntities.CYBORG.get()) && KillBoard.INSTANCE.isDefeated(BossEntities.PLANTERA.get())
                && spawnAtPos(serverLevel, pos, NpcEntities.CYBORG.get());
    }

    private boolean trySpawnSteampumker(ServerLevel serverLevel, Region region, BlockPos pos) {
        return !hasNPCAlive(region, NpcEntities.STEAMPUNKER.get()) && KillBoard.INSTANCE.isAnyMechBossDefeated()
                && spawnAtPos(serverLevel, pos, NpcEntities.STEAMPUNKER.get());
    }

    private boolean trySpawnNerdySlime(ServerLevel serverLevel, Region region, BlockPos pos) {
        return !hasNPCAlive(region, NpcEntities.NERDY_SLIME.get()) && KillBoard.INSTANCE.isDefeated(BossEntities.KING_SLIME.get())
                && spawnAtPos(serverLevel, pos, NpcEntities.NERDY_SLIME.get());
    }

    private boolean trySpawnCoolSlime(ServerLevel level, BlockPos pos, Region region) {
        return PartyGameEvent.INSTANCE.isNatural() && spawnAtPos(level, pos, NpcEntities.COOL_SLIME.get());
    }

    private void trySpawnUndergroundVisitor(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        if (level.canSeeSky(player.blockPosition()) || player.getY() >= level.getSeaLevel() - 8)
            return;
        if (OverworldUtils.isDesert(level.getBiome(player.blockPosition()))
                && trySpawnUndergroundNPC(player, NpcEntities.GOLFER.get(), true)) return;
        if (OverworldUtils.inCave(player.blockPosition().getY())) {
            if (KillBoard.INSTANCE.isDefeated(GoblinArmyGameEvent.KEY)
                    && trySpawnUndergroundNPC(player, NpcEntities.GOBLIN_TINKERER.get(), true))
                return;
            if (ModUtils.isHardmode() && trySpawnUndergroundNPC(player, NpcEntities.WIZARD.get(), true))
                return;
        }
        trySpawnUndergroundNPC(player, NpcEntities.SKELETON_MERCHANT.get(), false);
    }

    private boolean trySpawnUndergroundNPC(ServerPlayer player, EntityType<? extends BaseNPC> type, boolean rescue) {
        if (!DevelopmentSpawnPolicy.allowsAutomaticSpawn(type)) return false;
        if (rescue && (isNPCUnlocked(type) || residents.values().stream()
                .anyMatch(resident -> NpcEntities.isSameProfession(resident.type(), type))))
            return false;
        ServerLevel level = player.serverLevel();
        Region region = new Region(player.blockPosition());
        if (isNpcAlreadyPresent(level, player.blockPosition(), type) || player.getRandom().nextInt(8) != 0)
            return false;
        BaseNPC npc = type.create(level);
        if (npc == null) return false;
        for (int attempt = 0; attempt < 32; attempt++) {
            BlockPos candidate = player.blockPosition().offset(player.getRandom().nextInt(41) - 20, player.getRandom().nextInt(13) - 6, player.getRandom().nextInt(41) - 20);
            if (!level.isLoaded(candidate) || candidate.distSqr(player.blockPosition()) < 64 || level.canSeeSky(candidate)
                    || !level.getFluidState(candidate).isEmpty()
                    || !level.getBlockState(candidate.below()).isFaceSturdy(level, candidate.below(), Direction.UP)
                    || type == NpcEntities.GOLFER.get() && !OverworldUtils.isDesert(level.getBiome(candidate)))
                continue;
            npc.setPos(candidate.getBottomCenter());
            if (!level.noCollision(npc)) continue;
            npc.setShouldInteract(rescue);
            npc.setRegion(region);
            if (!level.addFreshEntity(npc)) return false;
            getRegionAliveDetails(region).put(type, true);
            return true;
        }
        return false;
    }

    private boolean trySpawnTruffle(ServerPlayer player, BlockPos pos, Region region) {
        if (!hasNPCAlive(region, NpcEntities.TRUFFLE.get())) {
            return ModUtils.isHardmode() && spawnAtPos(player.serverLevel(), pos, NpcEntities.TRUFFLE.get());
        }
        return false;
    }

    private boolean trySpawnZoologist(ServerPlayer player, BlockPos pos, Region region) {
        if (!hasNPCAlive(region, NpcEntities.ZOOLOGIST.get())) {
            if (Bestiary.INSTANCE.getUnlockedCount() >= 34) {
                return spawnAtPos(player.serverLevel(), pos, NpcEntities.ZOOLOGIST.get());
            }
        }
        return false;
    }

    /// 醉酒世界则会生成向导
    private boolean trySpawnPartyGirl(ServerPlayer player, BlockPos pos, Region region) {
        if (ModSecretSeeds.DRUNK_WORLD.match(player.server)) {
            if (!hasNPCAlive(region, NpcEntities.GUIDE.get())) {
                return spawnAtPos(player.serverLevel(), pos, NpcEntities.GUIDE.get());
            }
        } else if (!hasNPCAlive(region, NpcEntities.PARTY_GIRL.get())) {
            if (player.getRandom1211().nextInt(40) == 0 && getAliveNpcCount(region, entityType -> !isVisitor(entityType), true) >= 20) {
                return spawnAtPos(player.serverLevel(), pos, NpcEntities.PARTY_GIRL.get());
            }
        }
        return false;
    }

    private boolean trySpawnTravelingMerchant(ServerPlayer player, BlockPos pos, Region region) {
        if (!hasNPCAlive(region, NpcEntities.TRAVELING_MERCHANT.get())) {
            if (!GameEventSystem.INSTANCE.isEventStarted(SolarEclipseGameEvent.KEY) &&
                    LibDateUtils.isWithinDayTime(LibDateUtils._04$30, LibDateUtils._12$00, player.level())
            ) {
                int bound = 30000 / ModCommonConfigs.NPC_SPAWN_INTERVAL.get(); // 6.25分钟内生成期望为22.12%
                if (player.getRandom1211().nextInt(bound) == 0 && getAliveNpcCount(region, entityType -> entityType != NpcEntities.OLD_MAN.get()) >= 2) {
                    return spawnAtPos(player.serverLevel(), pos, NpcEntities.TRAVELING_MERCHANT.get());
                }
            }
        }
        return false;
    }

    /// 省去“所有玩家钱币总和50银”的条件，改为单玩家
    private boolean trySpawnMerchant(ServerPlayer player, BlockPos pos, Region region) {
        if (!hasNPCAlive(region, NpcEntities.MERCHANT.get())) {
            if (player.server.getPlayerList().getPlayers().stream()
                    .mapToLong(online -> PlayerUtils.getMoney(online, true)).sum() >= 50L * CoinItem.UPGRADES_COUNT) {
                return spawnAtPos(player.serverLevel(), pos, NpcEntities.MERCHANT.get());
            }
        }
        return false;
    }

    private boolean trySpawnNurse(ServerPlayer player, BlockPos pos, Region region) {
        if (!hasNPCAlive(region, NpcEntities.NURSE.get())) {
            if (player.getMaxHealth() > 20 && hasNPCAlive(region, NpcEntities.MERCHANT.get())) {
                return spawnAtPos(player.serverLevel(), pos, NpcEntities.NURSE.get());
            }
        }
        return false;
    }

    private boolean trySpawnDemolitionist(ServerPlayer player, BlockPos pos, Region region) {
        if (!hasNPCAlive(region, NpcEntities.DEMOLITIONIST.get())) {
            if (player.getInventory().hasAnyMatching(stack -> stack.is(ModTags.Items.EXPLOSIVE)) && hasNPCAlive(region, NpcEntities.MERCHANT.get())) {
                return spawnAtPos(player.serverLevel(), pos, NpcEntities.DEMOLITIONIST.get());
            }
        }
        return false;
    }

    // todo 可用于做染料的物品
    private boolean trySpawnDyeTrader(ServerPlayer player, BlockPos pos, Region region) {
        if (!hasNPCAlive(region, NpcEntities.DYE_TRADER.get())) {
            if (hasNPCAlive(region, NpcEntities.MERCHANT.get()) &&
                    player.getInventory().hasAnyMatching(stack -> stack.is(Tags.Items.DYES))
            ) {
                return spawnAtPos(player.serverLevel(), pos, NpcEntities.DYE_TRADER.get());
            }
        }
        return false;
    }

    private static boolean isVisitor(EntityType<?> type) {
        return type == NpcEntities.OLD_MAN.get() || type == NpcEntities.TRAVELING_MERCHANT.get()
                || type == NpcEntities.SKELETON_MERCHANT.get();
    }

    private boolean trySpawnAngler(ServerPlayer player) {
        if (isAnglerRescued()) return false;
        BlockPos playerPos = player.blockPosition();
        Region playerRegion = new Region(playerPos);
        if (!isNpcAlreadyPresent(player.serverLevel(), playerPos, NpcEntities.ANGLER.get())) {
            Level level = player.serverLevel();
            Pair<BlockPos, Holder<Biome>> closestBiome3d = player.serverLevel().findClosestBiome3d(OverworldUtils::isOcean, playerPos, 64, 8, 64);
            if (closestBiome3d != null) {
                BaseNPC npc = NpcEntities.ANGLER.get().create(level);
                if (npc != null) {
                    BlockPos spawnPos = findAnglerSpawnPos(level, playerPos, closestBiome3d.getFirst(), npc);
                    if (spawnPos == null) return false;
                    npc.setPos(spawnPos.getBottomCenter());
                    if (!level.addFreshEntity(npc)) return false;
                    npc.setRegion(playerRegion);
                    getRegionAliveDetails(playerRegion).put(NpcEntities.ANGLER.get(), true);
                    trackNPC(npc);
                    return true;
                }
            }
        }
        return false;
    }

    private static BlockPos findAnglerSpawnPos(Level level, BlockPos playerPos, BlockPos oceanPos, BaseNPC npc) {
        AABB bounds = npc.getDimensions(Pose.STANDING).makeBoundingBox(Vec3.ZERO);
        RandomSource random = level.random;
        int seaLevel = level.getSeaLevel();
        for (int attempt = 0; attempt < 32; attempt++) {
            double angle = random.nextDouble() * Mth.TWO_PI;
            int distance = 8 + random.nextInt(17);
            int x = oceanPos.getX() + Mth.floor(Mth.cos((float) angle) * distance);
            int z = oceanPos.getZ() + Mth.floor(Mth.sin((float) angle) * distance);
            BlockPos candidate = new BlockPos(x, seaLevel, z);
            long dx = candidate.getX() - playerPos.getX();
            long dz = candidate.getZ() - playerPos.getZ();
            if (dx * dx + dz * dz < 8 * 8
                    || !OverworldUtils.isOcean(level.getBiome(candidate))
                    || !level.getFluidState(candidate.below()).is(FluidTags.WATER)
                    || !level.noCollision(npc, bounds.move(candidate.getBottomCenter()))) {
                continue;
            }
            return candidate;
        }
        return null;
    }

    private boolean trySpawnDryad(ServerPlayer player, BlockPos pos, Region region) {
        if (!hasNPCAlive(region, NpcEntities.DRYAD.get())) {
            if (KillBoard.INSTANCE.isAnyDefeated(
                    BossEntities.EYE_OF_CTHULHU.get(),
                    BossEntities.EATER_OF_WORLDS.get(),
                    BossEntities.BRAIN_OF_CTHULHU.get(),
                    BossEntities.SKELETRON.get()
            )) {
                return spawnAtPos(player.serverLevel(), pos, NpcEntities.DRYAD.get());
            }
        }
        return false;
    }

    private boolean trySpawnWitchDoctor(ServerPlayer player, BlockPos pos, Region region) {
        if (!hasNPCAlive(region, NpcEntities.WITCH_DOCTOR.get())) {
            if (KillBoard.INSTANCE.isDefeated(BossEntities.QUEEN_BEE.get())) {
                return spawnAtPos(player.serverLevel(), pos, NpcEntities.WITCH_DOCTOR.get());
            }
        }
        return false;
    }

    private boolean trySpawnPainter(ServerPlayer player, BlockPos pos, Region region) {
        Reference2BooleanMap<EntityType<?>> map = npcAlive.get(region);
        if (map != null && !map.getOrDefault(NpcEntities.PAINTER.get(), false)) {
            if (getAliveNpcCount(region, type -> true) >= 8) {
                return spawnAtPos(player.serverLevel(), pos, NpcEntities.PAINTER.get());
            }
        }
        return false;
    }

    private boolean trySpawnArmsDealer(ServerPlayer player, BlockPos pos, Region region) {
        if (!hasNPCAlive(region, NpcEntities.ARMS_DEALER.get())) {
            Predicate<ItemStack> predicate = stack -> stack.is(ModTags.Items.BULLET) || stack.is(ModTags.Items.GUN);
            if (player.getInventory().hasAnyMatching(predicate) || ExtraInventory.of(player).hasAnyMatching(predicate)) {
                return spawnAtPos(player.serverLevel(), pos, NpcEntities.ARMS_DEALER.get());
            }
        }
        return false;
    }

    private boolean trySpawnClothier(ServerPlayer player, BlockPos pos, Region region) {
        if (KillBoard.INSTANCE.isDefeated(BossEntities.SKELETRON.get())) {
            if (!hasNPCAlive(region, NpcEntities.CLOTHIER.get())) {
                return spawnAtPos(player.serverLevel(), pos, NpcEntities.CLOTHIER.get());
            }
        }
        return false;
    }

    /// 只检查玩家附近已加载的地牢；初次发现昼夜均可，死亡或召唤后等下一个白天。
    public void tickDungeonResidents(ServerLevel level) {
        if (level.getGameTime() % 40 != 0 || !ModCommonConfigs.DO_NPC_SPAWNING.get()
                || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)
                || KillBoard.INSTANCE.isDefeated(BossEntities.SKELETRON.get())) return;
        Set<ChunkPos> checked = new HashSet<>();
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator()) continue;
            ChunkPos center = player.chunkPosition();
            for (int x = center.x - 1; x <= center.x + 1; x++) {
                for (int z = center.z - 1; z <= center.z + 1; z++) {
                    ChunkPos chunk = new ChunkPos(x, z);
                    if (!checked.add(chunk) || !LibUtils.hasChunk(level, x, z)) continue;
                    DungeonStructure.iterateDungeon(level, chunk, start -> {
                        for (StructurePiece piece : start.getPieces()) {
                            if (!(piece instanceof SimpleTemplatePiece gate) || !DungeonStructure.GATE.equals(gate.templateName))
                                continue;
                            BlockPos entrance = switch (gate.getRotation()) {
                                case CLOCKWISE_90 -> gate.templatePosition().offset(-15, 6, 15);
                                case CLOCKWISE_180 -> gate.templatePosition().offset(-15, 6, -15);
                                case COUNTERCLOCKWISE_90 ->
                                        gate.templatePosition().offset(15, 6, -15);
                                default -> gate.templatePosition().offset(15, 6, 15);
                            };
                            dungeonResidents.computeIfAbsent(GlobalPos.of(level.dimension(), entrance), key -> new DungeonResident());
                        }
                        return false;
                    });
                }
            }
        }
        for (var entry : dungeonResidents.entrySet()) {
            GlobalPos entrance = entry.getKey();
            if (!entrance.dimension().equals(level.dimension())) continue;
            BlockPos pos = entrance.pos();
            if (level.players().stream().noneMatch(player -> !player.isSpectator() && player.distanceToSqr(pos.getCenter()) < 64 * 64))
                continue;
            DungeonResident resident = entry.getValue();
            /// UUID 未加载不等于死亡；只由死亡或销毁事件清除，防止卸载期间复制老人。
            if (resident.oldMan != null) continue;
            if (resident.skeletron != null && resident.respawnAfter == 0) {
                // 旧存档可能只保留了已经离场的骷髅王 UUID。
                resident.respawnAfter = nextOldManArrival(level.getDayTime());
            }
            if (!entranceEntitiesLoaded(level, pos)) continue;
            /// 兼容旧存档：按原始出生点认领老人，不读取旧 region 的存活布尔值。
            OldManNPC existing = null;
            for (Entity entity : level.getAllEntities()) {
                if (entity instanceof OldManNPC oldMan && oldMan.isAlive()
                        && (entrance.equals(oldMan.getDungeonEntrance())
                        || oldMan.getDungeonEntrance() == null && oldMan.getSpawnAtPos().equals(pos))) {
                    existing = oldMan;
                    break;
                }
            }
            if (existing != null) {
                existing.setDungeonEntrance(entrance);
                resident.oldMan = existing.getUUID();
                continue;
            }
            if (resident.respawnAfter != 0 && (!ModCommonConfigs.NPC_AUTO_RESPAWN.get()
                    || level.getDayTime() < resident.respawnAfter || !LibDateUtils.isDay(level)))
                continue;
            OldManNPC oldMan = NpcEntities.OLD_MAN.get().create(level);
            if (oldMan == null) continue;
            oldMan.setPos(pos.getBottomCenter());
            oldMan.setDungeonEntrance(entrance);
            oldMan.setRegion(new Region(pos));
            if (level.noCollision(oldMan) && level.addFreshEntity(oldMan)) {
                resident.oldMan = oldMan.getUUID();
                resident.skeletron = null;
                resident.respawnAfter = 0;
            }
        }
    }

    /// 入口附近的实体读盘完成后才能判断旧存档里是否缺少老人，不强制加载区块。
    private boolean entranceEntitiesLoaded(ServerLevel level, BlockPos pos) {
        for (int x = (pos.getX() - 16) >> 4; x <= (pos.getX() + 16) >> 4; x++) {
            for (int z = (pos.getZ() - 16) >> 4; z <= (pos.getZ() + 16) >> 4; z++) {
                if (!LibUtils.hasChunk(level, x, z) || !level.areEntitiesLoaded(ChunkPos.asLong(x, z)))
                    return false;
            }
        }
        return true;
    }

    public void oldManSummoned(OldManNPC oldMan, Skeletron boss) {
        GlobalPos entrance = oldMan.getDungeonEntrance();
        if (entrance == null) return;
        DungeonResident resident = dungeonResidents.computeIfAbsent(entrance, key -> new DungeonResident());
        resident.oldMan = null;
        resident.skeletron = boss.getUUID();
        resident.respawnAfter = nextOldManArrival(oldMan.level().getDayTime());
    }

    /// 区块卸载不调用；真正移除后只更新对应入口，不影响其他地牢。
    public void dungeonEntityRemoved(Entity entity) {
        for (DungeonResident resident : dungeonResidents.values()) {
            if (entity.getUUID().equals(resident.oldMan) || entity.getUUID().equals(resident.skeletron)) {
                if (entity.getUUID().equals(resident.oldMan)) {
                    resident.oldMan = null;
                    resident.respawnAfter = nextOldManArrival(entity.level().getDayTime());
                }
                if (entity.getUUID().equals(resident.skeletron)) resident.skeletron = null;
            }
        }
    }

    private static long nextOldManArrival(long now) {
        // 泰拉 06:30 比 04:30 日出晚两小时，对应 Minecraft 的 2000 刻。
        long nextDawn = now + 24000 - Math.floorMod(now - LibDateUtils._04$30, 24000);
        return nextDawn + 2000;
    }

    /// 每座地牢一条记录；实体 UUID 同时覆盖存档重载和战斗离开入口的情况。
    private static final class DungeonResident {
        private UUID oldMan;
        private UUID skeletron;
        private long respawnAfter;
    }

    /// 机械师获救后不再走地牢待救入口；首次获救资格与骷髅王进度不能混为一个条件。
    private boolean trySpawnMechanic(ServerPlayer player, BlockPos pos, Region region) {
        if (isNPCUnlocked(NpcEntities.MECHANIC.get())) {
            if (!hasNPCAlive(region, NpcEntities.MECHANIC.get())) {
                return spawnAtPos(player.serverLevel(), pos, NpcEntities.MECHANIC.get());
            }
        } else {
            ServerLevel level = player.serverLevel();
            return DungeonStructure.iterateDungeon(level, player.chunkPosition(), structureStart -> {
                if (structureStart.getBoundingBox().isInside(player.blockPosition())) {
                    for (StructurePiece piece : structureStart.getPieces()) {
                        if (piece instanceof SimpleTemplatePiece templatePiece && DungeonStructure.UG.equals(templatePiece.templateName)) {
                            // 机械师房间位于统一的地下地牢模板内。
                            BlockPos offset = templatePiece.templatePosition().offset(119, 6, 58);
                            if (!LibUtils.hasChunkAt(level, offset)) return false;
                            Region npcRegion = new Region(offset);
                            if (!hasNPCAlive(npcRegion, NpcEntities.MECHANIC.get())
                                    && !isNpcNearby(level, offset, NpcEntities.MECHANIC.get(), NPC_PRESENCE_CHECK_RADIUS)) {
                                BaseNPC npc = NpcEntities.MECHANIC.get().create(level);
                                if (npc == null) return false;
                                npc.setPos(offset.getBottomCenter());
                                npc.setRegion(npcRegion);
                                npc.setShouldInteract(true);
                                if (!level.noCollision(npc) || !level.addFreshEntity(npc))
                                    return false;
                                getRegionAliveDetails(npcRegion).put(NpcEntities.MECHANIC.get(), true);
                                trackNPC(npc);
                                return true;
                            }
                            return false;
                        }
                    }
                }
                return false;
            });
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

    public boolean spawnAtPos(ServerLevel level, BlockPos pos, EntityType<?> entityType) {
        if (!DevelopmentSpawnPolicy.allowsAutomaticSpawn(entityType)
                || !canAutomaticallyReturn(new Region(pos), entityType)) return false;
        if (isNpcAlreadyPresent(level, pos, entityType)) return false;
        if (!(entityType.create(level) instanceof BaseNPC npc)) return false;
        /// 普通城镇刷新使用醒姿尺寸定位，不能在加入世界后才改变碰撞箱。
        if (npc instanceof AnglerNPC angler) angler.setWakeUp(true);
        Optional<HouseArrival> arrival = isVisitor(entityType) ? Optional.empty() : HouseArrival.find(level, pos, npc);
        Optional<BlockPos> safePos = arrival.map(HouseArrival::position);
        boolean starter = entityType == NpcEntities.GUIDE.get()
                || (entityType == NpcEntities.PARTY_GIRL.get() && ModSecretSeeds.DRUNK_WORLD.match(level.getServer()));
        long elapsedSinceDawn = Math.floorMod(level.getDayTime() - LibDateUtils._04$30, 24000L);
        long day = level.getDayTime() - elapsedSinceDawn;
        boolean temporary = arrival.isEmpty() && !starter && !isVisitor(entityType) && !npc.isTownPet()
                && LibDateUtils.isDay(level) && level.getGameRules().getBoolean(GameRules.RULE_DAYLIGHT)
                && day != lastHomelessArrivalDay;
        if (safePos.isEmpty() && (isVisitor(entityType) || starter || temporary)) {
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
        onNPCAdded(npc, temporary);
        return true;
    }

    /// 保留旧 API 的非空返回约定；自动生成使用 findSafeSpawnLocation，失败时不生成。
    public static BlockPos adjustSpawnLocation(ServerLevel level, BlockPos pos, BaseNPC npc) {
        return findSafeSpawnLocation(level, pos, npc).orElse(pos);
    }

    public static Optional<BlockPos> findSafeSpawnLocation(ServerLevel level, BlockPos origin, BaseNPC npc) {
        Region region = new Region(origin);
        /// 普通城镇 NPC 只找地表。地下重生点只提供水平坐标，不在地下寻找空腔。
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

    static boolean isSafeSpawnLocation(ServerLevel level, BlockPos pos, BaseNPC npc) {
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
        if (ModCommonConfigs.DO_NPC_SPAWNING.get() &&
                level.getGameTime() % ModCommonConfigs.NPC_SPAWN_INTERVAL.get() == 0 &&
                level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)
        ) NPCSpawner.INSTANCE.checkNpcRespawn(level);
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

        public long toLong() {
            return ChunkPos.asLong(x, z);
        }

        public static int convertChunk2Region(int c) {
            return ((c + 8) >> 4 << 4) - 8;
        }

        public static long convertChunk2Region(long packed) {
            return ChunkPos.asLong(convertChunk2Region(ChunkPos.getX(packed)), convertChunk2Region(ChunkPos.getZ(packed)));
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
