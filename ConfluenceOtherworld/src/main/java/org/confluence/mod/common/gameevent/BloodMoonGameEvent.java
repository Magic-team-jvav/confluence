package org.confluence.mod.common.gameevent;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.random.SimpleWeightedRandomList;
import net.minecraft.util.random.WeightedRandomList;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.level.CustomSpawner;
import net.minecraft.world.level.biome.MobSpawnSettings;
import org.confluence.lib.color.GlobalColors;
import org.confluence.lib.util.LibDateUtils;
import org.confluence.mod.Confluence;
import org.confluence.mod.api.event.gameevent.GameEventSpawnerDataModificationEvent;
import org.confluence.mod.common.ModCommonConfigs;
import org.confluence.mod.common.data.MoonPhase;
import org.confluence.mod.common.data.spawner.BossDelaySpawner;
import org.confluence.mod.common.entity.fishing.FishingSession;
import org.confluence.mod.common.entity.npc.TownSlimeNPC;
import org.confluence.mod.common.init.entity.BossEntities;
import org.confluence.mod.common.init.entity.DevelopmentSpawnPolicy;
import org.confluence.mod.common.init.entity.MonsterEntities;
import org.confluence.mod.common.init.entity.NpcEntities;
import org.confluence.mod.common.init.item.FishingPoleItems;
import org.confluence.mod.util.AchievementUtils;
import org.confluence.mod.util.ModUtils;
import org.confluence.mod.util.OverworldUtils;
import org.jetbrains.annotations.Nullable;
import org.mesdag.portlib.event.PortEventHandler;

import java.util.HashSet;
import java.util.Set;

public enum BloodMoonGameEvent implements GameEvent {
    INSTANCE;
    public static final ResourceKey<BloodMoonGameEvent> KEY = GameEvent.createKey(Confluence.asResource("blood_moon"));
    public static final String ENTITY_TAG = "spawn_during_blood_moon";

    private transient MinecraftServer server;
    private transient ServerLevel level;
    private transient boolean forceStart;
    private transient boolean forceEnd;
    private transient final Set<Entity> spawned = new HashSet<>();
    private transient WeightedRandomList<MobSpawnSettings.SpawnerData> spawnerData = WeightedRandomList.create();
    private boolean started;

    public final CustomSpawner spawner = (level, spawnEnemies, spawnFriendlies) -> {
        if (!started || !spawnEnemies) return 0;
        return GameEventSystem.customSpawner(this, level, spawned,
                ModCommonConfigs.BLOOD_MOON_EVENT_MAX_ENEMIES_BASE.get(),
                ModCommonConfigs.BLOOD_MOON_EVENT_MAX_ENEMIES_PER_PLAYER.get(),
                ModCommonConfigs.BLOOD_MOON_EVENT_SPAWN_ENEMIES_INTERVAL_FACTOR.get().floatValue(),
                spawnerData, ENTITY_TAG, true);
    };

    /// 血月夜晚在水中收竿时尝试捕获生物。任务鱼优先级和物品结算由收竿流程处理。
    ///
    /// @param player  收竿的服务端玩家
    /// @param hook    用于检查水体和确定生成位置的浮标
    /// @param session 本次抛竿会话，未建立会话时按普通鱼竿计算
    /// @return 成功生成生物时返回 true，失败时保留原渔获
    public boolean tryCatchMob(ServerPlayer player, FishingHook hook, @Nullable FishingSession session) {
        if (!started() || LibDateUtils.isDay(player.level()) || !hook.getInBlockState().getFluidState().is(FluidTags.WATER))
            return false;
        boolean chumCaster = session != null && session.rod().is(FishingPoleItems.CHUM_CASTER.get());
        if (player.getRandom().nextInt(chumCaster ? 3 : 6) != 0) return false;
        // 尚未解锁的暴躁史莱姆占生物捕获的 1/5；已解锁时继续选择敌怪。
        if (player.getRandom().nextInt(5) == 0) {
            TownSlimeNPC slime = TownSlimeNPC.unlock(player.serverLevel(), NpcEntities.SURLY_SLIME.get(), hook.position());
            if (slime != null) {
                slime.setDeltaMovement(player.position().subtract(slime.position()).normalize().scale(0.4));
                return true;
            }
        }
        // 血月垂钓按已开放的敌怪权重抽取，缺少的条目不占空签。
        var candidates = SimpleWeightedRandomList.<EntityType<? extends Mob>>builder();
        var eyeFish = MonsterEntities.WANDERING_EYE_FISH.get();
        var merman = MonsterEntities.ZOMBIE_MERMAN.get();
        if (DevelopmentSpawnPolicy.allowsAutomaticSpawn(eyeFish)) candidates.add(eyeFish, 9);
        if (DevelopmentSpawnPolicy.allowsAutomaticSpawn(merman)) candidates.add(merman, 9);
        if (ModUtils.isHardmode()) {
            candidates.add(MonsterEntities.HEMOGOBLIN_SHARK.get(), 9);
            candidates.add(MonsterEntities.DREADNAUTILUS.get(), 4);
            // TODO 血鳗鱼接入后增加权重 9，完整池为 9:9:9:9:4。
        }
        var type = candidates.build().getRandomValue(player.getRandom()).orElse(null);
        if (type == null) return false;
        var enemy = type.spawn(player.serverLevel(), hook.blockPosition(), MobSpawnType.EVENT);
        if (enemy == null) return false;
        enemy.setTarget(player);
        enemy.setDeltaMovement(player.position().subtract(enemy.position()).normalize().scale(0.35));
        return true;
    }

    @Override
    public void open(MinecraftServer server) {
        this.server = server;
        this.level = OverworldUtils.getLevel(server);
        this.spawnerData = PortEventHandler.postEventWithReturn(new GameEventSpawnerDataModificationEvent(KEY, level,
                new MobSpawnSettings.SpawnerData(MonsterEntities.DRIPPLER.get(), 150, 1, 1),
                new MobSpawnSettings.SpawnerData(MonsterEntities.BLOOD_ZOMBIE.get(), 420, 1, 1)
        )).create();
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
    public void tick() {}

    @Override
    public boolean canStart() {
        if (forceStart) {
            return true;
        }
        if (LibDateUtils.getDayTime(level) == LibDateUtils._19$30 &&
                !MoonPhase.NEW_MOON.match(level) &&
                !BossDelaySpawner.INSTANCE.hasSameTypeInQueue(BossEntities.EYE_OF_CTHULHU.get())
        ) {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                if (player.getMaxHealth() >= ModCommonConfigs.BLOOD_MOON_EVENT_REQUIRED_PLAYER_MAX_HEALTH.get() &&
                        player.getArmorValue() >= ModCommonConfigs.BLOOD_MOON_EVENT_REQUIRED_PLAYER_ARMOR.get() &&
                        level.random.nextInt(ModCommonConfigs.BLOOD_MOON_EVENT_INVERT_CHANCE.get()) == 0
                ) {
                    return true;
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
        return LibDateUtils.isWithinDayTime(LibDateUtils._04$30, LibDateUtils._19$30, level);
    }

    @Override
    public void onStart() {
        this.started = true;
        this.forceStart = false;
        Component component = Component.translatable("message.confluence.blood_moon.start").withColor(GlobalColors.MESSAGE.get());
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            player.sendSystemMessage(component);
        }
    }

    @Override
    public void onEnd() {
        this.started = false;
        this.forceEnd = false;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            AchievementUtils.awardAchievement(player, "bloodbath");
        }
        for (Entity entity : spawned) {
            entity.discard();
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
        if (LibDateUtils.isWithinDayTime(LibDateUtils._19$30, LibDateUtils._04$30, level)) {
            this.forceStart = true;
            return true;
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
    }

    @Override
    public void encode(CompoundTag tag) {
        tag.putBoolean("Started", started);
    }

    @Override
    public ResourceKey<BloodMoonGameEvent> key() {
        return KEY;
    }
}
