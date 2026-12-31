package org.confluence.mod.common.event.game;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.confluence.lib.util.LibDateUtils;
import org.confluence.lib.util.TaskScheduler;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.attachment.*;
import org.confluence.mod.common.block.functional.network.PathService;
import org.confluence.mod.common.command.EnvironmentDebug;
import org.confluence.mod.common.data.saved.EnvironmentalMachines;
import org.confluence.mod.common.data.saved.HardmodeConvertor;
import org.confluence.mod.common.data.saved.MeteoriteTracker;
import org.confluence.mod.common.data.spawner.BossDelaySpawner;
import org.confluence.mod.common.data.spawner.NPCSpawner;
import org.confluence.mod.common.effect.beneficial.ElixirEffects;
import org.confluence.mod.common.enchantment.EnchantmentBehaviors;
import org.confluence.mod.common.entity.FallingStarItemEntity;
import org.confluence.mod.common.entity.mount.MountManager;
import org.confluence.mod.common.gameevent.GameEventSystem;
import org.confluence.mod.common.init.ModAttachmentTypes;
import org.confluence.mod.common.init.armor.ModArmorBonus;
import org.confluence.mod.common.item.axe.LucyTheAxe;
import org.confluence.mod.common.item.whip.FirecrackerItem;
import org.confluence.mod.common.item.whip.WhipSession;
import org.confluence.mod.common.particle.SummonerParticleData;
import org.confluence.mod.common.soulcerer.artifact.ArtifactEffects;
import org.confluence.mod.common.summoner.SummonerHelper;
import org.confluence.mod.common.wind.WindState;
import org.confluence.mod.common.worldgen.secret_seed.TheConstant;
import org.confluence.mod.common.worldgen.secret_seed.TooEasy;
import org.confluence.mod.common.worldgen.structure.DungeonStructure;
import org.confluence.mod.integration.ars_nouveau.ArsNouveauHelper;
import org.confluence.mod.integration.irons_spell.IronSpellHelper;
import org.confluence.mod.mixed.IServerPlayer;
import org.confluence.mod.mixed.Immunity;
import org.confluence.mod.network.s2c.WindSpeedPacketS2C;
import org.confluence.mod.util.*;

@EventBusSubscriber(modid = Confluence.MODID)
public final class TickEvents {
    @SubscribeEvent
    public static void levelTick$Post(LevelTickEvent.Post event) {
        ResourceKey<Level> dimension = event.getLevel().dimension();
        if (dimension == Level.END) {
            /// 客户端和服务端按各自世界时间更新潮位。
            VoidSeaHelper.tick(event.getLevel());
        }
        InfoData.tick(event);
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        SummonerParticleData.tick(level);
        FirecrackerItem.tickBlasts(event);
        EnvironmentalMachines.INSTANCE.tick(level);
        if (dimension != OverworldUtils.dimension()) return;
        int dayTime = LibDateUtils.getDayTime(level);
        /// 19:30 先把克苏鲁之眼的自然生成排队结算掉，再跑事件系统。
        /// 否则同一 tick 里血月先判定（此时 EoC 队列还是空的），随后 EoC 才入队，
        /// 而事件系统的计数又漏掉「本 tick 刚启动的事件」，导致同一夜既血月又刷 EoC。
        if (dayTime == LibDateUtils._19$30) {
            if (!BossDelaySpawner.spawnEyeOfCthulhu(level)) {
                BossDelaySpawner.spawnMech(level);
            }
        }
        GameEventSystem.INSTANCE.tick(); // 最高优先级，其会影响BossDelaySpawner、NPCSpawner等内容
        FallingStarItemEntity.summon(level);
        MeteoriteTracker.INSTANCE.tick(level);
        BossDelaySpawner.INSTANCE.tick(level);

        // 风：风速全局连续演化，方向随位置变化（WindField 按温度噪声梯度求值，只能服务端算）。
        // 不需要 setDirty：WindState 是 IGlobalData，写进 level.dat，而 level.dat 在每次自动保存时
        // 由 saveAllChunks 无条件重写（dirty 门控只属于 SavedData，与它无关）。
        WindState.INSTANCE.tick(level);
        if (level.getGameTime() % 5 == 0) {
            WindSpeedPacketS2C.sendToAll(level); // 局地风向逐玩家下发，约 4 包/秒
        }

        if (dayTime == LibDateUtils._19$30) {
            MeteoriteTracker.spawnMeteor(level);
        } else if (dayTime == LibDateUtils._00$00) {
            BossDelaySpawner.spawnDeerClops(level);
        }
        NPCSpawner.respawnNPC(level);
        NPCSpawner.INSTANCE.tickDungeonResidents(level);

        TaskScheduler scheduler = TooEasy.getScheduler(false);
        if (scheduler != null) {
            scheduler.tick(1);
        }
        HardmodeConvertor.INSTANCE.scheduleRefill(level);
    }

    @SubscribeEvent
    public static void playerTick$Post(PlayerTickEvent.Post event) {
        Player entity = event.getEntity();
        LeftClickCooldowns.of(entity).tick();
        long gameTime = entity.level().getGameTime();
        if (entity instanceof ServerPlayer player) {
            ServerLevel level = player.serverLevel();
            IServerPlayer.of(player).confluence$setCouldPickupItem(true);
            ArsNouveauHelper.updateManaModifier(player);
            IronSpellHelper.updateManaModifier(player);
            PlayerUtils.regenerateMana(player);
            SoulcererUtils.learnSoulSkillsOnFirstObtain(player);
            SoulcererUtils.tickSoulSkills(player);
            SoulcererUtils.regenerateSoul(player);
            SoulcererUtils.tickSoulArmorSets(player, gameTime);
            SoulcererUtils.tickSoulSkillStates(player, gameTime);
            SoulcererUtils.tickSoulArtifactCooldowns(player);
            ArtifactEffects.tick(player);
            ElixirEffects.tick(player);
            /// 附魔：药水护盾 / 灵魂促行 / 速度协同 / 莽撞 / 精力充沛 / 爆裂弓弦
            EnchantmentBehaviors.tick(player);
            ExtraInventory.of(player).sync(player);
            MountManager.validate(player);
            YoyoSession.of(player).tick(player);
            FlailSession.of(player).tick(player);
            PlayerSpecialData.of(player).sync(player);
            AchievementUtils.youCanDoIt(player, level, gameTime);
            AchievementUtils.myPeopleNeedMe(player);
            if (gameTime % 100 == player.getId() % 10) {
                AchievementUtils.quietNeighborhood(player, level);
                AchievementUtils.aRareRealm(player);
                AchievementUtils.marathonMedalist(player);
            }
            TheConstant.applyDarkness(player, level, gameTime);
            TheConstant.instantlyDieWhenHasNoFoodLevel(player);
            DungeonStructure.checkSkeletronDefeated(player, level);
            ChunkDropletsData.syncDroplets(player);
            ModArmorBonus.afterTick(player, gameTime);
            PlayerUtils.applySunflowerEffect(player, level, gameTime);
            LucyTheAxe.onIdle(player, gameTime);
            PlayerVoidVaultContainer.of(player).sync(player, false);

            player.getData(ModAttachmentTypes.SUMMONER_TARGET_CACHE).tick();
            player.getData(ModAttachmentTypes.ZENITH_DATA).tick();
            player.getData(ModAttachmentTypes.ARC_SURGE_DATA).tick();
        }
        entity.getData(ModAttachmentTypes.SUMMON_MARK_DATA).tick();
        SummonerHelper.get(entity).getEntityData().tick(entity);
        PlayerVoidVaultContainer.tickContents(entity);
        if (gameTime % 60 == 3) {
            PlayerSpecialData.resetSomeData(entity);
        }
    }

    @SubscribeEvent
    public static void entityTick$Post(EntityTickEvent.Post event) {
        Entity entity = event.getEntity();
        Immunity.tick(entity);
        EnchantmentBehaviors.voidLiquidTick(entity);
        GameEventSystem.INSTANCE.pushEventWind(entity);
    }

    @SubscribeEvent
    public static void serverTick$Post(ServerTickEvent.Post event) {
        PathService.INSTANCE.pathFindingTick();
        EnvironmentDebug.tick();
        WhipSession.handle();
    }
}
