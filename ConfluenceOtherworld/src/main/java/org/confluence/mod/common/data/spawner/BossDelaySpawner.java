package org.confluence.mod.common.data.spawner;

import net.minecraft.Util;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Tuple;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.AABB;
import org.confluence.lib.api.entity.Boss;
import org.confluence.lib.color.GlobalColors;
import org.confluence.lib.util.LibDateUtils;
import org.confluence.lib.util.ReturnException;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.ModCommonConfigs;
import org.confluence.mod.common.data.saved.ConfluenceData;
import org.confluence.mod.common.data.saved.KillBoard;
import org.confluence.mod.common.entity.boss.BaseBoss;
import org.confluence.mod.common.entity.boss.EyeOfCthulhu;
import org.confluence.mod.common.entity.boss.TwinEyeEncounter;
import org.confluence.mod.common.entity.npc.BaseNPC;
import org.confluence.mod.common.gameevent.BloodMoonGameEvent;
import org.confluence.mod.common.gameevent.GameEventSystem;
import org.confluence.mod.common.gameevent.LanternNightGameEvent;
import org.confluence.mod.common.init.ModSecretSeeds;
import org.confluence.mod.common.init.entity.BossEntities;
import org.confluence.mod.util.ModUtils;
import org.confluence.mod.util.OverworldUtils;

import java.util.*;
import java.util.function.Consumer;
import java.util.function.ToIntFunction;

public enum BossDelaySpawner {
    INSTANCE;
    public static final int SUCCESS = 0;
    public static final int CONTINUE = -1;
    public static final int CANCEL = -2;
    public static final ResourceLocation MECH_SPAWN_ID = Confluence.asResource("mech");
    private final LinkedHashMap<ResourceLocation, Delayed> bossQueue = new LinkedHashMap<>();

    public void tick(ServerLevel level) {
        if (bossQueue.isEmpty()) return;
        Iterator<Map.Entry<ResourceLocation, Delayed>> iterator = bossQueue.entrySet().iterator();
        while (iterator.hasNext()) l:{
            Delayed delayed = iterator.next().getValue();
            if (--delayed.delay >= 0) continue;
            for (ServerPlayer player : level.players()) {
                int state = delayed.predicate.applyAsInt(player);
                if (state == SUCCESS) {
                    delayed.spawner.accept(player);
                    iterator.remove();
                    break l;
                } else if (state == CANCEL) {
                    iterator.remove();
                    break l;
                } else if (state != CONTINUE) {
                    delayed.delay = state;
                    break l;
                }
            }
            iterator.remove();
        }
    }

    /// @param predicate 等于[BossDelaySpawner#SUCCESS]时成功,等于[BossDelaySpawner#CONTINUE]时跳过该玩家,等于[BossDelaySpawner#CANCEL]时取消生成,大于0时设置下次检测延时
    public void pushBoss(int delay, EntityType<? extends BaseBoss> boss, ToIntFunction<ServerPlayer> predicate) {
        push(BuiltInRegistries.ENTITY_TYPE.getKey(boss), new Delayed(delay, predicate, player -> ModUtils.summonBoss(player.serverLevel(), player.blockPosition(), boss.create(player.level()))));
    }

    private void push(ResourceLocation id, Delayed delayed) {
        if (bossQueue.size() == 8) {
            Iterator<Map.Entry<ResourceLocation, Delayed>> iterator = bossQueue.entrySet().iterator();
            if (iterator.hasNext()) {
                iterator.next();
                iterator.remove();
            }
        }
        bossQueue.put(id, delayed);
    }

    public boolean hasSameTypeInQueue(EntityType<?> type) {
        return bossQueue.containsKey(BuiltInRegistries.ENTITY_TYPE.getKey(type));
    }

    public boolean hasSameTypeInQueue(ResourceLocation id) {
        return bossQueue.containsKey(id);
    }

    public void clear() {
        bossQueue.clear();
    }

    public static boolean spawnEyeOfCthulhu(ServerLevel level) {
        if (!ModCommonConfigs.EYE_OF_CTHULHU_NATURE_SPAWNING.get()) return false;
        /// 必须用实时状态判定：事件系统里的计数是「上一 tick 的快照」，
        /// 会漏掉本 tick 内刚启动的事件，从而在血月/灯笼夜的同一夜里把 EoC 也排进队列。
        if (GameEventSystem.INSTANCE.getStartedEventAmount(true, true) > 0) return false;
        if (LanternNightGameEvent.INSTANCE.started()) return false;
        if (BloodMoonGameEvent.INSTANCE.started()) return false;
        EntityType<EyeOfCthulhu> type = BossEntities.EYE_OF_CTHULHU.get();
        if (KillBoard.INSTANCE.isDefeated(type) || INSTANCE.hasSameTypeInQueue(type)) {
            return false;
        }
        if (!Boss.noBossInWorld(level)) return false;
        for (ServerPlayer player : level.players()) {
            // 天空之岛把自然生成概率从 1/3 降到 1/10。
            float chance = ModSecretSeeds.SKYBLOCK.match(level) ? 0.1F : 0.3333F;
            if (!eyeOfCthulhuChecker(player) || level.random.nextFloat() >= chance) {
                continue;
            }
            INSTANCE.pushBoss(1350, BossEntities.EYE_OF_CTHULHU.get(), player1 -> {
                // 天亮了说明这一夜已经过去，本次自然生成作废，避免残留队列一直压着后续夜晚的血月
                if (LibDateUtils.isDay(player1.level())) return CANCEL;
                if (OverworldUtils.belowSurface(player1.getY()) || !eyeOfCthulhuChecker(player1)) {
                    return 20;
                }
                return SUCCESS;
            });
            level.getServer().getPlayerList().broadcastSystemMessage(
                    Component.translatable("event.confluence.eye_of_cthulhu").withColor(GlobalColors.MESSAGE.get()),
                    false
            );
            return true;
        }
        return false;
    }

    public static boolean eyeOfCthulhuChecker(ServerPlayer player) {
        if (player.getMaxHealth() < 40 || player.getArmorValue() < 10) return false;
        NPCSpawner.Region region = NPCSpawner.getNpcSpawnRegion(player);
        if (NPCSpawner.INSTANCE.getAliveNpcCount(region, type -> true) < 4) {
            return false; // todo 骷髅商人不计入
        }
        return true;
    }

    public static void spawnDeerClops(ServerLevel level) {
        if (!ModCommonConfigs.DEERCLOPS_NATURE_SPAWNING.get()) return;
        if (!level.isRaining()) return;
        if (INSTANCE.hasSameTypeInQueue(BossEntities.DEERCLOPS.get())) return;
        if (!Boss.noBossInWorld(level)) return;
        for (ServerPlayer player : level.players()) {
            if (!deerclopsChecker(player)) continue;
            INSTANCE.pushBoss(0, BossEntities.DEERCLOPS.get(), player1 ->
                    deerclopsChecker(player1)
                            ? SUCCESS
                            : CONTINUE
            );
            break;
        }
    }

    public static boolean deerclopsChecker(ServerPlayer player) {
        if (OverworldUtils.belowSurface(player.getY())) return false;
        if (player.getMaxHealth() < 40 && player.getArmorValue() < 9) return false;
        ServerLevel level = player.serverLevel();
        if (!OverworldUtils.isSnowy(level.getBiome(player.blockPosition()))) return false;
        int amount = GameEventSystem.INSTANCE.getStartedEventAmount(true, false);
        if (amount != 0 && (amount != 1 || !BloodMoonGameEvent.INSTANCE.started())) {
            return false;
        }
        try {
            level.getEntities().get(new AABB(player.blockPosition()).inflate(80), entity -> {
                if (entity instanceof BaseNPC) {
                    throw new ReturnException();
                }
            });
        } catch (Exception ignored) {
            return false;
        }
        return true;
    }

    public static void spawnMech(ServerLevel level) {
        if (!ModCommonConfigs.MECH_NATURE_SPAWNING.get()) return;
        if (!ModUtils.isHardmode()) return;
        if (LanternNightGameEvent.INSTANCE.started()) return;
        if (INSTANCE.hasSameTypeInQueue(MECH_SPAWN_ID)) return;
        if (!Boss.noBossInWorld(level)) return;
        if (ConfluenceData.get(level).getEvilBrokenCount() <= 0) return;
        List<Tuple<Consumer<ServerPlayer>, String>> list = new ArrayList<>();
        if (!KillBoard.INSTANCE.isTwinsDefeated()) {
            list.add(new Tuple<>(
                    player -> TwinEyeEncounter.summon(player.serverLevel(), ModUtils.getBossSpawnPosition(player.serverLevel(), player.blockPosition(), true), player),
                    "the_twins"
            ));
        }
        if (!KillBoard.INSTANCE.isDefeated(BossEntities.THE_DESTROYER.get())) {
            list.add(new Tuple<>(
                    player -> ModUtils.summonBoss(player.serverLevel(), player.blockPosition(), BossEntities.THE_DESTROYER.get().create(player.level())),
                    "the_destroyer"
            ));
        }
        if (!KillBoard.INSTANCE.isDefeated(BossEntities.SKELETRON_PRIME.get())) {
            list.add(new Tuple<>(
                    player -> ModUtils.summonBoss(player.serverLevel(), player.blockPosition(), BossEntities.SKELETRON_PRIME.get().create(player.level())),
                    "skeletron_prime"
            ));
        }
        if (list.isEmpty()) return;
        if (level.random.nextInt(10) != 0) return;
        for (ServerPlayer player : level.players()) {
            if (OverworldUtils.belowSurface(player.getY())) continue;
            int delay = LibDateUtils.getDayTime(20, 51) - LibDateUtils._19$30;
            Tuple<Consumer<ServerPlayer>, String> tuple = Util.getRandom(list, level.random);
            INSTANCE.push(MECH_SPAWN_ID, new Delayed(delay, player1 -> {
                if (LibDateUtils.isDay(player1.level()) || OverworldUtils.belowSurface(player1.getY())) {
                    return CANCEL;
                }
                return SUCCESS;
            }, tuple.getA()));
            level.getServer().getPlayerList().broadcastSystemMessage(
                    Component.translatable("event.confluence." + tuple.getB()).withColor(GlobalColors.MESSAGE.get()),
                    false
            );
            break;
        }
    }

    static class Delayed {
        int delay;
        final ToIntFunction<ServerPlayer> predicate;
        final Consumer<ServerPlayer> spawner;

        Delayed(int delay, ToIntFunction<ServerPlayer> predicate, Consumer<ServerPlayer> spawner) {
            this.delay = delay;
            this.predicate = predicate;
            this.spawner = spawner;
        }
    }
}
