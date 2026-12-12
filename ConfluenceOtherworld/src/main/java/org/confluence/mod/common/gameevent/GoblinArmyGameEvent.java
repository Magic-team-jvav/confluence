package org.confluence.mod.common.gameevent;

import com.google.common.collect.Lists;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.random.WeightedRandomList;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.CustomSpawner;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.neoforged.neoforge.common.NeoForge;
import org.confluence.lib.color.GlobalColors;
import org.confluence.lib.util.LibDateUtils;
import org.confluence.mod.Confluence;
import org.confluence.mod.api.event.gameevent.GameEventSpawnerDataModificationEvent;
import org.confluence.mod.common.ModCommonConfigs;
import org.confluence.mod.common.data.saved.ConfluenceData;
import org.confluence.mod.common.data.saved.KillBoard;
import org.confluence.mod.common.init.entity.MonsterEntities;
import org.confluence.mod.network.s2c.GoblinArmyProgressPacketS2C;
import org.confluence.mod.util.AchievementUtils;
import org.confluence.mod.util.ModUtils;
import org.confluence.mod.util.OverworldUtils;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public enum GoblinArmyGameEvent implements GameEvent {
    INSTANCE;
    public static final ResourceKey<GoblinArmyGameEvent> KEY = GameEvent.createKey(Confluence.asResource("goblin_army"));
    public static final String ENTITY_TAG = "spawn_during_goblin_army";

    private transient MinecraftServer server;
    private transient ServerLevel level;
    private transient boolean forceStart;
    private transient boolean forceEnd;
    private transient final Set<Entity> spawned = new HashSet<>();
    private transient WeightedRandomList<MobSpawnSettings.SpawnerData> spawnerData = WeightedRandomList.create();
    private boolean started;
    private int ready;
    private int killed;
    private int required;
    private transient float progressO;

    public final CustomSpawner spawner = (level, spawnEnemies, spawnFriendlies) -> {
        if (!started || ready != -1 || !spawnEnemies) return 0;
        return GameEventSystem.customSpawner(this, level, spawned,
                ModCommonConfigs.GOBLIN_ARMY_EVENT_MAX_ENEMIES_BASE.get(),
                ModCommonConfigs.GOBLIN_ARMY_EVENT_MAX_ENEMIES_PER_PLAYER.get(),
                ModCommonConfigs.GOBLIN_ARMY_EVENT_SPAWN_ENEMIES_INTERVAL_FACTOR.get().floatValue(),
                spawnerData, ENTITY_TAG, true);
    };

    @Override
    public void open(MinecraftServer server) {
        this.server = server;
        this.level = OverworldUtils.getLevel(server);
        List<MobSpawnSettings.SpawnerData> entries = Lists.newArrayList(
                new MobSpawnSettings.SpawnerData(MonsterEntities.GOBLIN_ARCHER.get(), 360, 2, 4),
                new MobSpawnSettings.SpawnerData(MonsterEntities.GOBLIN_PEON.get(), 480, 2, 3),
                new MobSpawnSettings.SpawnerData(MonsterEntities.GOBLIN_WARRIOR.get(), 360, 2, 3),
                new MobSpawnSettings.SpawnerData(MonsterEntities.GOBLIN_SORCERER.get(), 240, 1, 1),
                new MobSpawnSettings.SpawnerData(MonsterEntities.GOBLIN_THIEF.get(), 480, 2, 4),
                new MobSpawnSettings.SpawnerData(MonsterEntities.ANGER_GOBLIN.get(), 240, 1, 2)
        );
        if (ModUtils.isHardmode()) {
            entries.add(new MobSpawnSettings.SpawnerData(MonsterEntities.GOBLIN_WARLOCK.get(), 60, 1, 1));
        }
        this.spawnerData = NeoForge.EVENT_BUS.post(new GameEventSpawnerDataModificationEvent(KEY, level, entries.toArray(MobSpawnSettings.SpawnerData[]::new))).create();
    }

    @Override
    public void close(MinecraftServer server) {
        this.server = null;
        this.level = null;
        for (Entity entity : spawned) {
            entity.discard();
        }
        spawned.clear();
    }

    @Override
    public void tick() {
        if (!started) return;
        if (ready > 0) {
            --this.ready;
        } else if (ready != -1) {
            this.ready = -1;
            Component component = Component.translatable("message.confluence.goblin_army.start").withColor(GlobalColors.EVENT.get());
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                player.sendSystemMessage(component);
            }
        }
    }

    @Override
    public void countKilled(LivingEntity living) {
        if (started && living.getTags().contains(ENTITY_TAG)) {
            ++this.killed;
            float progress = (float) killed / required;
            if (progress - progressO > 0.01F) {
                this.progressO = progress;
                GoblinArmyProgressPacketS2C.sendToAll(progress);
            }
        }
    }

    public void syncProgress() {
        if (started) {
            GoblinArmyProgressPacketS2C.sendToAll(progressO);
        }
    }

    @Override
    public boolean canStart() {
        if (forceStart) {
            return true;
        }
        if (LibDateUtils.getDayTime(level) == LibDateUtils._04$30 &&
                !LanternNightGameEvent.INSTANCE.started() &&
                !GameEventSystem.anyInvasionStarted() &&
                ConfluenceData.get(level).getEvilBrokenCount() > 0
        ) {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                if (player.getMaxHealth() >= ModCommonConfigs.GOBLIN_ARMY_EVENT_REQUIRED_PLAYER_MAX_HEALTH.get() &&
                        player.getArmorValue() >= ModCommonConfigs.GOBLIN_ARMY_EVENT_REQUIRED_PLAYER_ARMOR.get()
                ) {
                    int chance;
                    boolean hardmode = ModUtils.isHardmode();
                    if (KillBoard.INSTANCE.isDefeated(KEY)) {
                        if (hardmode) {
                            chance = ModCommonConfigs.GOBLIN_ARMY_EVENT_HARDMODE_DEFEATED_INVERT_CHANCE.get();
                        } else {
                            chance = ModCommonConfigs.GOBLIN_ARMY_EVENT_DEFEATED_INVERT_CHANCE.get();
                        }
                    } else {
                        if (hardmode) {
                            chance = ModCommonConfigs.GOBLIN_ARMY_EVENT_HARDMODE_INVERT_CHANCE.get();
                        } else {
                            chance = ModCommonConfigs.GOBLIN_ARMY_EVENT_INVERT_CHANCE.get();
                        }
                    }
                    return level.random.nextInt(chance) == 0;
                }
            }
        }
        return false;
    }

    @Override
    public boolean canEnd() {
        if (forceEnd) {
            return true;
        }
        return killed >= required;
    }

    @Override
    public void onStart() {
        open(server);
        this.started = true;
        this.forceStart = false;
        this.ready = 53 * 20;
        int count = 0;
        Component component = Component.translatable("message.confluence.goblin_army.ready").withColor(GlobalColors.EVENT.get());
        server.sendSystemMessage(component);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            player.sendSystemMessage(component);
            if (player.getMaxHealth() >= ModCommonConfigs.GOBLIN_ARMY_EVENT_REQUIRED_PLAYER_MAX_HEALTH.get()) {
                ++count;
            }
        }
        this.required = ModCommonConfigs.GOBLIN_ARMY_EVENT_REQUIRED_KILL_COUNT_BASE.get() + Math.min(count, 255) * ModCommonConfigs.GOBLIN_ARMY_EVENT_REQUIRED_KILL_COUNT_PER_PLAYER.get();
    }

    @Override
    public void onEnd() {
        this.started = false;
        this.forceStart = false;
        this.killed = 0;
        Component component = Component.translatable("message.confluence.goblin_army.victory").withColor(GlobalColors.EVENT.get());
        server.sendSystemMessage(component);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            player.sendSystemMessage(component);
            AchievementUtils.awardAchievement(player, "goblin_punter");
        }
        spawned.clear();
    }

    @Override
    public boolean started() {
        return started;
    }

    @Override
    public boolean forceStart() {
        if (started) return false;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.getMaxHealth() >= ModCommonConfigs.GOBLIN_ARMY_EVENT_REQUIRED_PLAYER_MAX_HEALTH.get()) {
                this.forceStart = true;
                return true;
            }
        }
        return false;
    }

    @Override
    public void forceEnd() {
        if (started) {
            this.forceEnd = true;
        }
    }

    @Override
    public void decode(CompoundTag tag) {
        this.started = tag.getBoolean("Started");
        this.ready = tag.getInt("Ready");
        this.killed = tag.getInt("Killed");
        this.required = tag.getInt("Required");
    }

    @Override
    public void encode(CompoundTag tag) {
        tag.putBoolean("Started", started);
        tag.putInt("Ready", ready);
        tag.putInt("Killed", killed);
        tag.putInt("Required", required);
    }

    @Override
    public boolean isInvasion() {
        return true;
    }

    @Override
    public ResourceKey<GoblinArmyGameEvent> key() {
        return KEY;
    }
}
