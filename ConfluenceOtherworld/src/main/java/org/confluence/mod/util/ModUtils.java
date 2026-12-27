package org.confluence.mod.util;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.cauldron.CauldronInteraction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.confluence.lib.common.LibAttributes;
import org.confluence.lib.common.block.StateProperties;
import org.confluence.lib.common.entity.PartHitTarget;
import org.confluence.lib.util.LibEntityUtils;
import org.confluence.lib.util.LibMathUtils;
import org.confluence.lib.util.LibUtils;
import org.confluence.mod.Confluence;
import org.confluence.mod.api.SecretFlagMatcher;
import org.confluence.mod.api.event.loot.EnemyCoinDropEvent;
import org.confluence.mod.common.ModCommonConfigs;
import org.confluence.mod.common.attachment.PlayerPiggyBankContainer;
import org.confluence.mod.common.block.common.AetheriumCauldronBlock;
import org.confluence.mod.common.block.common.HoneyCauldronBlock;
import org.confluence.mod.common.component.LootComponent;
import org.confluence.mod.common.data.map.CreatureDefinition;
import org.confluence.mod.common.data.saved.GlobalCloakData;
import org.confluence.mod.common.data.saved.HardmodeConvertor;
import org.confluence.mod.common.data.saved.KillBoard;
import org.confluence.mod.common.entity.MoneyDropSource;
import org.confluence.mod.common.entity.boss.BaseBoss;
import org.confluence.mod.common.entity.boss.BossOwnedEntity;
import org.confluence.mod.common.entity.boss.BossSummons;
import org.confluence.mod.common.entity.boss.WallOfFlesh;
import org.confluence.mod.common.entity.monster.difficulty.CreatureDifficultyScaling;
import org.confluence.mod.common.gameevent.GameEventSystem;
import org.confluence.mod.common.init.*;
import org.confluence.mod.common.init.block.FunctionalBlocks;
import org.confluence.mod.common.init.block.NatureBlocks;
import org.confluence.mod.common.init.block.OreBlocks;
import org.confluence.mod.common.init.entity.BossEntities;
import org.confluence.mod.common.init.entity.MonsterEntities;
import org.confluence.mod.common.init.item.*;
import org.confluence.mod.common.summoner.attachmentEntity.AttachmentEntityDamageSource;
import org.confluence.mod.mixed.IMinecraftServer;
import org.confluence.mod.mixed.IWorldOptions;
import org.confluence.mod.network.s2c.SecretFlagSyncPacketS2C;
import org.confluence.terra_curio.TerraCurio;
import org.confluence.terra_curio.util.TCUtils;
import org.confluence.terra_furniture.TerraFurniture;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Set;

import static org.confluence.mod.common.item.common.CoinItem.UPGRADES_COUNT;

public final class ModUtils {
    public static final Set<String> CONFLUENCE_NAMESPACES = Set.of(Confluence.MODID, TerraCurio.MODID, TerraFurniture.MODID);
    public static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static void dropMoney(int amount, double x, double y, double z, Level level) {
        int copper_count = amount % UPGRADES_COUNT;
        int i = ((amount - copper_count) / UPGRADES_COUNT);
        int silver_count = i % UPGRADES_COUNT;
        int j = ((i - silver_count) / UPGRADES_COUNT);
        int golden_count = j % UPGRADES_COUNT;
        int k = (j - golden_count) / UPGRADES_COUNT;
        LibEntityUtils.createItemEntity(ModItems.COPPER_COIN.get(), copper_count, x, y, z, level, 0);
        LibEntityUtils.createItemEntity(ModItems.SILVER_COIN.get(), silver_count, x, y, z, level, 0);
        LibEntityUtils.createItemEntity(ModItems.GOLD_COIN.get(), golden_count, x, y, z, level, 0);
        LibEntityUtils.createItemEntity(ModItems.PLATINUM_COIN.get(), k, x, y, z, level, 0);
    }

    public static void dropMoney(long amount, double x, double y, double z, Level level) {
        while (amount > 0x3F3F3F3F) {
            dropMoney(0x3F3F3F3F, x, y, z, level);
            amount -= 0x3F3F3F3F;
        }
        dropMoney((int) amount, x, y, z, level);
    }

    public static <T> boolean isFromConfluence(Registry<T> registry, T obj) {
        ResourceLocation key = registry.getKey(obj);
        return key != null && CONFLUENCE_NAMESPACES.contains(key.getNamespace());
    }

    public static boolean isWaterBottle(ItemStack itemStack) {
        return itemStack.is(PotionItems.BOTTLED_WATER) || itemStack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).is(Potions.WATER);
    }

    /// 在触发点附近选择落点。地表高差超过 50 格时沿用触发点高度。
    public static Vec3 getBossSpawnPosition(ServerLevel level, BlockPos pos, boolean onSurface) {
        double x = LibMathUtils.randomFromTo(level.random, pos.getX() + 0.5, 30.0, 50.0);
        double z = LibMathUtils.randomFromTo(level.random, pos.getZ() + 0.5, 30.0, 50.0);
        double y = (onSurface ? level.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z)) : pos.getY()) + 0.5;
        if (Math.abs(pos.getY() - y) > 50) {
            y = pos.getY();
        }
        return new Vec3(x, y, z);
    }

    public static void summonBoss(ServerLevel level, BlockPos pos, @Nullable BaseBoss boss, boolean onSurface) {
        if (boss == null) return;
        boss.setPos(getBossSpawnPosition(level, pos, onSurface));
        BossSummons.summon(level, boss, MobSpawnType.EVENT, null);
    }

    public static void summonBoss(ServerLevel level, BlockPos pos, @Nullable BaseBoss boss) {
        summonBoss(level, pos, boss, true);
    }

    /// 该维度里是否已经存在这种 Boss。用于避免暗影珠 / 猩红之心重复召唤同一个 Boss。
    public static boolean hasBossPresent(ServerLevel level, EntityType<?> type) {
        for (Entity entity : level.getAllEntities()) {
            if (entity.isAlive() && entity.getType() == type) {
                return true;
            }
        }
        return false;
    }

    public static @Nullable BlockState getLeadAnvilDamage(BlockState state, DirectionProperty FACING) {
        Block block = state.getBlock();
        if (block == FunctionalBlocks.LEAD_ANVIL.get()) {
            return FunctionalBlocks.CHIPPED_LEAD_ANVIL.get().defaultBlockState().setValue(FACING, state.getValue(FACING));
        } else if (block == FunctionalBlocks.CHIPPED_LEAD_ANVIL.get()) {
            return FunctionalBlocks.DAMAGED_LEAD_ANVIL.get().defaultBlockState().setValue(FACING, state.getValue(FACING));
        } else if (block == FunctionalBlocks.DAMAGED_LEAD_ANVIL.get()) {
            return null;
        }
        return state;
    }

    public static void enemyDropMoney(LivingEntity living, ServerLevel level, DamageSource damageSource) {
        double amount = getLivingBaseMoneyDrops(living, level);

        if (living.hasEffect(ModEffects.MIDAS)) {
            amount *= Mth.nextDouble(living.getRandom(), 1.3, 1.49);
        }
        if (ModUtils.isHardmode()) {
            amount *= 1.6;
        }
        if (KillBoard.INSTANCE.isDefeated(BossEntities.PLANTERA.get())) {
            amount *= 1.5;
        }
        if (amount <= 0) return;
        amount = NeoForge.EVENT_BUS.post(new EnemyCoinDropEvent(living, damageSource, (int) amount)).getAmount();
        if (amount > 0 && damageSource instanceof AttachmentEntityDamageSource source && source.getOwner() != null && TCUtils.hasType(source.getOwner(), AccessoryItems.AUTO$GET$COIN)) {
            Coins coins = PlayerUtils.decodeCoin((long) amount);
            if (coins.platinum() > 0 || coins.gold() > 0) {
                living.playSound(ModSoundEvents.COINS_LARGE.get());
            } else if (coins.silver() > 0) {
                living.playSound(ModSoundEvents.COINS_MEDIUM.get());
            } else {
                living.playSound(ModSoundEvents.COINS_SMALL.get());
            }
            amount = PlayerPiggyBankContainer.placeCoins(PlayerPiggyBankContainer.of(source.getOwner()), (int) amount);
        }
        if (amount > 0) {
            Vec3 position = living instanceof WallOfFlesh wall ? wall.getCoinDropPosition(damageSource) : new Vec3(living.getX(), living.getEyeY() - 0.3, living.getZ());
            dropMoney((int) amount, position.x, position.y, position.z, level);
        }
    }

    public static boolean canDropHalloweenWeapon(LivingEntity living) {
        double coins = getLivingBaseMoneyDrops(living, living.level());
        AttributeInstance attack = living.getAttribute(LibAttributes.getAttackDamage());
        return coins > 0 && coins < 500 && living.getArmorValue() < 20 && (attack == null || attack.getValue() < 40);
    }

    public static double getLivingBaseMoneyDrops(LivingEntity living, Level level) {
        if (living instanceof MoneyDropSource source && !source.allowsMoneyDrops()) return 0.0;
        AttributeInstance attack = living.getAttribute(LibAttributes.getAttackDamage());
        AttributeInstance armor = living.getAttribute(Attributes.ARMOR);
        AttributeInstance knockbackResistance = living.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        double healthFactor = living.getMaxHealth() * 0.15;
        double attackFactor = attack == null ? 0.0 : attack.getValue() * 0.25;
        double armorFactor = armor == null ? 0.0 : armor.getValue() * 0.1;
        double knockbackResistanceFactor = knockbackResistance == null ? 10.0 : (1.0 + knockbackResistance.getValue()) * 10.0;
        double difficultyFactor = CreatureDifficultyScaling.isManaged(living)
                ? LibUtils.getDifficultyId(level) * 0.375
                : level.getCurrentDifficultyAt(living.blockPosition()).getEffectiveDifficulty() * 0.5;
        return Math.min(Math.round((healthFactor + attackFactor + armorFactor + knockbackResistanceFactor) * difficultyFactor) * 7.0, 100000);
    }

    /// 不可破坏物品无法附魔耐久与经验修补
    public static boolean supportsEnchantment(ItemStack stack, Holder<Enchantment> enchantment) {
        boolean supportedItem = stack.is(enchantment.value().definition().supportedItems());
        if (stack.has(DataComponents.UNBREAKABLE)) {
            return supportedItem && !enchantment.is(Enchantments.UNBREAKING) && !enchantment.is(Enchantments.MENDING);
        }
        return supportedItem;
    }

    /// 由于暮色森林使原版的该方法会访问区块，于是复制一份来用
    ///
    /// @see Level#isRainingAt(BlockPos)
    public static boolean isRainingAt(ServerLevel level, BlockPos pos) {
        if (!level.isRaining()) return false;
        if (!level.canSeeSky(pos)) return false;
        ChunkAccess chunk = LibUtils.getChunkIfLoaded(level, pos);
        if (chunk == null || chunk.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ()) > pos.getY()) {
            return false;
        }
        Holder<Biome> biome = LibUtils.getBiomeManagerThatChunkMustBeLoaded(level).getBiome(pos);
        if (biome.is(Biomes.THE_VOID)) return false;
        return biome.value().getPrecipitationAt(pos) == Biome.Precipitation.RAIN;
    }

    public static void makeItemAntigravity(ItemEntity entity) {
        if (entity.getItem().is(ModTags.Items.ANTIGRAVITY)) {
            entity.setNoGravity(true);
        }
    }

    /// 铁砧是否能强制合并两个相同物品
    public static boolean couldAnvilForceMerge(ItemStack itemStack) {
        return isFromConfluence(BuiltInRegistries.ITEM, itemStack.getItem());
    }

    /// 创造模式下用空桶采集本模组的蜂蜜、虚空液体时，只消去液体，不额外发放桶。
    ///
    /// @return 是否已接管本次交互
    public static boolean creativeBucketPickup(Player player, Level level, BlockPos blockPos, ItemStack itemStack) {
        if (!itemStack.is(Items.BUCKET) || !player.hasInfiniteMaterials()) return false;
        FluidState fluidState = level.getFluidState(blockPos);
        if (!fluidState.isSource()) return false;
        FluidType fluidType = fluidState.getType().getFluidType();
        if (fluidType != ModFluids.HONEY.type().get() && fluidType != ModFluids.VOID.type().get())
            return false;
        BlockState blockState = level.getBlockState(blockPos);
        if (!(blockState.getBlock() instanceof BucketPickup bucketPickup)) return false;
        if (level.isClientSide) return true;
        bucketPickup.pickupBlock(player, level, blockPos, blockState);
        bucketPickup.getPickupSound(blockState).ifPresent(soundEvent -> player.playSound(soundEvent, 1.0F, 1.0F));
        level.gameEvent(player, GameEvent.FLUID_PICKUP, blockPos);
        player.awardStat(Stats.ITEM_USED.get(itemStack.getItem()));
        return true;
    }

    public static void registerCauldronInteractions() {
        CauldronInteraction.INTERACTIONS.values().forEach(map -> {
            Map<Item, CauldronInteraction> interactionMap = map.map();
            interactionMap.put(ToolItems.BOTTOMLESS_WATER_BUCKET.get(), CauldronInteraction.FILL_WATER);
            interactionMap.put(ToolItems.BOTTOMLESS_LAVA_BUCKET.get(), CauldronInteraction.FILL_LAVA);
            interactionMap.put(ToolItems.BOTTOMLESS_HONEY_BUCKET.get(), HoneyCauldronBlock.FILL_HONEY);
            interactionMap.put(ToolItems.BOTTOMLESS_SHIMMER_BUCKET.get(), AetheriumCauldronBlock.FILL_AETHERIUM);
            interactionMap.put(ToolItems.HONEY_BUCKET.get(), HoneyCauldronBlock.FILL_HONEY);
            interactionMap.put(ToolItems.HOLY_WATER_BUCKET.get(), CauldronInteraction.FILL_WATER);
            interactionMap.put(ToolItems.HOLY_LAVA_BUCKET.get(), CauldronInteraction.FILL_LAVA);
            interactionMap.put(ToolItems.HOLY_HONEY_BUCKET.get(), HoneyCauldronBlock.FILL_HONEY);
            interactionMap.put(ToolItems.HOLY_SHIMMER_BUCKET.get(), AetheriumCauldronBlock.FILL_AETHERIUM);
            interactionMap.put(NatureBlocks.AETHERIUM_BLOCK.asItem(), AetheriumCauldronBlock.FILL_AETHERIUM);
        });
        CauldronInteraction.EMPTY.map().put(PotionItems.BOTTLED_WATER.get(), (state, level, pos, player, hand, stack) -> {
            if (!level.isClientSide) {
                Item item = stack.getItem();
                player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, PotionItems.BOTTLE.toStack()));
                player.awardStat(Stats.USE_CAULDRON);
                player.awardStat(Stats.ITEM_USED.get(item));
                level.setBlockAndUpdate(pos, Blocks.WATER_CAULDRON.defaultBlockState());
                level.playSound(null, pos, SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
                level.gameEvent(null, GameEvent.FLUID_PLACE, pos);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        });
        CauldronInteraction.WATER.map().put(PotionItems.BOTTLE.get(), (state, level, pos, player, hand, stack) -> {
            if (!level.isClientSide) {
                Item item = stack.getItem();
                player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, PotionItems.BOTTLED_WATER.toStack()));
                player.awardStat(Stats.USE_CAULDRON);
                player.awardStat(Stats.ITEM_USED.get(item));
                LayeredCauldronBlock.lowerFillLevel(state, level, pos);
                level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 1.0F, 1.0F);
                level.gameEvent(null, GameEvent.FLUID_PICKUP, pos);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        });
        CauldronInteraction.WATER.map().put(PotionItems.BOTTLED_WATER.get(), (state, level, pos, player, hand, stack) -> {
            if (state.getValue(LayeredCauldronBlock.LEVEL) == 3) {
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            } else if (!level.isClientSide) {
                player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, PotionItems.BOTTLE.toStack()));
                player.awardStat(Stats.USE_CAULDRON);
                player.awardStat(Stats.ITEM_USED.get(stack.getItem()));
                level.setBlockAndUpdate(pos, state.cycle(LayeredCauldronBlock.LEVEL));
                level.playSound(null, pos, SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
                level.gameEvent(null, GameEvent.FLUID_PLACE, pos);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        });
    }

    /// 决定护士是否能治疗
    public static boolean isDebuff(MobEffectInstance instance) {
        return instance.getEffect().value().getCategory() == MobEffectCategory.HARMFUL && !instance.getCures().contains(ModEffects.CANNOT_REMOVE_BY_NURSE);
    }

    public static boolean useKey(ItemStack carried, ItemStack onSlot, Player player) {
        if ((carried.is(ToolItems.GOLDEN_DUNGEON_KEY) && onSlot.is(ConsumableItems.GOLDEN_LOCK_BOX)) ||
                (carried.is(ToolItems.SHADOW_KEY) && onSlot.is(ConsumableItems.OBSIDIAN_LOCK_BOX))
        ) {
            if (player instanceof ServerPlayer serverPlayer && LootComponent.open(serverPlayer, onSlot)) {
                if (!serverPlayer.hasInfiniteMaterials()) {
                    if (carried.is(ToolItems.GOLDEN_DUNGEON_KEY)) {
                        carried.shrink(1);
                    }
                    onSlot.shrink(1);
                }
            }
            return true;
        }
        return false;
    }

    public static boolean shouldDisplayTeam() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        return server != null && !server.isSingleplayer();
    }

    public static boolean isHardmode() {
        return SecretFlagMatcher.matchesSecretFlag(IWorldOptions.HARDMODE);
    }

    public static void prepareHardmode() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) return;
        IMinecraftServer.of(server).confluence$updateSecretFlag(IWorldOptions.HARDMODE);
        SecretFlagSyncPacketS2C.sendToAll(IMinecraftServer.of(server).confluence$getSecretFlag());
        GlobalCloakData.INSTANCE.reveal(OreBlocks.CHLOROPHYTE_ORE.get().defaultBlockState());
        HardmodeConvertor.INSTANCE.start(server);
    }

    /// 对所有能追溯到 Boss 本体的伤害统一应用数据包倍率。
    ///
    /// 该入口位于护甲、抗性和暴击等后续减伤之前，因此普通近战、固定接触伤害以及
    /// Boss 所有的弹幕共享完全相同的基础伤害倍率，不需要每个攻击类重复读取 JSON。
    public static void applyBossDefinitionDamage(LivingIncomingDamageEvent event, LivingEntity victim, DamageSource source) {
        Entity attacker = LibEntityUtils.getOwner(source);
        if (attacker instanceof PartHitTarget part) {
            attacker = part.encounterOwner();
        }
        if (attacker instanceof BossOwnedEntity owned) {
            attacker = owned.getBossOwner();
        }
        if (!(attacker instanceof BaseBoss boss) || boss == victim) return;

        double multiplier = CreatureDefinition.get(boss.getType()).boss().damageMultiplierOr(1.0D) * ModCommonConfigs.BOSS_ATTRIBUTES_MULTIPLIER_DAMAGE.get();
        if (multiplier != 1.0D) {
            event.setAmount((float) Math.max(0.0D, event.getAmount() * multiplier));
        }
    }

    public static boolean shouldDenyNatureSpawn() {
        return GameEventSystem.anyInvasionStarted(); // todo 日食，四柱
    }

    /// 把即将生成的生物替换成独立类型；位置、朝向与速度保持一致。
    ///
    /// 返回 null 表示创建失败，调用方需要退回到直接修改原生物的做法。
    public static <T extends Mob> @Nullable T replaceSpawn(ServerLevel level, Mob original, EntityType<T> replacementType) {
        T replacement = replacementType.create(level);
        if (replacement == null) return null;
        replacement.moveTo(original.getX(), original.getY(), original.getZ(), original.getYRot(), original.getXRot());
        replacement.setYHeadRot(original.getYHeadRot());
        replacement.yBodyRot = original.yBodyRot;
        replacement.setDeltaMovement(original.getDeltaMovement());
        return replacement;
    }

    /// 按游戏阶段、天气、群系和秘密种子选择替换生物。
    ///
    /// 返回 null 表示不替换，调用方继续使用原生物。
    public static @Nullable EntityType<? extends Mob> replacementType(ServerLevel level, Mob mob, MobSpawnType reason) {
        BlockPos pos = mob.blockPosition();
        if (mob.getType() == EntityType.PHANTOM && (reason == MobSpawnType.NATURAL || reason == MobSpawnType.EVENT)
                && (isHardmode() || ModSecretSeeds.NEVER_SLEEP.match(level)))
            return MonsterEntities.NIGHTMARE.get();
        if (mob.getType() == EntityType.ZOMBIE) {
            if (OverworldUtils.isSnowy(level.getBiome(pos))) {
                return mob.getRandom().nextFloat() < 0.01F ? MonsterEntities.PINK_FROZEN_ZOMBIE.get() : MonsterEntities.FROZEN_ZOMBIE.get();
            }
            if (isRainingAt(level, pos)) return MonsterEntities.RAINCOAT_ZOMBIE.get();
            if (mob.getRandom().nextInt(100) == 0) return MonsterEntities.SLIME_ZOMBIE.get();
        } else if (mob.getType() == EntityType.SKELETON) {
            if (!level.canSeeSky(pos) && mob.getRandom().nextFloat() < 0.01F)
                return MonsterEntities.UNDEAD_MINER.get();
        } else if (reason == MobSpawnType.NATURAL && mob.getType() != MonsterEntities.GOLDEN_SLIME.get()
                && mob.getType().is(ModTags.EntityTypes.GOLDEN_SLIME_REPLACEABLE)
                && (ModSecretSeeds.CELEBRATIONMK10.match() || ModSecretSeeds.GET_FIXED_BOI.match())
                && mob.getRandom().nextInt(180) == 0) {
            return MonsterEntities.GOLDEN_SLIME.get();
        }
        return null;
    }

    public static boolean shouldDenyGrab(Player player, BlockPos pos, BlockState state) {
        return !player.mayInteract(player.level(), pos) ||
                state.hasBlockEntity() ||
                state.is(ModTags.Blocks.SHOULD_DENY_GRAB) ||
                state.hasProperty(StateProperties.HORIZONTAL_TWO_PART) ||
                state.hasProperty(StateProperties.VERTICAL_TWO_PART) ||
                state.hasProperty(StateProperties.HORIZONTAL_FOUR_PART) ||
                state.hasProperty(StateProperties.VERTICAL_FOUR_PART) ||
                state.isAir() || state.liquid() ||
                state.getDestroySpeed(player.level(), pos) < 0.0F;
    }
}
