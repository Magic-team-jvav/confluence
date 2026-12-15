package org.confluence.mod.util;

import com.google.common.collect.Iterables;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.util.Tuple;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.ToolActions;
import org.confluence.lib.ConfluenceMagicLib;
import org.confluence.lib.api.event.CustomPickupRangeEvent;
import org.confluence.lib.common.LibAttributes;
import org.confluence.lib.common.worldgen.biome.DynamicBiomeUtils;
import org.confluence.lib.mixed.ILevelChunkSection;
import org.confluence.lib.util.LibDateUtils;
import org.confluence.lib.util.LibEntityUtils;
import org.confluence.lib.util.LibMathUtils;
import org.confluence.lib.util.LibUtils;
import org.confluence.lib.util.supplier.FloatSupplier;
import org.confluence.mod.Confluence;
import org.confluence.mod.api.event.fishing.FishingPowerEvent;
import org.confluence.mod.api.event.player.DeathCoinDropEvent;
import org.confluence.mod.api.event.player.PlayerAboutToEmptyTargetSweepEvent;
import org.confluence.mod.api.event.player.RespawnDelayEvent;
import org.confluence.mod.api.item.ISpecialSweepWeapon;
import org.confluence.mod.common.ModCommonConfigs;
import org.confluence.mod.common.attachment.*;
import org.confluence.mod.common.data.MoonPhase;
import org.confluence.mod.common.data.map.DiggingPower;
import org.confluence.mod.common.data.saved.ConfluenceData;
import org.confluence.mod.common.entity.boss.BaseBoss;
import org.confluence.mod.common.entity.fishing.FishingSession;
import org.confluence.mod.common.entity.npc.TownSlimeNPC;
import org.confluence.mod.common.gameevent.BloodMoonGameEvent;
import org.confluence.mod.common.gameevent.GameEventSystem;
import org.confluence.mod.common.init.*;
import org.confluence.mod.common.init.armor.ModArmorBonus;
import org.confluence.mod.common.init.entity.DevelopmentSpawnPolicy;
import org.confluence.mod.common.init.entity.MonsterEntities;
import org.confluence.mod.common.init.entity.NpcEntities;
import org.confluence.mod.common.init.item.AccessoryItems;
import org.confluence.mod.common.init.item.FishingPoleItems;
import org.confluence.mod.common.init.item.ManaWeaponItems;
import org.confluence.mod.common.init.item.ModItems;
import org.confluence.mod.common.item.common.CoinItem;
import org.confluence.mod.common.item.fishing.IBait;
import org.confluence.mod.common.item.potion.ManaPotionItem;
import org.confluence.mod.common.item.sword.BaseSwordItem;
import org.confluence.mod.mixed.IFishingHook;
import org.confluence.mod.mixed.IMinecraftServer;
import org.confluence.mod.mixed.IServerPlayer;
import org.confluence.mod.network.AskForSoftcorePacket;
import org.confluence.mod.network.s2c.*;
import org.confluence.terra_curio.common.init.TCItems;
import org.confluence.terra_curio.util.TCUtils;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import org.mesdag.portlib.PortLib;
import org.mesdag.portlib.event.PortEventHandler;
import org.mesdag.portlib.network.PortPacketDistributor;
import org.mesdag.portlib.registries.PortDeferredItem;
import org.mesdag.portlib.wrapper.common.extensions.IPortEnchantmentHelperExtension;

import java.util.function.IntFunction;
import java.util.function.ToIntFunction;

import static org.confluence.lib.util.LibUtils.MAX_STACK_SIZE;
import static org.confluence.mod.common.attachment.ExtraInventory.SIZE_COINS;
import static org.confluence.mod.common.item.common.CoinItem.UPGRADES_COUNT;

public final class PlayerUtils {
    public static final ToIntFunction<Item> COIN_2_INDEX = coin -> {
        if (coin == ModItems.PLATINUM_COIN.get()) return 0;
        if (coin == ModItems.GOLD_COIN.get()) return 1;
        if (coin == ModItems.SILVER_COIN.get()) return 2;
        if (coin == ModItems.COPPER_COIN.get()) return 3;
        return -1;
    };
    public static final IntFunction<CoinItem> INDEX_2_COIN = index -> switch (index) {
        case 0 -> ModItems.COPPER_COIN.get();
        case 1 -> ModItems.SILVER_COIN.get();
        case 2 -> ModItems.GOLD_COIN.get();
        default -> ModItems.PLATINUM_COIN.get();
    };
    public static final CustomPickupRangeEvent.RangeType MANA_RANGE = CustomPickupRangeEvent.RangeType.get(Confluence.asResource("mana"));
    public static final CustomPickupRangeEvent.RangeType COIN_RANGE = CustomPickupRangeEvent.RangeType.get(Confluence.asResource("coin"));
    public static final CustomPickupRangeEvent.RangeType HEART_RANGE = CustomPickupRangeEvent.RangeType.get(Confluence.asResource("heart"));

    public static void syncMana2Client(ServerPlayer player, ManaStorage manaStorage) {
        PortPacketDistributor.sendToPlayer(player, new ManaPacketS2C(manaStorage.getCurrentMana()));
    }

    public static void syncMana2Client(ServerPlayer player) {
        syncMana2Client(player, ManaStorage.of(player));
    }

    public static void regenerateMana(ServerPlayer player) {
        ManaStorage manaStorage = ManaStorage.of(player);
        if (manaStorage.clampCurrentMana()) {
            syncMana2Client(player, manaStorage);
        }
        if (SoulcererUtils.isSoulMode(player)) {
            return;
        }
        if (!manaStorage.canReceive()) {
            return;
        }

        int delay = manaStorage.getRegenerateDelay();
        boolean notMove = isNotMove(player);
        boolean fastRegeneration = TCUtils.hasType(player, AccessoryItems.FAST$MANA$GENERATION);
        if (delay > 0) {
            if (manaStorage.isArcaneCrystalUsed())
                delay = (int) ((float) delay * (notMove ? 0.975F : 0.95F));
            if (delay > 20 && player.hasEffect(ModEffects.MANA_REGENERATION)) delay = 20;
            int delayReduce = notMove ? 2 : 1;
            if (fastRegeneration) {
                delayReduce++;
            }
            manaStorage.setRegenerateDelay(delay - delayReduce);
            return;
        }
        boolean hasStarBottle = player.hasEffect(ModEffects.STAR_IN_A_BOTTLE);
        float starBottleBonusPerTick = hasStarBottle ? 0.25F : 0.0F;

        FloatSupplier receive = () -> {
            /// 1.0F / 7.0F = 0.14285715F
            float maxMana = manaStorage.getMaxMana();
            float a = maxMana * 0.14285715F + (fastRegeneration ? 25 : 0) + 1;
            if (notMove) {
                a += maxMana * 0.5F;
            }
            float b = manaStorage.getCurrentMana() * 0.8F / maxMana + 0.2F;
            float baseRegen = a * b * 0.0115F * EnchantmentUtils.processManaRegeneration(player);
            return baseRegen + starBottleBonusPerTick;
        };

        if (manaStorage.receiveMana(receive)) {
            syncMana2Client(player, manaStorage);
            if (manaStorage.getCurrentMana() >= manaStorage.getMaxMana()) {
                player.playNotifySound(ModSoundEvents.COOLDOWN_RECOVERY.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
            }
        }
    }

    public static boolean isNotMove(ServerPlayer player) {
        Vector3f vector3f = IServerPlayer.of(player).confluence$getMovementSpeed();
        return Math.abs(vector3f.x) < Mth.EPSILON && Math.abs(vector3f.y) < Mth.EPSILON && Math.abs(vector3f.z) < Mth.EPSILON;
    }

    public static boolean extractMana(ServerPlayer player, ItemStack itemStack, FloatSupplier sup) {
        /// 用过堕魂星核之后：使用任何魔法武器都会把灵魂条切成魔力条。
        SoulcererUtils.ensureResourceModeForMagicWeapon(player);
        if (SoulcererUtils.isSoulMode(player)) {
            return false;
        }
        if (player.isCreative()) return true;
        ManaStorage manaStorage = ManaStorage.of(player);
        if (!manaStorage.canExtract()) return false;
        if (itemStack.is(ManaWeaponItems.SPACE_GUN) && ModArmorBonus.hasType(player, ModArmorBonus.SPACE$GUN$FREE)) {
            sup = () -> 0;
        }
        if (manaStorage.extractMana(EnchantmentUtils.processEfficientMagic(sup, player), player, itemStack)) {
            syncMana2Client(player, manaStorage);
            return true;
        }
        return false;
    }

    public static void receiveMana(ServerPlayer player, FloatSupplier sup) {
        if (SoulcererUtils.isSoulMode(player)) {
            return;
        }
        ManaStorage manaStorage = ManaStorage.of(player);
        if (manaStorage.receiveMana(sup)) syncMana2Client(player, manaStorage);
    }

    /// 初始化数据到player客户端
    public static void syncSavedData(ServerPlayer player) {
        WindSpeedPacketS2C.sendToClient(player);
        KillBoardSyncPacketS2C.sendToClient(player);
        GlobalCloakSyncPacketS2C.sendToClient(player);
        MeteoriteLocationPacketS2C.refreshMeteorCompass(player);
        BestiarySyncPacketS2C.syncEntries(player);
        ExtraInventorySyncPacketS2C.sendToClient(player, player);
        PlayerPiggyBankContainer.of(player).setChanged(); // 自动同步
        FishingPowerInfoPacketS2C.sendToClient(player);
        VisibilityPacketS2C.sendEcho(player);
        syncMana2Client(player);
        VisibilityPacketS2C.sendTheConstantPostEffect(player);
        SecretFlagSyncPacketS2C.sendToClient(player, IMinecraftServer.of(player.server).confluence$getSecretFlag());
///        CompatibilitySyncPacketS2c.sendToClient(player);
        TeamPacketS2C.sendToClient(player, player);
        DragonChargePlayerConfigPacketS2C.sendToPlayer(player);
        AchievementsDataSyncPacketS2C.sendToPlayer(player);
    }

    /// 将target的数据同步到sendTo
    public static void flushLocalData(ServerPlayer sendTo, ServerPlayer target) {
        ExtraInventorySyncPacketS2C.sendToClient(sendTo, target);
        FlushArmorSetBonusPacketS2C.sendToClient(sendTo, target);
        TeamPacketS2C.sendToClient(sendTo, target);
    }

    /// 同步数据到player客户端
    public static void syncPlayerData(ServerPlayer player) {
        SoulStorage soulStorage = SoulStorage.of(player);
        soulStorage.freshMaxSoul();
        /// 老存档的栏位按旧公式（初始 3 + 仪式）保存；本轮改为初始 4 + 第 1/3/5 次仪式，
        /// 读档时按仪式次数补齐到新公式的栏位数（只升不降，避免覆盖调试/命令设置的更高栏位）。
        SoulSkillStorage skillStorage = SoulSkillStorage.of(player);
        int expectedSlots = SoulcererUtils.getRitualSlotCount(soulStorage.getRitualCount());
        if (skillStorage.getEquippedSoulSkillMaxNumber() < expectedSlots) {
            skillStorage.setEquippedSoulSkillMaxNumber(expectedSlots);
        }
        SoulcererUtils.updateSoulSkillSlots(player);
        /// 灵魂手环系列保留另一条资源；未佩戴时登录仍按旧口径清空未生效的那一条。
        if (!SoulcererUtils.hasBandOfSoul(player)) {
            if (soulStorage.isSoulMode()) {
                ManaStorage.of(player).setCurrentMana(0.0F);
            } else {
                soulStorage.setCurrentSoul(0.0F);
            }
        }
        SoulcererUtils.refreshSoulSkills(player);
        syncMana2Client(player);
        PlayerVoidVaultContainer.of(player).sync(player, true);
        GameEventSystem.INSTANCE.syncAll(player);
        if (player.hasData(ModAttachmentTypes.SOUL_STORAGE)) {
            player.syncData(ModAttachmentTypes.SOUL_STORAGE);
        } else {
            SoulStorage.of(player);
        }
        SoulSkillSyncPacketS2C.sendToClient(player);
        SoulSkillIndexSyncPacketS2C.sendToClient(player);
    }

    public static float getFishingPower(ServerPlayer player) {
        float base = (float) player.getAttributeValue(ConfluenceMagicLib.FISHING_POWER.value());
        FishingSession session = player.fishing == null ? null : IFishingHook.of(player.fishing).confluence$getFishingSession();
        ItemStack rod = session == null ? FishingSession.heldRod(player) : session.rod();
        // 副手抛竿只在临时属性副本中替换钓竿修饰器，保留加算、乘算及属性上限的顺序。
        ItemStack mainHand = player.getMainHandItem();
        if (rod != mainHand) {
            AttributeInstance attribute = player.getAttribute(ConfluenceMagicLib.FISHING_POWER.value());
            if (attribute != null) {
                AttributeInstance evaluated = new AttributeInstance(ConfluenceMagicLib.FISHING_POWER.value(), ignored -> {});
                evaluated.replaceFrom(attribute);
                for (AttributeModifier modifier : mainHand.getAttributeModifiers(EquipmentSlot.MAINHAND).get(ConfluenceMagicLib.FISHING_POWER.value()))
                    evaluated.removeModifier(modifier.getId());
                for (AttributeModifier modifier : rod.getAttributeModifiers(EquipmentSlot.MAINHAND).get(ConfluenceMagicLib.FISHING_POWER.value())) {
                    evaluated.removeModifier(modifier.getId());
                    evaluated.addTransientModifier(modifier);
                }
                base = (float) evaluated.getValue();
            }
        }
        ItemStack baitStack = session == null ? IBait.getFirstBait(player.getInventory()) : session.bait();
        IBait bait = IBait.of(baitStack);
        if (bait != null) base += bait.getBaitBonus() * 100;
        if (EverBeneficial.of(player).isGummyWormUsed()) {
            base += 3.0F;
        }
        if (player.isInFluidType() && TCUtils.hasType(player, TCItems.FLOAT$ON$LIQUID$SURFACE)) {
            base += 5.0F;
        }
        if (player.hasEffect(ModEffects.TIPSY)) {
            base += 5.0F;
        }
        Level level = player.level();
        if (level.isThundering()) {
            base *= 1.2F;
        } else if (level.isRaining()) {
            base *= 1.1F;
        }
        int dayTime = LibDateUtils.getDayTime(level);
        if (LibDateUtils.isWithinDayTime(LibDateUtils._04$30, LibDateUtils._06$00, dayTime)) {
            base *= 1.3F;
        } else if (LibDateUtils.isWithinDayTime(9, 0, 15, 0, dayTime)) {
            base *= 0.8F;
        } else if (LibDateUtils.isWithinDayTime(LibDateUtils._18$00, LibDateUtils._19$30, dayTime)) {
            base *= 1.3F;
        } else if (LibDateUtils.isWithinDayTime(21, 18, 2, 12, dayTime)) {
            base *= 0.8F;
        }
        base *= switch (MoonPhase.of(level)) {
            case FULL_MOON -> 1.1F;
            case WANING_GIBBOUS, WAXING_GIBBOUS -> 1.05F;
            case WAXING_CRESCENT -> 0.95F;
            case NEW_MOON -> 0.9F;
            default -> 1.0F;
        };
        if (BloodMoonGameEvent.INSTANCE.started()) {
            base *= 1.1F;
        }
        return PortEventHandler.postEventWithReturn(new FishingPowerEvent(player, rod, baitStack, base)).getPower();
    }

    public static Tuple<ItemStack, Integer> getMaxDiggingPowerItem(Player player) {
        int max = -1;
        ItemStack ret = ItemStack.EMPTY;
        for (ItemStack itemStack : player.getInventory().items) {
            if (itemStack.isEmpty() || !itemStack.is(ItemTags.PICKAXES)) continue;
            int power = DiggingPower.getPower(itemStack);
            if (power > max) {
                max = power;
                ret = itemStack;
            }
        }
        return new Tuple<>(ret, max);
    }

    public static void consumeItemCount(Iterable<ItemStack> have, Item item, int consumeCount) {
        int count = 0;
        for (ItemStack stack : have) {
            if (stack.is(item) && count < consumeCount) {
                int toConsume = Math.min(stack.getCount(), consumeCount - count);
                stack.shrink(toConsume);
                count += toConsume;
            }
        }
    }

    public static Coins getCoins(Player player, boolean withPiggyBank) {
        Coins coins = withPiggyBank ? decodeCoin(PlayerPiggyBankContainer.of(player).getTotalMoney() + PlayerVoidVaultContainer.of(player).getMoney()) : Coins.createEmpty();
        for (ItemStack stack : Iterables.concat(player.getInventory().items, ExtraInventory.of(player).getAllCoins())) {
            if (!stack.isEmpty() && stack.getItem() instanceof CoinItem coin) {
                coins.increase(coin, stack.getCount());
            }
        }
        return coins;
    }

    public static long getMoney(Player player, boolean withPiggyBank) {
        long res = withPiggyBank ? PlayerPiggyBankContainer.of(player).getTotalMoney() + PlayerVoidVaultContainer.of(player).getMoney() : 0;
        for (ItemStack stack : Iterables.concat(player.getInventory().items, ExtraInventory.of(player).getAllCoins())) {
            if (!stack.isEmpty() && stack.is(ModTags.Items.COINS)) {
                int index = COIN_2_INDEX.applyAsInt(stack.getItem());
                if (index != -1) {
                    res += (long) (stack.getCount() * Math.pow(UPGRADES_COUNT, 3 - index));
                }
            }
        }
        return res;
    }

    public static boolean tryCostMoney(Player player, long cost, boolean withPiggyBank) {
        return tryCostMoney(getMoney(player, withPiggyBank), player, cost, withPiggyBank);
    }

    public static boolean tryCostMoney(long have, Player player, long cost, boolean withPiggyBank) {
        if (have < cost) return false;

        if (withPiggyBank) {
            long res = PlayerPiggyBankContainer.of(player).tryCostMoney(cost);
            if (res == 0) return true;
            have -= cost - res;
            cost = res;
            res = PlayerVoidVaultContainer.of(player).tryCostMoney(player, cost);
            if (res == 0) return true;
            have -= cost - res;
            cost = res;
        }

        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (!stack.isEmpty() && stack.is(ModTags.Items.COINS)) {
                inventory.setItem(i, ItemStack.EMPTY);
            }
        }

        ExtraInventory extraInventory = ExtraInventory.of(player);
        for (int i = 0; i < SIZE_COINS; i++) {
            extraInventory.setCoins(i, ItemStack.EMPTY);
        }
        Coins coins = decodeCoin(have - cost);

        for (Object2IntMap.Entry<CoinItem> entry : coins.copper2PlatinumEntries()) {
            int coin = entry.getIntValue();
            if (coin <= 0) continue;
            CoinItem coinItem = entry.getKey();
            while (coin > UPGRADES_COUNT) {
                inventory.add(new ItemStack(coinItem, UPGRADES_COUNT));
                coin -= UPGRADES_COUNT;
            }
            inventory.add(new ItemStack(coinItem, coin));
        }
        return true;
    }

    /// 扣款：先用手上的钱（背包 + 钱币栏），不够再动存钱罐。
    public static boolean debit(Player player, long cost, boolean withPiggyBank) {
        return tryCostMoney(player, cost, withPiggyBank);
    }

    /// 买下商品：扣款成功后把商品塞进背包，塞不下就掉在脚边。
    public static boolean purchase(Player player, long cost, boolean withPiggyBank, ItemStack result) {
        if (result.isEmpty() || !tryCostMoney(player, cost, withPiggyBank)) return false;
        ItemStack stack = result.copy();
        if (!player.getInventory().add(stack)) player.drop(stack, false);
        return true;
    }

    /// 售出所得按面额发到背包。
    public static boolean credit(Player player, long amount) {
        if (amount < 0) return false;
        giveCoins(player, amount);
        return true;
    }

    /// 从玩家背包的指定槽位卖出物品：槽位内容与卖出时不一致就整笔取消。
    public static boolean creditFromInventory(Player player, int slotIndex, ItemStack expected, long amount, boolean withPiggyBank) {
        if (expected.isEmpty() || slotIndex < 0 || slotIndex >= player.getInventory().getContainerSize())
            return false;
        ItemStack source = player.getInventory().getItem(slotIndex);
        if (!ItemStack.isSameItemSameTags(source, expected) || source.getCount() < expected.getCount())
            return false;
        source.shrink(expected.getCount());
        if (source.isEmpty()) player.getInventory().setItem(slotIndex, ItemStack.EMPTY);
        player.getInventory().setChanged();
        giveCoins(player, amount);
        return true;
    }

    /// 按面额把钱币发到背包；背包放不下就掉在脚边。
    public static void giveCoins(Player player, long amount) {
        if (amount <= 0) return;
        for (Object2IntMap.Entry<CoinItem> entry : decodeCoin(amount).copper2PlatinumEntries()) {
            int count = entry.getIntValue();
            if (count <= 0) continue;
            ItemStack stack = new ItemStack(entry.getKey(), count);
            if (!player.getInventory().add(stack)) player.drop(stack, false);
        }
    }

    public static Coins decodeCoin(long money) {
        if (money < 0) throw new IllegalArgumentException("Money cannot be negative");

        int p = (int) (money / CoinItem.PLATINUM_VALUE);
        money %= CoinItem.PLATINUM_VALUE;
        int g = (int) (money / CoinItem.GOLD_VALUE);
        money %= CoinItem.GOLD_VALUE;
        int s = (int) (money / CoinItem.SILVER_VALUE);
        money %= CoinItem.SILVER_VALUE;
        int c = (int) money; // 铜币

        return new Coins(c, s, g, p);
    }

    public static Coins decodeCoin(int money) {
        return decodeCoin((long) money);
    }

    public static void sortCoins(Player player) {
        ExtraInventory extraInventory = ExtraInventory.of(player);
        Object2IntOpenHashMap<Integer> map = new Object2IntOpenHashMap<>();
        for (int i = 0; i < SIZE_COINS; i++) {
            ItemStack coins = extraInventory.getCoins(i);
            if (coins.isEmpty() || !coins.is(ModTags.Items.COINS)) continue;
            extraInventory.setCoins(i, ItemStack.EMPTY);
            int index = COIN_2_INDEX.applyAsInt(coins.getItem());
            int count = coins.getCount();
            PortDeferredItem<CoinItem> upgrade;
            while (map.addTo(index, count) + count >= UPGRADES_COUNT && (upgrade = INDEX_2_COIN.apply(3 - index).upgrade) != null) {
                map.addTo(index, -UPGRADES_COUNT);
                index = COIN_2_INDEX.applyAsInt(upgrade.get());
                count = 1;
            }
        }
        for (int i = 0, j = 0; i < SIZE_COINS; i++) {
            int count = map.getInt(i);
            if (count <= 0) continue;
            CoinItem coinItem = INDEX_2_COIN.apply(3 - i);
            while (count > MAX_STACK_SIZE) {
                extraInventory.setCoins(j++, new ItemStack(coinItem, MAX_STACK_SIZE));
                count -= MAX_STACK_SIZE;
            }
            if (count > 0) {
                extraInventory.setCoins(j++, new ItemStack(coinItem, count));
            }
        }
    }

    /// @see PlayerDeathInfoPacketS2C#replaceCombatKillPacket(ServerPlayer, Component)
    public static void dropMoney(Player player) {
        if (!ModCommonConfigs.PLAYER_DROPS_MONEY.get()) {
            // 不掉落钱币时把钱币统一收进钱币栏，避免背包里的钱币随死亡掉落
            tryCostMoney(player, 0, false);
            return;
        }
        long money = getMoney(player, false);
        long drops;
        if (player.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) {
            int ratio = LibUtils.switchByDifficulty(player.level(), 2, 3, 4);
            drops = money * ratio / 4;
        } else {
            drops = money;
        }
        drops = PortEventHandler.postEventWithReturn(new DeathCoinDropEvent(player, money, drops)).getAmount();
        if (drops > 0 && tryCostMoney(money, player, drops, false)) {
            ModUtils.dropMoney(drops, player.getX(), player.getY(), player.getZ(), player.level());
        } else {
            drops = 0;
        }

        if (ModCommonConfigs.SHOW_MONEY_DROPS.get()) {
            LibEntityUtils.getOrCreatePersistedData(player).putLong("confluence:drops_money", drops);
        }
    }

    /// 返回死亡界面的复活等待秒数。只统计向该玩家显示血条的存活 Boss。
    public static int getRespawnWaitTime(ServerPlayer player) {
        boolean bossPresent = false;
        for (Entity entity : player.serverLevel().getAllEntities()) {
            if (entity instanceof BaseBoss boss && boss.isAlive() && boss.isBossBarPlayer(player)) {
                bossPresent = true;
                break;
            }
        }
        int seconds = 0;
        if (bossPresent) {
            int min = ModCommonConfigs.BOSS_RESPAWN_TIME_MIN.get();
            int max = ModCommonConfigs.BOSS_RESPAWN_TIME_MAX.get();
            seconds = min == max ? min : player.getRandom().nextInt(Math.min(min, max), Math.max(min, max));
        }
        return PortEventHandler.postEventWithReturn(new RespawnDelayEvent(player, bossPresent, seconds)).getSeconds();
    }

    /// @return true表示魔力值不够
    public static boolean applyAutoGetMana(ServerPlayer player, float currentMana, float extract) {
        if (SoulcererUtils.isSoulMode(player)) {
            return true;
        }
        if (currentMana < extract) {
            if (!TCUtils.hasType(player, AccessoryItems.AUTO$GET$MANA)) return true;
            ItemStack toUse = null;
            for (ItemStack itemStack : player.getInventory().items) {
                if (itemStack.getItem() instanceof ManaPotionItem manaPotion) {
                    int amount = manaPotion.getAmount();
                    if (currentMana + amount < extract) continue;
                    if (toUse == null || amount < ((ManaPotionItem) toUse.getItem()).getAmount())
                        toUse = itemStack;
                    if (amount == 50) break;
                }
            }
            if (toUse == null) return true;
            toUse.finishUsingItem(player.level(), player);
        }
        return false;
    }

    public static boolean couldPerformEmptyTargetSweep(Player player) {
        if (!player.isAutoSpinAttack()) {
            ItemStack stack = player.getMainHandItem();
///            if (BetterCombatHelper.hasWeaponAttributes(stack)) return false;
            return stack.canPerformAction(ToolActions.SWORD_SWEEP) && stack.getItem() instanceof ISpecialSweepWeapon weapon && weapon.hasSpecialSweep();
        }
        return false;
    }

    /// 结算一次横扫（服务端）。空挥和回击附魔共用这一套判定，扫到的目标都算"剑自带的范围伤害"：
    /// 同一个 [范围][BaseSwordItem#getSpecialSweepArea]、同样走伤害管线
    /// （[IPortEnchantmentHelperExtension#doPostAttackEffects]），所以武器自身的命中效果也会照常触发。
    ///
    /// @param player           挥扫的玩家
    /// @param damage           固定伤害；`<= 0` 表示用原版横扫的伤害公式
    /// @param requiredStrength 需要的最低攻击蓄力：空挥要求满蓄力 1，回击是命中之后的追加所以传 0
    /// @param resetStrength    是否重置攻击蓄力，只有真正挥空时才该重置
    public static void performSweep(ServerPlayer player, float damage, float requiredStrength, boolean resetStrength) {
        if (player.getAttackStrengthScale(0.5F) < requiredStrength - Mth.EPSILON) return;
        float baseDamage = damage;
        if (baseDamage <= 0.0F) {
            float attackDamage = (float) player.getAttributeValue(LibAttributes.getAttackDamage());
            baseDamage = 1.0F + (float) player.getAttributeValue(PortLib.SWEEPING_DAMAGE_RATIO) * attackDamage;
        }
        PlayerAboutToEmptyTargetSweepEvent event = PortEventHandler.postEventWithReturn(new PlayerAboutToEmptyTargetSweepEvent(player, baseDamage));
        if (event.isCanceled()) return;
        float amount = event.getAttackDamage();
        DamageSource source = player.damageSources().playerAttack(player);
        double entityReachSq = Mth.square(player.entityInteractionRange());
        for (Entity target : LibEntityUtils.areaTargets(player.level(), player, BaseSwordItem.getSpecialSweepArea(player), candidate -> {
            LivingEntity living = LibEntityUtils.effectTarget(candidate);
            return living != null && LibEntityUtils.allowsAttack(player, candidate)
                    && (!(living instanceof ArmorStand stand) || !stand.isMarker())
                    && player.distanceToSqr(candidate) < entityReachSq;
        })) {
            LivingEntity living = LibEntityUtils.effectTarget(target);
            if (living != null)
                living.knockback(0.4F, Mth.sin(player.getYRot() * Mth.DEG_TO_RAD), -Mth.cos(player.getYRot() * Mth.DEG_TO_RAD));
            hurtBySweep(target, source, amount);
            IPortEnchantmentHelperExtension.doPostAttackEffects(player.serverLevel(), target, source);
        }
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, player.getSoundSource(), 1.0F, 1.0F);
        player.sweepAttack();
        player.swing(InteractionHand.MAIN_HAND, false);
        if (resetStrength) player.resetAttackStrengthTicker();
        if (player.getMainHandItem().getItem() instanceof ISpecialSweepWeapon weapon) weapon.onSpecialSweep(player);
    }

    /// 横扫对单个目标的伤害结算。
    ///
    /// 回击要打的目标刚被这一刀打中，而 [LivingEntity#hurt] 在 `invulnerableTime > 10`
    /// 且伤害不高于 `lastHurt` 时会直接返回 false：同一刻的第二次命中会被受击无敌帧吃掉，
    /// 所以这里临时放行无敌帧，命中后把无敌帧按原样还回去。
    private static void hurtBySweep(Entity target, DamageSource source, float amount) {
        if (!(target instanceof LivingEntity living) || living.invulnerableTime <= 10) {
            target.hurt(source, amount);
            return;
        }
        int invulnerableTime = living.invulnerableTime;
        living.invulnerableTime = 0;
        try {
            living.hurt(source, amount);
        } finally {
            living.invulnerableTime = invulnerableTime;
        }
    }

    public static boolean shouldSkipConsumeAmmo(Player player) {
        if (player.hasEffect(ModEffects.AMMO_BOX) && player.getRandom1211().nextFloat() < 0.2F) {
            return true;
        }
        return LibMathUtils.checkChance(ModArmorBonus.getValue(player, ModArmorBonus.SKIP$CONSUME$AMMO$CHANCE), player.getRandom1211());
    }

    public static boolean skipHealIfOnFire(Player player) {
        return ModCommonConfigs.TERRA_STYLE_FIRE_DAMAGE.get() && player.isOnFire();
    }

    public static float applyTerraFire(DamageSource damageSource, float amount) {
        if (ModCommonConfigs.TERRA_STYLE_FIRE_DAMAGE.get() && damageSource.is(DamageTypeTags.IS_FIRE)) {
            return amount * 4;
        }
        return amount;
    }

    public static void applySunflowerEffect(ServerPlayer player, ServerLevel level, long gameTime) {
        if (gameTime % 200 == 0) {
            ILevelChunkSection iSection = DynamicBiomeUtils.getISection(level, player.blockPosition());
            if (iSection != null && ModBlockCounters.SUNFLOWER.get(iSection.confluence$getBlockCounts()) > 0) {
                player.addEffect(new MobEffectInstance(ModEffects.HAPPY.get(), 220));
            }
        }
    }

    public static void flushPrimitiveValueData(ServerPlayer player) {
        FishingPowerInfoPacketS2C.sendToClient(player);
        VisibilityPacketS2C.sendEcho(player);
    }

    public static void askForSoftcore(ServerPlayer player) {
        if (ModCommonConfigs.STOP_ASK_FOR_SOFTCORE.get()) return;
        ServerLevel overworld = player.server.getLevel(OverworldUtils.dimension());
        if (overworld == null) return;
        if (overworld.getGameRules().getRule(GameRules.RULE_KEEPINVENTORY).get()) return;
        if (ConfluenceData.get(overworld).isStopAskForSoftcore()) return;
        PortPacketDistributor.sendToPlayer(player, new AskForSoftcorePacket(true));
    }

    /// 判断主背包与副手是否持有目标物品，不比较物品组件。
    public static boolean hasItemInInventory(Player player, Item item) {
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(item)) {
                return true;
            }
        }
        for (ItemStack stack : player.getInventory().offhand) {
            if (stack.is(item)) {
                return true;
            }
        }
        return false;
    }

    /// 血月夜晚的水中捕获可替换为生物；仅成功生成时返回 true，失败则保留原鱼获。
    public static boolean tryCatchBloodMoonMob(ServerPlayer player, FishingHook hook, @Nullable FishingSession session) {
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
}
