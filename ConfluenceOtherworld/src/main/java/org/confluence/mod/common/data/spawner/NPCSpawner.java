package org.confluence.mod.common.data.spawner;

import PortLib.extensions.com.mojang.serialization.DataResult.PortDataResultExtension;
import com.mojang.datafixers.util.Pair;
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
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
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
import net.minecraft.world.level.PathNavigationRegion;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.pathfinder.PathFinder;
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
import org.confluence.mod.common.entity.npc.*;
import org.confluence.mod.common.entity.npc.ai.NPCWalkNodeEvaluator;
import org.confluence.mod.common.gameevent.*;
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
import org.jetbrains.annotations.Nullable;
import org.mesdag.portlib.event.PortEventHandler;
import org.mesdag.portlib.wrapper.world.entity.ai.attributes.PortAttributeModifier;

import java.util.*;
import java.util.function.Predicate;

/// 普通居民以玩家重生点所在区域为家，地牢老人按入口单独登记。
public enum NPCSpawner implements IGlobalData {
    INSTANCE;
    public static final int CURRENT_VERSION = 1;
    /// 地牢跨越区域边界时，检查附近是否已有待救的机械师，单位为格。
    public static final int NPC_PRESENCE_CHECK_RADIUS = 128;
    /// 城镇环境所需的附近 NPC 数量门槛。
    public static final int TOWN_NPC_THRESHOLD = 3;
    public static final Codec<Map<Region, Reference2BooleanMap<EntityType<?>>>> DECEASED_RESIDENTS_CODEC;
    public static final Codec<Set<EntityType<?>>> NPC_SPAWNED_CODEC;

    static {
        Codec<EntityType<?>> entityTypeCodec = BuiltInRegistries.ENTITY_TYPE.byNameCodec();
        DECEASED_RESIDENTS_CODEC = LibCodecUtils.notStringKeyMap(
                "region", Region.CODEC,
                "alive", LibCodecUtils.reference2BooleanMap(entityTypeCodec));
        NPC_SPAWNED_CODEC = entityTypeCodec.listOf().xmap(ReferenceOpenHashSet::new, ReferenceArrayList::new);
    }

    private final ResidentRegistry residents = new ResidentRegistry();
    private final Set<UUID> removalNotified = new ObjectOpenHashSet<>();
    /// 老人按地牢入口独立保存，不能以城镇 region 或全世界的 NPC 类型判重。
    private final Map<GlobalPos, DungeonResident> dungeonResidents = new Object2ObjectOpenHashMap<>();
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
        if (!npc.isAlive() || npc.deathTime > 0 || removalNotified.contains(npc.getUUID())) return;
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
        return residents.count(region, filter, false);
    }

    public @Nullable EntityType<?> getResidentType(UUID uuid) {
        return residents.type(uuid);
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

    /// 城镇判定只统计附近的居民。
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
        residents.decode(tag);
        deceasedResidents.clear();
        removalNotified.clear();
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
        tag.putLong("HomelessArrivalDay", lastHomelessArrivalDay);
        residents.encode(tag);
        ListTag dungeons = new ListTag();
        dungeonResidents.forEach((entrance, resident) -> {
            CompoundTag entry = new CompoundTag();
            GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE, entrance).result().ifPresent(value -> entry.put("Entrance", value));
            if (resident.oldMan != null) entry.putUUID("OldMan", resident.oldMan);
            if (resident.skeletron != null) entry.putUUID("Skeletron", resident.skeletron);
            entry.putLong("RespawnAfter", resident.respawnAfter);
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
        lastHomelessArrivalDay = Long.MIN_VALUE;
        this.isAdvancedCombatTechniquesUsed = false;
        this.isAdvancedCombatTechniquesVolumeTwoUsed = false;
        this.isPeddlersSatchelUsed = false;
    }

    /// 醉酒世界的初始居民是派对女孩。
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
            if (isUndergroundVisitorArea(player))
                trySpawnUndergroundNPC(player, NpcEntities.SKELETON_MERCHANT.get());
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
        Set<ChunkPos> checked = new ObjectOpenHashSet<>();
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
            // UUID 未加载不等于死亡；只由死亡或销毁事件清除，防止卸载期间复制老人。
            if (resident.oldMan != null) continue;
            if (resident.skeletron != null && resident.respawnAfter == 0) {
                // 旧存档可能只保留了已经离场的骷髅王 UUID。
                resident.respawnAfter = nextOldManArrival(level.getDayTime());
            }
            if (!entranceEntitiesLoaded(level, pos)) continue;
            // 兼容旧存档：按原始出生点认领老人，不读取旧 region 的存活布尔值。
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

    public boolean spawnAtPos(ServerLevel level, BlockPos pos, EntityType<?> entityType) {
        if (!DevelopmentSpawnPolicy.allowsAutomaticSpawn(entityType) || !canAutomaticallyReturn(new Region(pos), entityType))
            return false;
        if (entityType == NpcEntities.PIRATE.get() && !KillBoard.INSTANCE.isDefeated(PirateInvasionGameEvent.KEY))
            return false;
        if (entityType == NpcEntities.LIAISON.get() && !raidWon) return false;
        if (entityType == NpcEntities.SANTA_CLAUS.get() && !SantaClausNPC.canMoveIn()) return false;
        if (isNpcAlreadyPresent(level, pos, entityType)) return false;
        if (!(entityType.create(level) instanceof BaseNPC npc)) return false;
        // 普通城镇刷新使用醒姿尺寸定位，不能在加入世界后才改变碰撞箱。
        if (npc instanceof AnglerNPC angler) angler.setWakeUp(true);
        Optional<HouseArrival> arrival = NpcEntities.isVisitor(entityType) ? Optional.empty() : HouseArrival.find(level, pos, npc);
        if (arrival.isEmpty() && NpcEntities.requiresVacantHouse(entityType)) return false;
        Optional<BlockPos> safePos = arrival.map(HouseArrival::position);
        boolean starter = entityType == NpcEntities.GUIDE.get()
                || (entityType == NpcEntities.PARTY_GIRL.get() && ModSecretSeeds.DRUNK_WORLD.match(level.getServer()));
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
        long time = level.getGameTime();
        boolean rescue = time % (30 * 20) == 0;
        boolean town = time % ModCommonConfigs.NPC_SPAWN_INTERVAL.get() == 0;
        if ((!rescue && !town) || !ModCommonConfigs.DO_NPC_SPAWNING.get()
                || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) return;
        if (rescue && !ModUtils.shouldDenyNatureSpawn()) {
            for (ServerPlayer player : level.players()) {
                if (player.isAlive() && !player.isSpectator() && isUndergroundVisitorArea(player))
                    INSTANCE.trySpawnRescue(player);
            }
        }
        if (town) INSTANCE.checkNpcRespawn(level);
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
        ServerLevel serverLevel = player.serverLevel();
        if (trySpawnTravelingMerchant(player, pos, region)) return true;
        if (trySpawnMechanic(player)) return true;
        if (trySpawnResident(player, pos, region)) return true;
        if (trySpawnAngler(player)) return true;
        for (var pet : NpcEntities.TOWN_SLIMES) {
            if (isNPCUnlocked(pet.get()) && !hasNPCAlive(region, pet.get()) && spawnAtPos(serverLevel, pos, pet.get()))
                return true;
        }
        if (trySpawnNerdySlime(serverLevel, region, pos)) return true;
        if (trySpawnCoolSlime(serverLevel, pos, region)) return true;

        return false;
    }

    /// 每天只有一个无房名额，首次到访的居民和已解锁的居民一起抽签。
    private boolean trySpawnResident(ServerPlayer player, BlockPos pos, Region region) {
        Set<EntityType<?>> candidates = returningResidents();
        if (KillBoard.INSTANCE.isDefeated(BossEntities.SKELETRON.get())) {
            candidates.add(NpcEntities.CLOTHIER.get());
        }
        if (!hasNPCAlive(region, NpcEntities.MERCHANT.get())) {
            long coins = player.server.getPlayerList().getPlayers().stream()
                    .mapToLong(online -> PlayerUtils.getMoney(online, true)).sum();
            if (coins >= 50L * CoinItem.UPGRADES_COUNT) candidates.add(NpcEntities.MERCHANT.get());
        } else {
            if (player.getMaxHealth() > 20) candidates.add(NpcEntities.NURSE.get());
            if (player.getInventory().hasAnyMatching(stack -> stack.is(ModTags.Items.EXPLOSIVE))) {
                candidates.add(NpcEntities.DEMOLITIONIST.get());
            }
            if (player.getInventory().hasAnyMatching(stack -> stack.is(Tags.Items.DYES))) {
                candidates.add(NpcEntities.DYE_TRADER.get());
            }
        }
        if (Bestiary.INSTANCE.getUnlockedCount() >= 34) candidates.add(NpcEntities.ZOOLOGIST.get());
        if (KillBoard.INSTANCE.isAnyDefeated(
                BossEntities.EYE_OF_CTHULHU.get(), BossEntities.EATER_OF_WORLDS.get(),
                BossEntities.BRAIN_OF_CTHULHU.get(), BossEntities.SKELETRON.get()
        )) {
            candidates.add(NpcEntities.DRYAD.get());
        }
        if (getAliveNpcCount(region, type -> true) >= 8) candidates.add(NpcEntities.PAINTER.get());
        Predicate<ItemStack> weapon = stack -> stack.is(ModTags.Items.BULLET) || stack.is(ModTags.Items.GUN);
        if (player.getInventory().hasAnyMatching(weapon) || ExtraInventory.of(player).hasAnyMatching(weapon)) {
            candidates.add(NpcEntities.ARMS_DEALER.get());
        }
        if (KillBoard.INSTANCE.isDefeated(BossEntities.QUEEN_BEE.get())) {
            candidates.add(NpcEntities.WITCH_DOCTOR.get());
        }
        if (ModSecretSeeds.DRUNK_WORLD.match(player.server)) {
            candidates.add(NpcEntities.GUIDE.get());
        } else if (player.getRandom1211().nextInt(40) == 0 && residents.count(region, type -> !NpcEntities.isVisitor(type), true) >= 20) {
            candidates.add(NpcEntities.PARTY_GIRL.get());
        }
        if (KillBoard.INSTANCE.isDefeated(PirateInvasionGameEvent.KEY))
            candidates.add(NpcEntities.PIRATE.get());
        if (raidWon) candidates.add(NpcEntities.LIAISON.get());
        if (SantaClausNPC.canMoveIn()) candidates.add(NpcEntities.SANTA_CLAUS.get());
        if (ModUtils.isHardmode()) candidates.add(NpcEntities.TRUFFLE.get());
        if (KillBoard.INSTANCE.isAnyMechBossDefeated())
            candidates.add(NpcEntities.STEAMPUNKER.get());
        if (KillBoard.INSTANCE.isDefeated(BossEntities.PLANTERA.get())) {
            candidates.add(NpcEntities.CYBORG.get());
        }

        return tryCandidates(player.serverLevel(), pos, region, candidates);
    }

    private Set<EntityType<?>> returningResidents() {
        Set<EntityType<?>> candidates = new ReferenceOpenHashSet<>();
        for (EntityType<?> type : npcSpawned) {
            if (NpcEntities.TOWN_SLIMES.stream().noneMatch(pet -> pet.get() == type)) {
                candidates.add(NpcEntities.getProfession(type));
            }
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

    private boolean trySpawnNerdySlime(ServerLevel serverLevel, Region region, BlockPos pos) {
        return !hasNPCAlive(region, NpcEntities.NERDY_SLIME.get()) && KillBoard.INSTANCE.isDefeated(BossEntities.KING_SLIME.get())
                && spawnAtPos(serverLevel, pos, NpcEntities.NERDY_SLIME.get());
    }

    private boolean trySpawnCoolSlime(ServerLevel level, BlockPos pos, Region region) {
        return PartyGameEvent.INSTANCE.isNatural() && spawnAtPos(level, pos, NpcEntities.COOL_SLIME.get());
    }

    private static boolean isUndergroundVisitorArea(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        return player.getY() < level.getSeaLevel() - 8 && !level.canSeeSky(player.blockPosition());
    }

    private void trySpawnRescue(ServerPlayer player) {
        // 每名玩家每轮只掷一次，避免解锁更多职业后叠加生成概率。
        if (player.getRandom().nextInt(5) != 0) return;
        List<EntityType<? extends BaseNPC>> candidates = new ArrayList<>(3);
        if (OverworldUtils.isDesert(player.level().getBiome(player.blockPosition()))) {
            candidates.add(NpcEntities.GOLFER.get());
        }
        if (OverworldUtils.inCave(player.blockPosition().getY())) {
            if (KillBoard.INSTANCE.isDefeated(GoblinArmyGameEvent.KEY)) {
                candidates.add(NpcEntities.GOBLIN_TINKERER.get());
            }
            if (ModUtils.isHardmode()) candidates.add(NpcEntities.WIZARD.get());
        }
        candidates.removeIf(type -> !DevelopmentSpawnPolicy.allowsAutomaticSpawn(type) || isNPCUnlocked(type) || isNpcAliveAnywhere(type));
        if (!candidates.isEmpty()) {
            trySpawnUndergroundNPC(player, candidates.get(player.getRandom().nextInt(candidates.size())));
        }
    }

    private void trySpawnUndergroundNPC(ServerPlayer player, EntityType<? extends BaseNPC> type) {
        ServerLevel level = player.serverLevel();
        boolean rescue = RescueEncounter.isUndergroundVisitor(type);
        if (!rescue && (!DevelopmentSpawnPolicy.allowsAutomaticSpawn(type)
                || isNpcAlreadyPresent(level, player.blockPosition(), type) || player.getRandom().nextInt(8) != 0))
            return;
        BaseNPC npc = type.create(level);
        if (npc == null) return;
        boolean placed = rescue ? placeRescue(player, npc) : placeSkeletonMerchant(player, npc);
        if (!placed) return;
        npc.setShouldInteract(rescue);
        npc.setRegion(new Region(player.blockPosition()));
        level.addFreshEntity(npc);
    }

    /// 在水平 12～32 格、上下 8 格内按列寻找安全落脚点，要求存在通往玩家身边的步行路径。
    private static boolean placeRescue(ServerPlayer player, BaseNPC npc) {
        ServerLevel level = player.serverLevel();
        BlockPos origin = player.blockPosition();
        PathFinder finder = new PathFinder(new NPCWalkNodeEvaluator(), 512);
        PathNavigationRegion area = new PathNavigationRegion(level, origin.offset(-48, -16, -48), origin.offset(48, 16, 48));
        var random = player.getRandom();
        for (int attempt = 0; attempt < 32; attempt++) {
            int x = random.nextInt(-32, 33);
            int z = random.nextInt(-32, 33);
            if (x * x + z * z < 12 * 12 || x * x + z * z > 32 * 32) continue;
            if (!level.isLoaded(origin.offset(x, 0, z))) continue;
            for (int y = 8; y >= -8; y--) {
                BlockPos candidate = origin.offset(x, y, z);
                if (level.canSeeSky(candidate) || !isSafeSpawnLocation(level, candidate, npc)
                        || level.getBlockState(candidate.below()).is(Blocks.MAGMA_BLOCK)) continue;
                if (npc.getType() == NpcEntities.GOLFER.get() ? !OverworldUtils.isDesert(level.getBiome(candidate))
                        : !OverworldUtils.inCave(candidate.getY())) continue;
                npc.setPos(candidate.getBottomCenter());
                npc.setOnGround(true);
                var path = finder.findPath(area, npc, Set.of(origin), 48, 1, 1);
                if (path != null && path.canReach()) return true;
            }
        }
        return false;
    }

    private static boolean placeSkeletonMerchant(ServerPlayer player, BaseNPC npc) {
        ServerLevel level = player.serverLevel();
        BlockPos origin = player.blockPosition();
        var random = player.getRandom();
        for (int attempt = 0; attempt < 32; attempt++) {
            BlockPos candidate = origin.offset(random.nextInt(-20, 21), random.nextInt(-6, 7), random.nextInt(-20, 21));
            if (!level.isLoaded(candidate) || candidate.distSqr(origin) < 64 || level.canSeeSky(candidate)
                    || !level.getFluidState(candidate).isEmpty()
                    || !level.getBlockState(candidate.below()).isFaceSturdy(level, candidate.below(), Direction.UP))
                continue;
            npc.setPos(candidate.getBottomCenter());
            if (level.noCollision(npc)) return true;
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

    private static long nextOldManArrival(long now) {
        // 泰拉 06:30 比 04:30 日出晚两小时，对应 Minecraft 的 2000 刻。
        long nextDawn = now + 24000 - Math.floorMod(now - LibDateUtils._04$30, 24000);
        return nextDawn + 2000;
    }

    /// 机械师获救后随普通居民回归，地牢里只生成待救的机械师。
    private boolean trySpawnMechanic(ServerPlayer player) {
        if (isNPCUnlocked(NpcEntities.MECHANIC.get())) return false;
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
                                && !isNpcNearby(level, offset, NpcEntities.MECHANIC.get(), NPC_PRESENCE_CHECK_RADIUS)
                        ) {
                            BaseNPC npc = NpcEntities.MECHANIC.get().create(level);
                            if (npc == null) return false;
                            npc.setPos(offset.getBottomCenter());
                            npc.setRegion(npcRegion);
                            npc.setShouldInteract(true);
                            if (!level.noCollision(npc) || !level.addFreshEntity(npc))
                                return false;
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

        public static long convertChunk2Region(long packed) {
            return ChunkPos.asLong(convertChunk2Region(ChunkPos.getX(packed)), convertChunk2Region(ChunkPos.getZ(packed)));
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

    /// 老人和骷髅王共用同一座地牢的重生时间。
    private static final class DungeonResident {
        private @Nullable UUID oldMan;
        private @Nullable UUID skeletron;
        private long respawnAfter;
    }
}
