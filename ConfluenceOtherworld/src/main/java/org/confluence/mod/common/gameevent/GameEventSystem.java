package org.confluence.mod.common.gameevent;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.random.WeightedRandomList;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModLoader;
import net.neoforged.neoforge.common.NeoForge;
import org.confluence.lib.common.data.saved.IGlobalData;
import org.confluence.lib.util.LibMathUtils;
import org.confluence.lib.util.LibUtils;
import org.confluence.lib.util.NaturalSpawnerUtils;
import org.confluence.mod.Confluence;
import org.confluence.mod.api.event.gameevent.CustomGameEventRegisterEvent;
import org.confluence.mod.api.event.gameevent.GameEventStateChangedEvent;
import org.confluence.mod.common.data.saved.KillBoard;
import org.confluence.mod.common.entity.monster.Scutlix;
import org.confluence.mod.common.init.entity.DevelopmentSpawnPolicy;
import org.confluence.mod.network.s2c.GameEventSyncPacketS2C;
import org.jetbrains.annotations.Nullable;

import java.util.*;

public enum GameEventSystem implements IGlobalData {
    INSTANCE;
    public static final ResourceKey<GameEvent> ALL_EVENT_KEY = GameEvent.createKey(Confluence.asResource("all_event"));

    /// 已注册的入侵事件，包含通过模组事件总线注册的入侵。
    public static final Map<ResourceKey<? extends GameEvent>, GameEvent> INVASION_EVENTS = Collections.unmodifiableMap(Util.make(
            new Reference2ObjectOpenHashMap<ResourceKey<? extends GameEvent>, GameEvent>(), map -> {
                for (GameEvent event : INSTANCE.getAllEventInstances()) {
                    if (event.isInvasion()) map.put(event.key(), event);
                }
            }
    ));

    private final Map<ResourceKey<? extends GameEvent>, GameEvent> events = registerEvents();
    private transient int startedEventAmount;
    private transient int startedNonEnvEventAmount;
    private transient boolean anyWindPushedEvent;

    public void syncAll(ServerPlayer player) {
        List<ResourceKey<? extends GameEvent>> started = new ArrayList<>(events.size());
        for (GameEvent event : getAllEventInstances()) {
            if (event.started()) {
                started.add(event.key());
            }
        }
        GameEventSyncPacketS2C.sentToClient(player, true, started);
        GoblinArmyGameEvent.INSTANCE.syncProgress();
    }

    public void clearAll(ServerPlayer player) {
        GameEventSyncPacketS2C.sentToClient(player, false, ALL_EVENT_KEY);
    }

    public void open(MinecraftServer server) {
        for (GameEvent event : getAllEventInstances()) {
            event.open(server);
        }
    }

    public void close(MinecraftServer server) {
        for (GameEvent event : getAllEventInstances()) {
            event.close(server);
        }
    }

    public void tick() {
        for (GameEvent event : getAllEventInstances()) {
            event.tick();
            boolean running = event.started();
            if (running && event.canEnd()) {
                event.onEnd();
            } else if (!running && event.canStart()) {
                event.onStart();
            }
            if (running == event.started()) continue;

            // 监听器在回调中查询数量时，应看到本次变更后的状态。
            getStartedEventAmount(false, true);
            if (running && event.completedSuccessfully()) KillBoard.INSTANCE.defeat(event.key());
            GameEventSyncPacketS2C.sendToAll(!running, event.key());
            NeoForge.EVENT_BUS.post(new GameEventStateChangedEvent(event, !running));
        }
        getStartedEventAmount(false, true);
    }

    /// 实体受风的唯一入口。
    ///
    /// **风系统本身不产生任何实体推力**：无论风速多大，平时实体都不受影响。
    /// 只有沙尘暴、暴风雪这类实现了 {@link WindPushedEvent} 的事件激活期间才会逐实体结算。
    ///
    /// @see WindPushedEvent
    public void pushEventWind(Entity entity) {
        // 平时（含大风天）第一行就返回：风不影响实体，只有沙尘暴/暴风雪激活时才会走到下面
        if (!anyWindPushedEvent) return;
        for (GameEvent event : events.values()) {
            if (event instanceof WindPushedEvent pushed && event.started()) {
                pushed.pushWindOn(entity);
                return; // 同一时刻只允许一个风推事件（沙尘暴与暴风雪互斥：沙漠 vs 雪原）
            }
        }
    }

    public void countKilled(LivingEntity living) {
        for (GameEvent event : getAllEventInstances()) {
            event.countKilled(living);
        }
    }

    @SuppressWarnings("unchecked")
    public @Nullable <E extends GameEvent> E getEventInstance(ResourceKey<E> key) {
        return (E) events.get(key);
    }

    public boolean isEventStarted(ResourceKey<? extends GameEvent> key) {
        GameEvent event = getEventInstance(key);
        return event != null && event.started();
    }

    /// 返回只读的世界事件集合，事件本身仍由服务端更新。
    public Collection<GameEvent> getAllEventInstances() {
        return events.values();
    }

    /// 返回只读注册表。新增事件请监听 [CustomGameEventRegisterEvent]。
    public Map<ResourceKey<? extends GameEvent>, GameEvent> getEvents() {
        return events;
    }

    /// 获取正在运行的事件数量
    ///
    /// @param nonEnv 非环境事件
    /// @param reCal  重新计数
    /// @return 数量
    public int getStartedEventAmount(boolean nonEnv, boolean reCal) {
        if (reCal) {
            int started = 0;
            int nonEnvA = 0;
            boolean wind = false;
            for (GameEvent event : getAllEventInstances()) {
                if (event.started()) {
                    ++started;
                    if (event instanceof WindPushedEvent) wind = true;
                    if (event.isNonEnvEvent()) {
                        ++nonEnvA;
                    }
                }
            }
            this.startedEventAmount = started;
            this.startedNonEnvEventAmount = nonEnvA;
            this.anyWindPushedEvent = wind;
        }
        return nonEnv ? startedNonEnvEventAmount : startedEventAmount;
    }

    @Override
    public void decode(CompoundTag tag) {
        for (Map.Entry<ResourceKey<? extends GameEvent>, GameEvent> entry : events.entrySet()) {
            entry.getValue().decode(tag.getCompound(entry.getKey().location().toString()));
        }
    }

    @Override
    public void encode(CompoundTag tag) {
        for (Map.Entry<ResourceKey<? extends GameEvent>, GameEvent> entry : events.entrySet()) {
            CompoundTag nbt = new CompoundTag();
            entry.getValue().encode(nbt);
            tag.put(entry.getKey().location().toString(), nbt);
        }
    }

    @Override
    public String serializeKey() {
        return "confluence:game_event_system";
    }

    public static boolean isInvasionEvent(ResourceKey<? extends GameEvent> key) {
        return INVASION_EVENTS.containsKey(key);
    }

    public static boolean anyInvasionStarted() {
        for (GameEvent event : INVASION_EVENTS.values()) {
            if (event.started()) {
                return true;
            }
        }
        return false;
    }

    public static void removeUnTracked(Set<Entity> spawned, ServerLevel level) {
        spawned.removeIf(entity -> {
            ChunkPos pos = entity.chunkPosition();
            if (!LibUtils.hasChunk(level, pos.x, pos.z)) {
                entity.discard();
                return true;
            }
            return entity.isRemoved();
        });
    }

    public static int customSpawner(
            GameEvent event,
            ServerLevel level,
            Set<Entity> spawned,
            int base,
            int perPlayer,
            float intervalFactor,
            WeightedRandomList<MobSpawnSettings.SpawnerData> spawnerDataList,
            String entityTag,
            boolean setTarget
    ) {
        Long2ObjectMap<NaturalSpawnerUtils.ChunkSpawnData> map = NaturalSpawnerUtils.getDimensionChunkSpawnData(level.dimension());
        if (map == null) {
            event.forceEnd();
            return 0;
        }
        removeUnTracked(spawned, level);
        List<ServerPlayer> players = level.players();
        if (spawned.size() >= base + players.size() * perPlayer) return 0;
        int last = spawned.size();
        for (ServerPlayer player : players) {
            NaturalSpawnerUtils.ChunkSpawnData data = map.getOrDefault(player.chunkPosition().toLong(), NaturalSpawnerUtils.ChunkSpawnData.DEFAULT);
            double speed = data.speedMultiplier();
            if (speed <= 0) continue;
            int interval = Mth.floor(20 * intervalFactor / speed);
            if (level.random.nextInt(interval) != 0) continue;
            Optional<MobSpawnSettings.SpawnerData> random = spawnerDataList.getRandom(level.random);
            if (random.isEmpty()) continue;
            Vec3 position = player.position();
            MobSpawnSettings.SpawnerData spawnerData = random.get();
            if (!DevelopmentSpawnPolicy.allowsAutomaticSpawn(spawnerData.type)) continue;
            int count = data.getCount(level.random.nextIntBetweenInclusive(spawnerData.minCount, spawnerData.maxCount));
            for (int j = 0; j < count; j++) {
                if (!event.canSpawnEntity(level, spawnerData.type)) break;
                double x = LibMathUtils.randomFromTo(level.random, position.x, 24, 32);
                double z = LibMathUtils.randomFromTo(level.random, position.z, 24, 32);
                int cx = SectionPos.blockToSectionCoord(x);
                int cz = SectionPos.blockToSectionCoord(z);
                if (!LibUtils.hasChunk(level, cx, cz)) {
                    continue;
                }
                BlockPos pos = NaturalSpawner.getTopNonCollidingPos(level, spawnerData.type, Mth.floor(x), Mth.floor(z));
                Entity entity = spawnerData.type.spawn(level, pos, MobSpawnType.EVENT);
                if (entity != null) {
                    if (entity instanceof Scutlix scutlix && !scutlix.ensureRider(level)) {
                        entity.getPassengers().forEach(Entity::discard);
                        entity.discard();
                        continue;
                    }
                    entity.getSelfAndPassengers().forEach(member -> {
                        member.addTag(entityTag);
                        spawned.add(member);
                        if (setTarget && member instanceof Mob mob && player.canBeSeenAsEnemy()) mob.setTarget(player);
                    });
                }
            }
        }
        return spawned.size() - last;
    }

    private static Map<ResourceKey<? extends GameEvent>, GameEvent> registerEvents() {
        Map<ResourceKey<? extends GameEvent>, GameEvent> map = new Reference2ObjectOpenHashMap<>();
        map.put(SlimeRainGameEvent.KEY, SlimeRainGameEvent.INSTANCE);
        map.put(BloodMoonGameEvent.KEY, BloodMoonGameEvent.INSTANCE);
        map.put(GoblinArmyGameEvent.KEY, GoblinArmyGameEvent.INSTANCE);
        map.put(MeteorShowerGameEvent.KEY, MeteorShowerGameEvent.INSTANCE);
        map.put(LanternNightGameEvent.KEY, LanternNightGameEvent.INSTANCE);
        map.put(SpecificMoonGameEvent.KEY, SpecificMoonGameEvent.INSTANCE);
        map.put(EliteRaidGameEvent.KEY, EliteRaidGameEvent.INSTANCE);
        map.put(FrostLegionGameEvent.KEY, FrostLegionGameEvent.INSTANCE);
        map.put(FrostMoonGameEvent.KEY, FrostMoonGameEvent.INSTANCE);
        map.put(PumpkinMoonGameEvent.KEY, PumpkinMoonGameEvent.INSTANCE);
        map.put(BoulderRainGameEvent.KEY, BoulderRainGameEvent.INSTANCE);
        map.put(WindyDayGameEvent.KEY, WindyDayGameEvent.INSTANCE);
        map.put(BlizzardGameEvent.KEY, BlizzardGameEvent.INSTANCE);
        if (Confluence.UNRELEASED_EVENTS) {
            map.put(PirateInvasionGameEvent.KEY, PirateInvasionGameEvent.INSTANCE);
            map.put(SandstormGameEvent.KEY, SandstormGameEvent.INSTANCE);
            map.put(PartyGameEvent.KEY, PartyGameEvent.INSTANCE);
        }
        ModLoader.postEvent(new CustomGameEventRegisterEvent(map));
        return Collections.unmodifiableMap(map);
    }
}
