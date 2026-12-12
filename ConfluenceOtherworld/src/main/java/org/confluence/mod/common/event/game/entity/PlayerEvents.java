package org.confluence.mod.common.event.game.entity;

import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.*;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.eventbus.api.Event;
import org.confluence.lib.api.event.CustomPickupRangeEvent;
import org.confluence.lib.api.event.PlayerNaturalHealEvent;
import org.confluence.lib.api.event.SwitchItemFunctionEvent;
import org.confluence.lib.common.event.LibGameEvents;
import org.confluence.lib.common.item.ColoredItem;
import org.confluence.lib.util.LibDateUtils;
import org.confluence.mod.api.event.item.CustomMimicSummonKeyEvent;
import org.confluence.mod.api.event.player.AfterFlushArmorSetBonusEvent;
import org.confluence.mod.api.event.player.GetArmorSetBonusDataEvent;
import org.confluence.mod.api.event.player.MinecartAbilityEvent;
import org.confluence.mod.api.event.soulcerer.SoulCollectionEvent;
import org.confluence.mod.common.ModCommonConfigs;
import org.confluence.mod.common.attachment.ChunkDropletsData;
import org.confluence.mod.common.attachment.ExtraInventory;
import org.confluence.mod.common.attachment.ManaStorage;
import org.confluence.mod.common.attachment.PlayerSpecialData;
import org.confluence.mod.common.block.functional.crafting.AltarBlock;
import org.confluence.mod.common.data.AchievementOffset;
import org.confluence.mod.common.data.Team;
import org.confluence.mod.common.data.map.DiggingPower;
import org.confluence.mod.common.data.saved.AnglerData;
import org.confluence.mod.common.data.saved.HardmodeConvertor;
import org.confluence.mod.common.data.spawner.NPCSpawner;
import org.confluence.mod.common.effect.beneficial.ElixirEffects;
import org.confluence.mod.common.enchantment.EnchantmentBehaviors;
import org.confluence.mod.common.entity.TreasureBagItemEntity;
import org.confluence.mod.common.entity.fishing.FishingSession;
import org.confluence.mod.common.entity.minecart.BaseMinecartEntity;
import org.confluence.mod.common.entity.monster.BaseMimic;
import org.confluence.mod.common.entity.mount.MountManager;
import org.confluence.mod.common.entity.npc.BaseNPC;
import org.confluence.mod.common.entity.npc.TownSlimeNPC;
import org.confluence.mod.common.gameevent.BloodMoonGameEvent;
import org.confluence.mod.common.init.*;
import org.confluence.mod.common.init.armor.ArmorSetBonusKey;
import org.confluence.mod.common.init.armor.ModArmorBonus;
import org.confluence.mod.common.init.block.NatureBlocks;
import org.confluence.mod.common.init.entity.DevelopmentSpawnPolicy;
import org.confluence.mod.common.init.entity.MonsterEntities;
import org.confluence.mod.common.init.entity.NpcEntities;
import org.confluence.mod.common.init.item.*;
import org.confluence.mod.common.item.axe.LucyTheAxe;
import org.confluence.mod.common.item.common.*;
import org.confluence.mod.common.item.sword.StarSteelSword;
import org.confluence.mod.common.menu.FletchingTableMenu;
import org.confluence.mod.common.worldgen.secret_seed.BoulderWorld;
import org.confluence.mod.common.worldgen.secret_seed.NeverSleep;
import org.confluence.mod.common.worldgen.secret_seed.ReallySmall;
import org.confluence.mod.common.worldgen.secret_seed.TooEasy;
import org.confluence.mod.mixed.*;
import org.confluence.mod.network.s2c.AchievementsDataSyncPacketS2C;
import org.confluence.mod.network.s2c.VisibilityPacketS2C;
import org.confluence.mod.util.*;
import org.confluence.terra_curio.util.TCUtils;
import org.mesdag.portlib.event.PortEventHandler;
import org.mesdag.portlib.event.PortEventPriority;
import org.mesdag.portlib.event.entity.player.*;
import org.mesdag.portlib.wrapper.common.extensions.IPortParticleUtilsExtension;
import org.mesdag.portlib.wrapper.common.util.PortTriState;
import org.mesdag.portlib.wrapper.world.PortItemInteractionResult;

import static org.confluence.mod.api.event.player.MinecartAbilityEvent.RightClickRailBlock;

public final class PlayerEvents {
    public static void init() {
        PortEventHandler.addListener(PlayerEvents::itemFished);
        PortEventHandler.addListener(PlayerEvents::loggedIn);
        PortEventHandler.addListener(PlayerEvents::loggedOut);
        PortEventHandler.addListener(PlayerEvents::interact$LeftClickBlock);
        PortEventHandler.addListener(PlayerEvents::interact$RightClickBlock);
        PortEventHandler.addListener(PlayerEvents::interact$EntityInteract);
        PortEventHandler.addListener(PlayerEvents::itemEntityPickup$Pre);
        PortEventHandler.addListener(PlayerEvents::itemEntityPickup$Post);
        PortEventHandler.addListener(PlayerEvents::interact$RightClickItem);
        PortEventHandler.addListener(PlayerEvents::useItemOnBlock);
        PortEventHandler.addListener(PlayerEvents::attackEntity);
        PortEventHandler.addListener(PlayerEvents::cloneE);
        PortEventHandler.addListener(PlayerEvents::respawn);
        PortEventHandler.addListener(PlayerEvents::harvestCheck);
        PortEventHandler.addListener(PlayerEvents::advancementEarn);
        PortEventHandler.addListener(PlayerEvents::advancementProgress);
        PortEventHandler.addListener(PlayerEvents::startTracking);
        PortEventHandler.addListener(PlayerEvents::changedDimension);
        PortEventHandler.addListener(PlayerEvents::container$Close);
        PortEventHandler.addListener(PlayerEvents::canSleep);
        PortEventHandler.addListener(PlayerEvents::canContinueSleeping);
        PortEventHandler.addListener(PlayerEvents::canSpawnPhantom);
        PortEventHandler.addListener(PlayerEvents::naturalHeal);
        PortEventHandler.addListener(PlayerEvents::bonemeal);
        PortEventHandler.addListener(PlayerEvents::afterFlushArmorSetBonus);
        PortEventHandler.addListener(PlayerEvents::switchItemFunction$Post);
        PortEventHandler.addListener(PlayerEvents::rightClickRailBlock);
        PortEventHandler.addListener(PlayerEvents::dismountOnMinecart);
        PortEventHandler.addListener(PortEventPriority.HIGHEST, PlayerEvents::getArmorSetBonus);
        PortEventHandler.addListener(PlayerEvents::customPickupRange);
        PortEventHandler.addListener(PlayerEvents::soulCollection);
    }

    private static void loggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        ServerPlayer player = (ServerPlayer) event.getEntity();
        PermanentUpgrade.restore(player);
        PlayerUtils.syncSavedData(player);
        BoulderWorld.forceSetAccessory(player);
        if (HardmodeConvertor.INSTANCE.isCompleted()) {
            AchievementUtils.awardAchievement(player, "its_hard");
        }
        if (ModCommonConfigs.DO_NPC_SPAWNING.get() && player.level().getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) {
            NPCSpawner.INSTANCE.trySpawnGuide(player);
        }
//        PlayerUtils.syncSoul2Client(player);
        PlayerUtils.syncPlayerData(player);

        if (ModUtils.shouldDisplayTeam()) {
            Team team = PlayerSpecialData.of(player).getTeam();
            if (team != Team.WHITE) {
                player.server.getPlayerList().broadcastSystemMessage(Component.translatable(
                        "message.confluence.join_team", player.getName(), team.getLowerCaseName()
                ).withColor(team.getColor().getTextColor()), false);
            }
        }

        if (ModSecretSeeds.REALLY_SMALL.match(player.server)) {
            ReallySmall.giveStepStool(player);
            ReallySmall.scalePlayer(player);
        }
        TooEasy.setToHardmode(player.server);

        PlayerUtils.askForSoftcore(player);
    }

    private static void loggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        ServerPlayer player = (ServerPlayer) event.getEntity();
        MountManager.dismiss(player);
        ChunkDropletsData.of(player.serverLevel()).getLastSync().remove(player.getUUID());
        PlayerSpecialData.of(player).setPvP(false);
        ModCommonConfigs.reset();
    }

    private static void interact$LeftClickBlock(PortPlayerInteractEvent.LeftClickBlock event) {
        if (ElixirEffects.isPetrified(event.getEntity())) {
            event.setCanceled(true);
            return;
        }
        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        if (event.getAction() == PortPlayerInteractEvent.LeftClickBlock.PortAction.START) {
            AltarBlock.onLeftClick(level.getBlockState(pos), level, pos, event.getEntity());
        }
    }

    private static void interact$RightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (ElixirEffects.isPetrified(event.getEntity())) {
            event.setCanceled(true);
            return;
        }
        Player player = event.getEntity();
        Level level = event.getLevel();
        BlockPos blockPos = event.getPos();
        BlockState blockState = level.getBlockState(blockPos);
        Block block = blockState.getBlock();

        if (event.getUseBlock() != Event.Result.ALLOW && block instanceof AltarBlock) {
            event.setUseBlock(Event.Result.ALLOW);
        }

        // 创造模式下用空桶采集本模组液体（蜂蜜、虚空液体）：只消去液体，不额外发放桶
        if (ModUtils.creativeBucketPickup(player, level, blockPos, event.getItemStack())) {
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
            return;
        }

        if (player.isCrouching()) return;

        ItemStack itemStack = event.getItemStack();

        // 植物纤维绳索宝典：空手右键食用草方块、植物与花
        if (PlantFiberCordageHelper.handle(player, level, event.getHand(), itemStack, blockPos)) {
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
            return;
        }

        if (ModCommonConfigs.RIGHT_CLICK_RIDE_MINECART.get() &&
                !(itemStack.getItem() instanceof BlockItem) &&
                !itemStack.is(ModTags.Items.MINECART) &&
                block instanceof BaseRailBlock railBlock &&
                !player.isSpectator() &&
                !player.isPassenger()
        ) rightClickRideMinecart:{
            player.swing(InteractionHand.MAIN_HAND);
            event.setCanceled(true);
            if (level.isClientSide) break rightClickRideMinecart;
            ExtraInventory extraInventory = ExtraInventory.of(player);
            ItemStack minecartItemStack = extraInventory.getMinecart(false);
            RightClickRailBlock e = PortEventHandler.postEventWithReturn(new RightClickRailBlock(player, minecartItemStack, blockState, railBlock, blockPos));
            if (e.isCanceled()) break rightClickRideMinecart;
            AbstractMinecart minecart = e.getMinecart();
            if (minecart == null || !level.addFreshEntity(minecart)) break rightClickRideMinecart;
            if (!player.startRiding(minecart, true)) {
                minecart.discard();
                break rightClickRideMinecart;
            }
            extraInventory.setEquipment(ExtraInventory.MINECART_INDEX, ItemStack.EMPTY, false);
        }

        if (ModCommonConfigs.FLETCHING_MENU.get() && blockState.is(Blocks.FLETCHING_TABLE)) {
            if (!level.isClientSide) {
                player.openMenu(new FletchingTableMenu.Provider(level, blockPos));
            }
            player.swing(InteractionHand.MAIN_HAND);
            event.setCanceled(true);
        }

        // 再生之斧/再生法杖 右键自动收获
        if (!level.isClientSide && itemStack.is(ModTags.Items.CROP_FORTUNE)) {
            StaffOfRegrowth.dropAndPlaceOnRightClick(player, itemStack, blockPos);
        }

        DungeonCompass.matches(player, event.getHand(), level, itemStack, blockState, blockPos);

        if (player instanceof ServerPlayer serverPlayer) {
            if (NeverSleep.boom(serverPlayer.server, blockState, level, blockPos)) {
                event.setCancellationResult(InteractionResult.SUCCESS);
            }
        }
    }

    private static void interact$EntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (ElixirEffects.isPetrified(event.getEntity())) {
            event.setCanceled(true);
            return;
        }
        if (event.getEntity() instanceof ServerPlayer player &&
                event.getTarget() instanceof LivingEntity living
        ) healChocking:{
            if (!living.hasEffect(ModEffects.CHOKING)) break healChocking;
            ItemStack stack = player.getMainHandItem();
            if (!ModUtils.isWaterBottle(stack)) break healChocking;
            living.removeEffect(ModEffects.CHOKING);
            ItemStack emptyBottle = stack.is(PotionItems.BOTTLED_WATER)
                    ? PotionItems.BOTTLE.toStack()
                    : Items.GLASS_BOTTLE.getDefaultInstance();
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemUtils.createFilledResult(stack, player, emptyBottle));
        }
    }

    private static void itemEntityPickup$Pre(PortItemEntityPickupEvent.Pre event) {
// 不用管这个       // Forge 事件可能收到自定义 Player 实现；服务端附件逻辑只处理真实服务端玩家。
//        if (!(event.getPlayer() instanceof ServerPlayer player)) {
//            return;
//        }
        ServerPlayer player = (ServerPlayer) event.getPlayer();
        ItemEntity itemEntity = event.getItemEntity();
        ItemStack itemStack = itemEntity.getItem();
        if (IServerPlayer.of(player).confluence$isCouldPickupItem()) {
            if (ModCommonConfigs.AUTO_STACK_GELS_COLOR.get()) autoStackGelsColor:{
                Item gel = MaterialItems.GEL.get();
                if (!itemStack.is(gel)) break autoStackGelsColor;
                int defaultMaxStackSize = gel.getDefaultMaxStackSize();
                for (ItemStack stack : player.getInventory().items) {
                    if (!stack.isEmpty() && stack.is(gel) && stack.getCount() + itemStack.getCount() <= defaultMaxStackSize) {
                        ColoredItem.setRGBA(itemStack, ColoredItem.getRGBA(stack));
                        break;
                    }
                }
            }
            if (itemEntity instanceof TreasureBagItemEntity entity) {
                if (!entity.isOwner(player)) event.setCanPickup(PortTriState.FALSE);
            }
        } else {
            event.setCanPickup(PortTriState.FALSE);
        }

        if (itemStack.is(ModTags.Items.PROVIDE_MANA)) {
            ManaStorage.of(player).receiveMana(() -> itemStack.getCount() * 100.0F);
            StarSteelSword.onManaStarPickup(player);
            itemStack.setCount(0);
            itemEntity.discard();
            event.setCanPickup(PortTriState.FALSE);
        } else if (itemStack.is(ModTags.Items.PROVIDE_LIFE)) {
            player.heal(itemStack.getCount() * 4.0F);
            itemStack.setCount(0);
            itemEntity.discard();
            event.setCanPickup(PortTriState.FALSE);
        }
    }

    private static void itemEntityPickup$Post(PlayerEvent.ItemPickupEvent event) {
// 不用管这个       if (!(event.getEntity() instanceof ServerPlayer player)) {
//            return;
//        }
        ServerPlayer player = (ServerPlayer) event.getEntity();
        ItemEntity itemEntity = event.getOriginalEntity();
        ItemStack itemStack = event.getStack();
        CoinItem.onPickup(itemStack, itemEntity);
        LucyTheAxe.onPickup(player, itemStack);
    }


    private static void itemFished(ItemFishedEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        FishingHook hook = event.getHookEntity();
        FishingSession session = IFishingHook.of(hook).confluence$getFishingSession();
        if (session != null && !session.isValid(player)) {
            event.setCanceled(true);
            return;
        }
        if (!TCUtils.hasType(player, AccessoryItems.HIGH$TEST$FISHING$LINE) && player.getRandom().nextInt(7) == 0) {
            player.level().playSound(null, hook.blockPosition(), ModSoundEvents.DECOUPLING.get(), SoundSource.AMBIENT);
            event.setCanceled(true);
            return;
        }
        // 任务鱼已在收竿流程中优先选出，血月生物不得再清空它。
        boolean questCatch = AnglerData.INSTANCE.hasValidQuest() && event.getDrops().stream()
                .anyMatch(stack -> stack.is(AnglerData.INSTANCE.getQuestFish()));
        boolean caughtMob = !questCatch && tryCatchBloodMoonMob(player, hook, session);
        if (caughtMob) event.getDrops().clear();
        if (session != null && (caughtMob || !event.getDrops().isEmpty()))
            session.consumeBait(player);
    }

    /// 血月夜晚的水中捕获可替换为生物；仅成功生成时返回 true，失败则保留原鱼获。
    private static boolean tryCatchBloodMoonMob(ServerPlayer player, FishingHook hook, FishingSession session) {
        if (!BloodMoonGameEvent.INSTANCE.started() || LibDateUtils.isDay(player.level())
                || !hook.getInBlockState().getFluidState().is(FluidTags.WATER)) return false;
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
        var eyeFish = MonsterEntities.WANDERING_EYE_FISH.get();
        var merman = MonsterEntities.ZOMBIE_MERMAN.get();
        boolean allowEyeFish = DevelopmentSpawnPolicy.allowsAutomaticSpawn(eyeFish);
        boolean allowMerman = DevelopmentSpawnPolicy.allowsAutomaticSpawn(merman);
        if (!allowEyeFish && !allowMerman) return false;
        // TODO 僵尸人鱼完成后取消注册处的 developmentOnly；两种可生成时各占一半。
        // TODO 困难模式补齐血浆哥布林鲨鱼、血鳗鱼、恐惧鹦鹉螺：前四种各 22.5%，鹦鹉螺 10%。
        var type = allowEyeFish && (!allowMerman || player.getRandom().nextBoolean()) ? eyeFish : merman;
        var enemy = type.spawn(player.serverLevel(), hook.blockPosition(), MobSpawnType.EVENT);
        if (enemy == null) return false;
        enemy.setTarget(player);
        enemy.setDeltaMovement(player.position().subtract(enemy.position()).normalize().scale(0.35));
        return true;
    }

    private static void interact$RightClickItem(PlayerInteractEvent.RightClickItem event) {
        Player player = event.getEntity();
        if (player.isSpectator()) return;
        ItemStack stack = event.getItemStack();

        if (ElixirEffects.isPetrified(player) || (stack.is(ModTags.Items.MANA_WEAPON) && player.hasEffect(ModEffects.SILENCED))) {
            event.setCanceled(true);
        } else if (!stack.isEmpty()) {
            if (player.hasEffect(ModEffects.STONED) || player.hasEffect(ModEffects.FROZEN) || player.hasEffect(ModEffects.CURSED)) {
                event.setCanceled(true);
            }
        }
    }

    private static void useItemOnBlock(PortUseItemOnBlockEvent event) {
        ItemStack stack = event.getItemStack();
        Player player = event.getPlayer();
        if (player != null && stack.is(Items.GLASS_BOTTLE)) {
            Level level = event.getLevel();
            BlockHitResult hitResult = Item.getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
            if (hitResult.getType() == HitResult.Type.BLOCK) {
                BlockPos pos = hitResult.getBlockPos();
                if (level.mayInteract(player, pos) && level.getFluidState(pos).is(ModFluids.HONEY.fluid().get())) {
                    level.playSound(player, player.getX(), player.getY(), player.getZ(), SoundEvents.BOTTLE_FILL, SoundSource.NEUTRAL, 1.0F, 1.0F);
                    if (!level.isClientSide) {
                        level.gameEvent(player, GameEvent.FLUID_PICKUP, pos);
                        player.awardStat(Stats.ITEM_USED.get(stack.getItem()));
                        player.setItemInHand(event.getHand(), ItemUtils.createFilledResult(stack, player, Items.HONEY_BOTTLE.getDefaultInstance()));
                    }
                    player.swing(event.getHand());
                    event.cancelWithResult(PortItemInteractionResult.sidedSuccess(level.isClientSide));
                }
            }
        }
    }

    private static void attackEntity(AttackEntityEvent event) {
        if (ElixirEffects.isPetrified(event.getEntity())) {
            event.setCanceled(true);
            return;
        }
        Player player = event.getEntity();
        if (player instanceof ServerPlayer serverPlayer) {
            AccessoryItems.applyLuckyCoin(serverPlayer, event.getTarget());
        }
        ItemStack stack = player.getMainHandItem();
        if (stack.is(ModTags.Items.SPEAR) || stack.is(ModTags.Items.FLAIL) || stack.is(ModTags.Items.YOYO)) {
            event.setCanceled(true);
        }
        SoulcererUtils.soulKnifeReach(event);
    }

    private static void cloneE(PlayerEvent.Clone event) {
        Player old = event.getOriginal();
        Player neo = event.getEntity();

        // 复活后保留灌注效果。
        for (MobEffectInstance instance : old.getActiveEffects()) {
            if (instance.getCures().contains(ModEffects.FLASK)) {
                neo.forceAddEffect(instance, null);
            }
        }
    }

    private static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        ServerPlayer player = (ServerPlayer) event.getEntity();
        MountManager.dismiss(player);
        PermanentUpgrade.restore(player);
        BoulderWorld.forceSetAccessory(player);
        PlayerUtils.flushLocalData(player, player);
        PlayerUtils.syncPlayerData(player);
        if (ModSecretSeeds.REALLY_SMALL.match(player.server)) {
            ReallySmall.scalePlayer(player);
        }
    }

    private static void harvestCheck(PlayerEvent.HarvestCheck event) {
        ItemStack itemStack = event.getEntity().getMainHandItem();
        if (!itemStack.isEmpty() && itemStack.is(ItemTags.PICKAXES)) {
            event.setCanHarvest(ModTiers.isCorrectToolForDrops(DiggingPower.getPower(itemStack), itemStack, event.getTargetBlock()));
        }
    }

    private static void advancementEarn(AdvancementEvent.AdvancementEarnEvent event) {
        Advancement advancement = event.getAdvancement();
        ServerPlayer player = (ServerPlayer) event.getEntity();
        DisplayInfo display = advancement.getDisplay();
        if (display != null && !display.shouldAnnounceChat() && AchievementOffset.Loader.getDisplayOffset().containsKey(advancement.getId())) {
            player.server.getPlayerList().broadcastSystemMessage(Component.translatable("chat.type.advancement.achievement", player.getDisplayName(), advancement.getChatComponent()), false);
        }
    }

    /// 成就进度变化时增量同步该成就，标题界面的成就界面据此展示已完成状态。
    private static void advancementProgress(AdvancementEvent.AdvancementProgressEvent event) {
        AchievementsDataSyncPacketS2C.sendToPlayer((ServerPlayer) event.getEntity(), event.getAdvancement().getId());
    }

    private static void startTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer target) {
            ServerPlayer sendTo = (ServerPlayer) event.getEntity();
            PlayerUtils.flushLocalData(sendTo, target);
        } else if (event.getTarget() instanceof BaseNPC npc) {
            NPCSpawner.INSTANCE.applyBenedictions(npc);
        }
    }

    private static void changedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        ServerPlayer player = (ServerPlayer) event.getEntity();
        ServerLevel previousLevel = player.server.getLevel(event.getFrom());
        if (previousLevel != null) {
        }
        MountManager.dismiss(player);
        PlayerUtils.flushLocalData(player, player);
        PlayerUtils.syncPlayerData(player);
    }

    private static void container$Close(PlayerContainerEvent.Close event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        IMinecraftServer server = IMinecraftServer.of(player.server);
        if (!server.matchesSecretFlag(IWorldOptions.HARDMODE)) return;
        Level level = player.level();
        if (level.getDifficulty() == Difficulty.PEACEFUL) return;
        if (event.getContainer() instanceof ChestMenu menu &&
                menu.getContainer() instanceof ChestBlockEntity blockEntity
        ) mimic:{
            ItemStack key = null;
            for (int i = 0; i < blockEntity.getContainerSize(); ++i) {
                ItemStack stack = blockEntity.getItem(i);
                if (stack.isEmpty()) continue;
                if (stack.is(ModTags.Items.MIMIC_SUMMON_KEY)) {
                    if (key != null) break mimic;
                    key = stack;
                } else {
                    break mimic;
                }
            }
            if (key == null) break mimic;
            if (key.is(ToolItems.KEY_OF_LIGHT)) {
                BaseMimic mimic = MonsterEntities.HALLOWED_MIMIC.get().create(level);
                if (mimic != null) {
                    CustomMimicSummonKeyEvent.summon(mimic, blockEntity);
                }
            } else if (key.is(ToolItems.KEY_OF_NIGHT.get())) {
                boolean summonCorruption;
                if (server.matchesSecretFlag(IWorldOptions.DOUBLE_EVIL) && !server.equalsSecretFlag(IWorldOptions.DOUBLE_EVIL)) {
                    summonCorruption = server.matchesSecretFlag(IWorldOptions.THE_CORRUPTION);
                } else {
                    summonCorruption = (level.getGameTime() / 24000L) % 2 == 0;
                }
                BaseMimic mimic;
                if (summonCorruption) {
                    mimic = MonsterEntities.CORRUPT_MIMIC.get().create(level);
                } else {
                    mimic = MonsterEntities.CRIMSON_MIMIC.get().create(level);
                }
                if (mimic != null) {
                    CustomMimicSummonKeyEvent.summon(mimic, blockEntity);
                }
            } else {
                PortEventHandler.postEvent(new CustomMimicSummonKeyEvent(player, key, menu, blockEntity));
            }
        }
    }

    private static void canSleep(PortCanPlayerSleepEvent event) {
        if (!ModCommonConfigs.ALLOW_SLEEP_DURING_BLOOD_MOON.get() && BloodMoonGameEvent.INSTANCE.started()) {
            event.setProblem(Player.BedSleepingProblem.NOT_SAFE);
        } else if (ModSecretSeeds.NEVER_SLEEP.match(event.getEntity().server)) {
            event.setProblem(Player.BedSleepingProblem.OTHER_PROBLEM);
        }
    }

    private static void canContinueSleeping(PortCanContinueSleepingEvent event) {
        if (event.mayContinueSleeping() && !ModCommonConfigs.ALLOW_SLEEP_DURING_BLOOD_MOON.get() && BloodMoonGameEvent.INSTANCE.started()) {
            event.setContinueSleeping(false);
        }
    }

    private static void canSpawnPhantom(PlayerSpawnPhantomsEvent event) {
        if (ModSecretSeeds.NEVER_SLEEP.match(((ServerPlayer) event.getEntity()).server)) {
            event.setResult(PortPlayerSpawnPhantomsEvent.Result.ALLOW);
        }
    }

    /// 阻止自然回血的药水效果，已改为使用EffectCure，并提取到Lib了
    ///
    /// [LibGameEvents#playerNaturalHeal]
    private static void naturalHeal(PlayerNaturalHealEvent event) {
        if (PlayerUtils.skipHealIfOnFire(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    private static void bonemeal(BonemealEvent event) {
        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        BlockState state = event.getBlock();

        if (!state.is(Blocks.END_STONE)) return;

        Block moonlitBlock = NatureBlocks.MOONLIT_GRASS_BLOCK.get();
        Block inverseBlock = NatureBlocks.INVERSE_GRASS_BLOCK.get();

        boolean canGrowMoonlit = false;
        boolean canGrowInverse = false;

        for (BlockPos nearbyPos : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
            Block neighbor = level.getBlockState(nearbyPos).getBlock();
            if (neighbor == moonlitBlock) canGrowMoonlit = true;
            if (neighbor == inverseBlock) canGrowInverse = true;
            if (canGrowMoonlit && canGrowInverse) break;
        }

        boolean upSpace = level.getBlockState(pos.above()).propagatesSkylightDown(level, pos);
        boolean downSpace = level.getBlockState(pos.below()).propagatesSkylightDown(level, pos);

        BlockState result = null;

        if (canGrowMoonlit && canGrowInverse && upSpace && downSpace) {
            result = level.random.nextBoolean() ? moonlitBlock.defaultBlockState() : inverseBlock.defaultBlockState();
        } else if (canGrowMoonlit && upSpace) {
            result = moonlitBlock.defaultBlockState();
        } else if (canGrowInverse && downSpace) {
            result = inverseBlock.defaultBlockState();
        }

        if (result != null) {
            if (!level.isClientSide) {
                level.setBlockAndUpdate(pos, result);
                level.levelEvent(1505, pos, 15);
                IPortParticleUtilsExtension.spawnParticles(level, pos, 45, 3.0, 1.0, false, ParticleTypes.HAPPY_VILLAGER);
            }
            event.setCanceled(true);
        }
    }

    private static void afterFlushArmorSetBonus(AfterFlushArmorSetBonusEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PlayerUtils.flushPrimitiveValueData(player);
            /// 禁戒套装穿上/脱下时同步「禁戒标记」实体。
            ModArmorBonus.updateForbiddenSign(player);
        }
    }

    private static void switchItemFunction$Post(SwitchItemFunctionEvent.Post event) {
        Player player = event.getEntity();
        if (player instanceof ServerPlayer serverPlayer) {
            VisibilityPacketS2C.sendEcho(serverPlayer);
        }
        PlayerSpecialData data = PlayerSpecialData.of(player);
        Item item = event.getStack().getItem();
        boolean c = item == ToolItems.GUIDE_TO_PEACEFUL_COEXISTENCE.get();
        if (c || item == ToolItems.GUIDE_TO_CRITTER_COMPANIONSHIP.get()) {
            data.setCouldHurtCritters(event.isEnabled());
        }
        if (c || item == ToolItems.GUIDE_TO_ENVIRONMENTAL_PRESERVATION.get()) {
            data.setCouldDamageEnvironment(event.isEnabled());
        }
    }

    private static void rightClickRailBlock(MinecartAbilityEvent.RightClickRailBlock event) {
        AbstractMinecart minecart = event.getMinecart();
        if (minecart != null) return;

        ServerLevel level = (ServerLevel) event.getEntity().level();
        BlockPos blockPos = event.getBlockPos();
        boolean ascending = event.getRailBlock().getRailDirection(event.getBlockState(), level, blockPos, null).isAscending();
        double x = blockPos.getX() + 0.5;
        double y = blockPos.getY() + 0.0625 + (ascending ? 0.5 : 0.0);
        double z = blockPos.getZ() + 0.5;
        ItemStack minecartItem = event.getMinecartItem();

        if (minecartItem.isEmpty()) {
            event.setMinecart(new BaseMinecartEntity(level, x, y, z, MinecartItems.Types.WOODEN));
        } else if (minecartItem.getItem() == Items.MINECART) {
            event.setMinecart(new BaseMinecartEntity(level, x, y, z, MinecartItems.Types.VANILLA));
        } else if (minecartItem.getItem() instanceof BaseMinecartItem baseMinecartItem) {
            AbstractMinecart created = baseMinecartItem.createMinecart(level, x, y, z, AbstractMinecart.Type.RIDEABLE, minecartItem, event.getEntity());
            if (created != null) event.setMinecart(created);
        }
    }

    private static void dismountOnMinecart(MinecartAbilityEvent.DismountOnMinecart event) {
        if (event.getMinecartItem() == null && event.getMinecart().getMinecartType() == AbstractMinecart.Type.RIDEABLE) {
            event.setMinecartItem(IAbstractMinecart.of(event.getMinecart()).confluence$getDropItem().getDefaultInstance());
        }
    }

    private static void getArmorSetBonus(GetArmorSetBonusDataEvent event) {
        ArmorSetBonusKey key = event.getKey();
        if (key.chest().builtInRegistryHolder().is(ModTags.Items.ROBE)) {
            if (key.head() == ArmorItems.WIZARD_HAT.get()) {
                event.setNeoData(ModArmorBonus.WIZARD_HAT_SET_BONUS);
            } else if (key.head() == ArmorItems.MAGIC_HAT.get()) {
                event.setNeoData(ModArmorBonus.MAGIC_HAT_SET_BONUS);
            }
        }
    }

    private static void customPickupRange(CustomPickupRangeEvent event) {
        Player player = event.getEntity();
        event.addRange(PlayerUtils.MANA_RANGE, TCUtils.getValue(player, AccessoryItems.MANA$PICKUP$RANGE).getA(), stack -> stack.is(ModTags.Items.PROVIDE_MANA));
        event.addRange(PlayerUtils.COIN_RANGE, TCUtils.getValue(player, AccessoryItems.COIN$PICKUP$RANGE).getA(), stack -> stack.is(ModTags.Items.COINS));
        event.addRange(PlayerUtils.HEART_RANGE, ModEffects.getHeartReachRange(player), stack -> stack.is(ModTags.Items.PROVIDE_LIFE));
    }

    private static void soulCollection(SoulCollectionEvent event) {
        SoulcererUtils.soulBowExtraSoul(event);
        SoulcererUtils.soulKnifeExtraSoul(event);
        SoulcererUtils.brokenGlimmerHeal(event);
        SoulcererUtils.soulDropBonus(event);
        SoulcererUtils.verdantSoulChance(event);
        SoulcererUtils.bloodRageSoul(event);
        /// 附魔：灵魂疏导 / 束魂 / 灵魂促行 / 灵魂共振 / 灵魂虹吸
        EnchantmentBehaviors.onSoulCollected(event);
    }
}
