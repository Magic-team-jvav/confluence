package org.confluence.mod.common.worldgen.secret_seed;

import com.google.common.collect.Lists;
import com.mojang.serialization.Codec;
import it.unimi.dsi.fastutil.longs.Long2ObjectArrayMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.objects.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.Weight;
import net.minecraft.util.random.WeightedEntry;
import net.minecraft.util.random.WeightedRandomList;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.*;
import net.minecraft.world.level.biome.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import org.confluence.lib.util.*;
import org.confluence.mod.common.block.functional.crafting.SolidifierBlock;
import org.confluence.mod.common.data.saved.KillBoard;
import org.confluence.mod.common.entity.monster.DemonEye;
import org.confluence.mod.common.entity.monster.humanoid.Zombie;
import org.confluence.mod.common.entity.monster.slime.BaseSlime;
import org.confluence.mod.common.entity.monster.slime.VariantSlime;
import org.confluence.mod.common.entity.npc.TownPopulation;
import org.confluence.mod.common.gameevent.SlimeRainGameEvent;
import org.confluence.mod.common.init.ModLootTables;
import org.confluence.mod.common.init.ModSecretSeeds;
import org.confluence.mod.common.init.block.FunctionalBlocks;
import org.confluence.mod.common.init.block.ModBlocks;
import org.confluence.mod.common.init.block.NatureBlocks;
import org.confluence.mod.common.init.entity.BossEntities;
import org.confluence.mod.common.init.entity.MonsterEntities;
import org.confluence.mod.common.init.item.ConsumableItems;
import org.confluence.mod.common.init.item.MaterialItems;
import org.confluence.mod.common.init.item.ModItems;
import org.confluence.mod.util.ModUtils;
import org.confluence.mod.util.OverworldUtils;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Supplier;

import static org.confluence.lib.util.LibGeometryUtils.ellipsoidPos;
import static org.confluence.lib.util.LibStructureUtils.lineSet;

/// [Wiki](https://terraria.wiki.gg/zh/wiki/Skyblock)
///
/// # 尚未实现
///
/// 以下 Skyblock 特性依赖模组目前没有的系统或物品，暂未实现：
/// - 祭坛/地牢砖/地狱锻造台/神庙砖的“世界中不存在该方块”全局计数，以及对应的 Boss 补发
///   （克苏鲁之眼掉祭坛、世吞/脑怪掉地牢砖并解锁哥布林军队与旅商左轮、骷髅王掉地狱锻造台、
///   世纪之花掉镐锯与神庙砖、石巨人掉神庙陷阱）；需要新增全局方块计数与存档字段。
/// - 无祭坛时克苏鲁之眼的重复自然生成；同样依赖祭坛计数。
/// - 机械 Boss 与海盗入侵的自然生成；模组没有对应的自然触发，海盗入侵仍在未发布事件开关后。
/// - 季节史莱姆（兔子史莱姆/礼物史莱姆）的 3/8 生成率；模组没有季节变体。
/// - 丛林 Hive/Honey/Herb 史莱姆；缺少对应实体或掉落物。
/// - 传送带史莱姆（缺少传送带物品）、地狱史莱姆（地狱维度由独立生成器负责）、
///   尖刺史莱姆（仅 For the Worthy，且未处理该秘密种子组合）。
/// - 僵尸掉落镰刀；模组尚未加入普通镰刀物品。
/// - 低方块阈值（lowTiles，世界中方块少于 10%）门控；模组没有全局 tile 统计。
/// - 冰雪/沙漠群系 300 格阈值；模组用群系标签而不是格子计数。
/// - 城镇 NPC 的 +33% 攻击速度；NPC 没有攻速模型（+50% 攻击力已实现）。
/// - 旧人与邪教徒在地表地牢砖上生成；依赖地牢砖计数与生成规则。
/// - 秘密种子组合的岛屿变体（Not the Bees、Celebration Mk10、For the Worthy、No Traps、
///   Remix、Such great heights、Waterpark 等）；需要世界生成侧实现。
public class Skyblock extends SecretSeed {
    public Skyblock(long flag, ResourceLocation id) {
        super(flag, id);
    }

    @Override
    public boolean match(String seed) {
        return "skyblock".equals(seed) || "sky block".equals(seed);
    }

    /// 天空之岛的额外掉落，由 {@code LivingEntityEvents#drops$Low} 调用。
    ///
    /// 史莱姆部分按 1.4.5.8 源码 `NPC.AI_001_Slimes` 的 Skyblock 分支还原：
    /// 最多尝试 5 次（史莱姆雨 +2），每次先判通用额外掉落（1/15，走 `SLIME_CARRY` 战利品表），
    /// 失败后再判特殊池（1/20）；特殊池在地表及以上时，满月必定、否则 1/2 进入种子/橡实分支。
    ///
    /// 僵尸有 1/2 概率掉落 5–20 个木材；官方镰刀尚未加入，暂缺。
    /// 击败克苏鲁之眼后，恶魔眼有 1/50 概率掉落可疑眼球。
    public static void addExtraDrops(LivingEntity living, ServerLevel level, double x, double y, double z, Collection<ItemEntity> drops) {
        if (!ModSecretSeeds.SKYBLOCK.match(level)) return;
        RandomSource random = living.getRandom();

        if (living instanceof BaseSlime slime) {
            if (living instanceof VariantSlime || !OverworldUtils.aboveSurface(y)) return;
            if (slime.getType() == MonsterEntities.PINK_SLIME.get()
                    || slime.getType() == MonsterEntities.BLACK_SLIME.get()
                    || slime.getType() == MonsterEntities.BABY_SLIME.get()) return;
            int tries = 5;
            if (SlimeRainGameEvent.INSTANCE.started()) tries += 2;
            boolean fullMoon = level.getMoonPhase() == 0;
            for (int i = 0; i < tries; i++) {
                if (random.nextInt(15) == 0) {
                    addSlimeCarry(level, living, drops);
                    return;
                }
                if (random.nextInt(20) != 0) continue;
                if (fullMoon || random.nextBoolean()) {
                    ItemStack bonus = random.nextBoolean()
                            ? new ItemStack(Items.OAK_SAPLING)
                            : new ItemStack(rollSlimeSeed(random));
                    drops.add(new ItemEntity(level, x, y, z, bonus));
                }
                return;
            }
        } else if (living instanceof Zombie) {
            if (random.nextFloat() < 0.5F) {
                drops.add(new ItemEntity(level, x, y, z, new ItemStack(Items.OAK_LOG, random.nextInt(16) + 5)));
            }
        } else if (living instanceof DemonEye) {
            if (KillBoard.INSTANCE.isDefeated(BossEntities.EYE_OF_CTHULHU.get()) && random.nextInt(50) == 0) {
                drops.add(new ItemEntity(level, x, y, z, new ItemStack(ConsumableItems.SUSPICIOUS_LOOKING_EYE.get())));
            }
        }
    }

    /// 与源码一致：1/50 蘑菇草种子，否则 1/10 丛林草种子，否则普通草种子。
    private static Item rollSlimeSeed(RandomSource random) {
        if (random.nextInt(50) == 0) return ModItems.MUSHROOM_GRASS_SEED.get();
        if (random.nextInt(10) == 0) return ModItems.JUNGLE_GRASS_SEED.get();
        return ModItems.GRASS_SEED.get();
    }

    /// 复用 `SLIME_CARRY` 战利品表发放通用额外掉落。
    private static void addSlimeCarry(ServerLevel level, LivingEntity living, Collection<ItemEntity> drops) {
        LootTable table = level.getServer().getLootData().getLootTable(ModLootTables.SLIME_CARRY);
        LootParams params = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, living.position())
                .withParameter(LootContextParams.THIS_ENTITY, living)
                .create(LootContextParamSets.GIFT);
        for (ItemStack stack : table.getRandomItems(params)) {
            if (!stack.isEmpty()) {
                drops.add(new ItemEntity(level, living.getX(), living.getY(), living.getZ(), stack));
            }
        }
    }

    /// 天空之岛的自然刷怪。
    public static class Spawner implements net.minecraft.world.level.CustomSpawner {
        public static final double SPAWN_RATE_MULTIPLIER = 2.0;
        public static final int BASE_INTERVAL_MIN = 160;
        public static final int BASE_INTERVAL_MAX = 240;
        public static final int SPAWN_DISTANCE_MIN = 24;
        public static final int SPAWN_DISTANCE_MAX = 48;
        public static final int VERTICAL_SEARCH = 24;
        public static final int MAX_NEARBY_ENEMIES = 12;
        public static final double ENEMY_CHECK_RADIUS = 48.0;
        public static final double VARIANT_CHANCE = 1.0 / 20.0;
        public static final float MIMIC_CHANCE = 1.0F / 200.0F;
        public static final double HEART_SLIME_CHECK_RADIUS = 128.0;

        public record VariantEntry(Supplier<? extends ItemLike> item, int tint, int weight) implements WeightedEntry {
            @Override
            public Weight getWeight() {
                return Weight.of(weight);
            }
        }

        private static final WeightedRandomList<VariantEntry> SURFACE_VARIANTS = WeightedRandomList.create(
                variant(NatureBlocks.CLOUD_BLOCK, 0xE8F2FF, 1)
        );
        private static final WeightedRandomList<VariantEntry> UNDERGROUND_VARIANTS = WeightedRandomList.create(
                variant(() -> Items.DIRT, 0x866043, 2),
                variant(() -> Items.OAK_LOG, 0xA0764A, 2),
                variant(() -> Items.STONE, 0x87878C, 1)
        );
        private static final WeightedRandomList<VariantEntry> CAVERN_VARIANTS = WeightedRandomList.create(
                variant(() -> Items.STONE, 0x87878C, 3),
                variant(() -> Items.COBWEB, 0xE1E1DC, 2),
                variant(NatureBlocks.GRANITE, 0x696982, 1),
                variant(NatureBlocks.MARBLE, 0xE1DCD2, 1),
                variant(ConsumableItems.LIFE_CRYSTAL, 0xE14655, 1)
        );
        private static final WeightedRandomList<VariantEntry> HARDMODE_CAVERN_VARIANTS = WeightedRandomList.create(
                variant(() -> Items.STONE, 0x87878C, 1),
                variant(() -> Items.COBWEB, 0xE1E1DC, 1),
                variant(NatureBlocks.GRANITE, 0x696982, 1),
                variant(NatureBlocks.MARBLE, 0xE1DCD2, 1),
                variant(ConsumableItems.LIFE_CRYSTAL, 0xE14655, 1),
                variant(() -> MaterialItems.RAW_COBALT.get(), 0x2D5FD7, 2),
                variant(() -> MaterialItems.RAW_PALLADIUM.get(), 0xDB7A2A, 2),
                variant(() -> MaterialItems.RAW_MYTHRIL.get(), 0x3FA66B, 2),
                variant(() -> MaterialItems.RAW_ORICHALCUM.get(), 0xE065B0, 2),
                variant(() -> MaterialItems.RAW_ADAMANTITE.get(), 0xC23B2E, 2),
                variant(() -> MaterialItems.RAW_TITANIUM.get(), 0xC9C9D6, 2)
        );
        private static final WeightedRandomList<VariantEntry> NO_VARIANTS = WeightedRandomList.create();

        private static VariantEntry variant(Supplier<? extends ItemLike> item, int tint, int weight) {
            return new VariantEntry(item, tint, weight);
        }

        private static final WeightedRandomList<MobSpawnSettings.SpawnerData> DAY_SPAWNS = WeightedRandomList.create(
                new MobSpawnSettings.SpawnerData(MonsterEntities.GREEN_SLIME.get(), 45, 1, 3),
                new MobSpawnSettings.SpawnerData(MonsterEntities.BLUE_SLIME.get(), 30, 1, 2),
                new MobSpawnSettings.SpawnerData(MonsterEntities.PURPLE_SLIME.get(), 15, 1, 2),
                new MobSpawnSettings.SpawnerData(MonsterEntities.PINK_SLIME.get(), 2, 1, 1)
        );
        private static final WeightedRandomList<MobSpawnSettings.SpawnerData> NIGHT_SPAWNS = WeightedRandomList.create(
                new MobSpawnSettings.SpawnerData(MonsterEntities.ZOMBIE.get(), 60, 1, 2),
                new MobSpawnSettings.SpawnerData(MonsterEntities.DEMON_EYE.get(), 40, 1, 2),
                new MobSpawnSettings.SpawnerData(MonsterEntities.GREEN_SLIME.get(), 20, 1, 2),
                new MobSpawnSettings.SpawnerData(MonsterEntities.BLUE_SLIME.get(), 15, 1, 2)
        );

        private final Map<UUID, Long> nextSpawnTimes = new HashMap<>();

        @Override
        public int tick(ServerLevel level, boolean spawnEnemies, boolean spawnFriendlies) {
            if (!spawnEnemies || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) return 0;
            Long2ObjectMap<NaturalSpawnerUtils.ChunkSpawnData> chunkSpawnData = NaturalSpawnerUtils
                    .getDimensionChunkSpawnData(level.dimension());
            if (chunkSpawnData == null) return 0;
            long gameTime = level.getGameTime();
            RandomSource random = level.random;
            int spawned = 0;
            for (ServerPlayer player : level.players()) {
                if (!player.isAlive() || player.isSpectator() || player.isCreative()) continue;
                Long nextSpawnTime = nextSpawnTimes.get(player.getUUID());
                if (nextSpawnTime != null && gameTime < nextSpawnTime) continue;

                NaturalSpawnerUtils.ChunkSpawnData spawnData = chunkSpawnData
                        .getOrDefault(player.chunkPosition().toLong(), NaturalSpawnerUtils.ChunkSpawnData.DEFAULT);
                double speed = spawnData.speedMultiplier() * SPAWN_RATE_MULTIPLIER;
                nextSpawnTimes.put(player.getUUID(),
                        gameTime + (speed <= 0 ? BASE_INTERVAL_MAX : nextInterval(random, speed)));
                if (speed <= 0) continue;

                if (TownPopulation.count(level, player.blockPosition()) > 1
                        && TownPopulation.suppressesSpawn(player)) continue;
                int remaining = MAX_NEARBY_ENEMIES - nearbyEnemyCount(level, player);
                if (remaining <= 0) continue;
                spawned += spawnAround(level, player, spawnData, random, remaining);
            }
            if (nextSpawnTimes.size() > level.players().size()) {
                nextSpawnTimes.keySet().removeIf(uuid -> level.getPlayerByUUID(uuid) == null);
            }
            return spawned;
        }

        private static int nextInterval(RandomSource random, double speed) {
            int base = Mth.randomBetweenInclusive(random, BASE_INTERVAL_MIN, BASE_INTERVAL_MAX);
            return Math.max(1, Mth.floor(base / speed));
        }

        private static int nearbyEnemyCount(ServerLevel level, ServerPlayer player) {
            return level.getEntitiesOfClass(Mob.class,
                    new AABB(player.blockPosition()).inflate(ENEMY_CHECK_RADIUS),
                    mob -> mob.isAlive() && mob instanceof Enemy).size();
        }

        private static int spawnAround(ServerLevel level, ServerPlayer player,
                                       NaturalSpawnerUtils.ChunkSpawnData spawnData, RandomSource random, int limit) {
            WeightedRandomList<MobSpawnSettings.SpawnerData> pool = LibDateUtils.isDay(level) ? DAY_SPAWNS : NIGHT_SPAWNS;
            Optional<MobSpawnSettings.SpawnerData> optional = pool.getRandom(random);
            if (optional.isEmpty()) return 0;
            MobSpawnSettings.SpawnerData spawnerData = optional.get();
            int amount = Math.min(limit, spawnData.getCount(Mth.randomBetweenInclusive(random, spawnerData.minCount, spawnerData.maxCount)));
            if (amount <= 0) return 0;
            BlockPos origin = player.blockPosition();
            SpawnGroupData groupData = null;
            int spawned = 0;
            for (int attempt = 0; attempt < 16 && spawned < amount; attempt++) {
                BlockPos pos = findSpawnPos(level, origin, spawnerData.type, random);
                if (pos == null) continue;
                Entity entity = createSpawnedEntity(level, pos, spawnerData, random);
                if (entity == null) continue;
                entity.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
                if (!(entity instanceof Mob mob)) continue;
                if (!level.noCollision(entity) || !mob.checkSpawnObstruction(level)) continue;
                groupData = mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.NATURAL, groupData, null);
                restrictArmedZombie(entity);
                level.addFreshEntityWithPassengers(entity);
                spawned++;
            }
            return spawned;
        }

        private static void restrictArmedZombie(Entity entity) {
            if (!(entity instanceof Zombie zombie) || zombie.getVariant() != Zombie.Variant.ARMED) return;
            boolean defeatedPreHardmodeBoss = KillBoard.INSTANCE.isAnyDefeated(
                    BossEntities.KING_SLIME.get(), BossEntities.EYE_OF_CTHULHU.get(),
                    BossEntities.EATER_OF_WORLDS.get(), BossEntities.BRAIN_OF_CTHULHU.get(),
                    BossEntities.QUEEN_BEE.get(), BossEntities.SKELETRON.get(), BossEntities.DEERCLOPS.get()
            );
            if (!defeatedPreHardmodeBoss) zombie.setVariant(Zombie.Variant.NORMAL);
        }

        private static @Nullable Entity createSpawnedEntity(ServerLevel level, BlockPos pos,
                                                             MobSpawnSettings.SpawnerData spawnerData, RandomSource random) {
            if (!ModUtils.isHardmode() && pos.getY() < OverworldUtils.getUndergroundY()
                    && random.nextFloat() < MIMIC_CHANCE) {
                Entity mimic = MonsterEntities.GOLDEN_MIMIC.get().create(level);
                if (mimic != null) return mimic;
            }
            Entity base = spawnerData.type.create(level);
            if (!(base instanceof BaseSlime)) return base;
            VariantEntry entry = rollVariant(level, pos, random);
            if (entry != null) {
                VariantSlime slime = MonsterEntities.VARIANT_SLIME.get().create(level);
                if (slime != null) {
                    slime.configure(new ItemStack(entry.item().get()), entry.tint());
                    return slime;
                }
            }
            return base;
        }

        private static @Nullable VariantEntry rollVariant(ServerLevel level, BlockPos pos, RandomSource random) {
            if (random.nextDouble() >= VARIANT_CHANCE) return null;
            Optional<VariantEntry> optional = variantPool(pos.getY()).getRandom(random);
            if (optional.isEmpty()) return null;
            VariantEntry entry = optional.get();
            if (entry.item().get().asItem() == ConsumableItems.LIFE_CRYSTAL.get() && hasHeartSlimeNearby(level, pos)) {
                return null;
            }
            return entry;
        }

        private static WeightedRandomList<VariantEntry> variantPool(int y) {
            if (OverworldUtils.aboveSurface(y)) return SURFACE_VARIANTS;
            if (OverworldUtils.inUnderground(y)) return UNDERGROUND_VARIANTS;
            if (y < OverworldUtils.getUndergroundY()) {
                return ModUtils.isHardmode() ? HARDMODE_CAVERN_VARIANTS : CAVERN_VARIANTS;
            }
            return NO_VARIANTS;
        }

        private static boolean hasHeartSlimeNearby(ServerLevel level, BlockPos pos) {
            return !level.getEntitiesOfClass(VariantSlime.class,
                    new AABB(pos).inflate(HEART_SLIME_CHECK_RADIUS),
                    slime -> slime.isAlive() && slime.isHeart()).isEmpty();
        }

        private static @Nullable BlockPos findSpawnPos(ServerLevel level, BlockPos origin, EntityType<?> type, RandomSource random) {
            int fromY = Math.min(origin.getY() + VERTICAL_SEARCH, level.getMaxBuildHeight() - 1);
            for (int attempt = 0; attempt < 12; attempt++) {
                double angle = random.nextDouble() * Mth.TWO_PI;
                int distance = SPAWN_DISTANCE_MIN + random.nextInt(SPAWN_DISTANCE_MAX - SPAWN_DISTANCE_MIN + 1);
                int x = origin.getX() + Mth.floor(Mth.cos((float) angle) * distance);
                int z = origin.getZ() + Mth.floor(Mth.sin((float) angle) * distance);
                if (!level.isLoaded(new BlockPos(x, origin.getY(), z))) continue;
                if (!level.getWorldBorder().isWithinBounds(new BlockPos(x, fromY, z))) continue;
                BlockPos pos = findIslandSurface(level, x, z, fromY);
                if (pos == null || Math.abs(pos.getY() - origin.getY()) > VERTICAL_SEARCH) continue;
                if (level.isOutsideBuildHeight(pos) || !level.getFluidState(pos).isEmpty()
                        || !level.getFluidState(pos.above()).isEmpty()) continue;
                if (level.getNearestPlayer(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, SPAWN_DISTANCE_MIN, false) != null) continue;
                if (!level.noCollision(type.getDimensions().makeBoundingBox(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5))) continue;
                return pos;
            }
            return null;
        }

        private static @Nullable BlockPos findIslandSurface(ServerLevel level, int x, int z, int fromY) {
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, fromY, z);
            for (int y = fromY; y > level.getMinBuildHeight(); y--) {
                pos.setY(y);
                if (!level.getBlockState(pos).isAir()) continue;
                BlockPos below = pos.below();
                if (level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) return pos.immutable();
            }
            return null;
        }
    }

    public static class Generator extends ChunkGenerator {
        public static final Codec<Generator> CODEC = Biome.CODEC.fieldOf("the_void").xmap(Generator::new, Generator::theVoid).codec();
        private static final int AIR = 0;
        private static final int CLOUD = 1;
        private static final int WATER = 2;
        private static final int DIRT = 3;
        private static final int RAIN_CLOUD = 4;
        private static final int OBSIDIAN = 5;
        private static final int SHIMMER = 6;

        private final Holder<Biome> theVoid;
        private Long2ObjectMap<ObjectBooleanPair<Object2ReferenceMap<BlockPos, BlockState>>> dirtyChunks;

        public Generator(Holder<Biome> theVoid) {
            super(new FixedBiomeSource(theVoid), biome -> BiomeGenerationSettings.EMPTY);
            this.theVoid = theVoid;
        }

        private Holder<Biome> theVoid() {
            return theVoid;
        }

        @Override
        protected Codec<Generator> codec() {
            return CODEC;
        }

        @Override
        public void applyCarvers(WorldGenRegion level, long seed, RandomState random, BiomeManager biomeManager, StructureManager structureManager, ChunkAccess chunk, GenerationStep.Carving step) {
            if (step != GenerationStep.Carving.AIR) return;
            if (dirtyChunks == null) synchronized (this) {
                Long2ObjectMap<ObjectBooleanPair<Object2ReferenceMap<BlockPos, BlockState>>> map = new Long2ObjectArrayMap<>();
                List<BlockState> blockList = Lists.newArrayList(
                        Blocks.AIR.defaultBlockState(),
                        NatureBlocks.CLOUD_BLOCK.get().defaultBlockState(),
                        Blocks.WATER.defaultBlockState(), // 小云团的水需要在生成后开始流动
                        Blocks.DIRT.defaultBlockState(),
                        NatureBlocks.RAIN_CLOUD_BLOCK.get().defaultBlockState(),
                        Blocks.OBSIDIAN.defaultBlockState(),
                        ModBlocks.SHIMMER.get().defaultBlockState()
                );
                Object2IntMap<BlockPos> blockMap = new Object2IntOpenHashMap<>();
                RandomSource rng = RandomSource.create(seed);
                int baseY = OverworldUtils.getSeaLevel() + rng.nextIntBetweenInclusive(-10, 10);
                createSpawnIsland(blockMap, rng, baseY);
                createShimmerIsland(blockMap, rng, baseY);
                for (Object2IntMap.Entry<BlockPos> entry : blockMap.object2IntEntrySet()) {
                    map.computeIfAbsent(ChunkPos.asLong(entry.getKey()), l -> new ObjectBooleanMutablePair<>(new Object2ReferenceOpenHashMap<>(), true)).left().put(entry.getKey(), blockList.get(entry.getIntValue()));
                }
                this.dirtyChunks = map;
            }
            ObjectBooleanPair<Object2ReferenceMap<BlockPos, BlockState>> pair = dirtyChunks.get(chunk.getPos().toLong());
            if (pair != null && pair.rightBoolean()) {
                for (Object2ReferenceMap.Entry<BlockPos, BlockState> entry : pair.left().object2ReferenceEntrySet()) {
                    chunk.setBlockState(entry.getKey(), entry.getValue(), false);
                    if (!entry.getValue().getFluidState().isEmpty()) {
                        chunk.markPosForPostprocessing(entry.getKey());
                    }
                }
                pair.right(false);
            }
            if (chunk.getPos().x == 0 && chunk.getPos().z == 0) {
                BlockPos.MutableBlockPos mutable = new BlockPos.MutableBlockPos();
                RandomSource rng = RandomSource.create(seed);
                mutable.setX(rng.nextInt(16));
                mutable.setZ(rng.nextInt(16));
                for (int y = level.getMaxBuildHeight(); y > level.getMinBuildHeight(); y--) {
                    if (chunk.getBlockState(mutable.setY(y)).canOcclude()) {
                        BlockState solidifier = FunctionalBlocks.SOLIDIFIER.get().defaultBlockState()
                                .setValue(SolidifierBlock.FACING, Direction.Plane.HORIZONTAL.getRandomDirection(rng));
                        chunk.setBlockState(mutable.setY(y + 1), solidifier, false);
                        break;
                    }
                }
            }
        }

        private static void createSpawnIsland(Object2IntMap<BlockPos> blockMap, RandomSource random, int baseY) {
            BlockPos centerPos = new BlockPos(0, baseY, 0);

            int radiusXZ = random.nextInt(24, 30) + 24;
            int radiusY = random.nextInt(16, 20);
            int rotateFace = (random.nextInt(2) == 1) ? 1 : -1;
            int rotateCount = random.nextInt(5, 7);
            float rotateStart = Mth.TWO_PI * random.nextFloat();
            float rotateStepFirst = Mth.TWO_PI / rotateCount;
            float rotateStep = (0.12F + 0.05F * random.nextFloat()) * rotateFace;
            float radiusCloud;

            LibStructureUtils.ellipsoid(radiusXZ - 4, radiusY - 2, radiusXZ - 4, centerPos, AIR, DIRT, true, blockMap, centerPos.getY() - 2);
            LibStructureUtils.lineSetEllipsoid(LibGeometryUtils.ellipsoidPos(radiusXZ * 0.5F, 1.99F, radiusXZ * 0.5F, centerPos, 0.2F, random), radiusXZ * 0.5F - 3, 1.9F, (float) radiusXZ * 0.5F - 3, DIRT, true, blockMap);

            List<Vector3f> cloudPos = LibGeometryUtils.ellipsoidPos(radiusXZ - 5, radiusY - 3, radiusXZ - 5, radiusXZ, radiusY, radiusXZ, centerPos, 0.4F, random, centerPos.getY());
            LibStructureUtils.lineSet(cloudPos, 3.2F, 3.2F, CLOUD, true, blockMap);
            for (int i = 0; i < rotateCount; i++) {
                radiusCloud = 3 + 2 * random.nextFloat();
                LibStructureUtils.lineSet(LibGeometryUtils.rotateCloudPos(rotateStart + i * rotateStepFirst, rotateStep, radiusXZ, radiusXZ / 20.0F, random.nextInt(10, 16), centerPos), radiusCloud, 0, CLOUD, true, blockMap);
                LibStructureUtils.lineSet(LibGeometryUtils.rotateCloudPos(rotateStart + i * rotateStepFirst, -rotateStep, radiusXZ, radiusXZ / -15.0F, random.nextInt(10, 14), centerPos), radiusCloud, 0, CLOUD, true, blockMap);
            }
            List<Vector3f> vctPosList = new ArrayList<>();
            LibGeometryUtils.roundPos(centerPos.offset(0, 25, 0), radiusXZ * 0.5F + 8, random, vctPosList, 5, random.nextInt(2, 7), 0.78539815F);
            for (Vector3f littleCloudPos : vctPosList) {
                BlockPos littleCloudPosInt = new BlockPos(Mth.floor(littleCloudPos.x), Mth.floor((int) littleCloudPos.y + random.nextInt(-5, 6)), Mth.floor(littleCloudPos.z));
                radiusXZ = random.nextInt(5, 8);
                radiusY = random.nextInt(3, 6);
                LibStructureUtils.ellipsoid(radiusXZ - 2, radiusY - 2, radiusXZ - 2, littleCloudPosInt.offset(0, 1, 0), AIR, WATER, true, blockMap, littleCloudPosInt.getY());
                cloudPos = LibGeometryUtils.ellipsoidPos(radiusXZ - 2, radiusY - 2, radiusXZ - 2, radiusXZ, radiusY, radiusXZ, littleCloudPosInt, 0.7F, random, littleCloudPosInt.getY());
                LibStructureUtils.lineSet(cloudPos, 1.5F, 1.5F, random.nextBoolean() ? CLOUD : RAIN_CLOUD, true, blockMap);
            }
        }

        private static void createShimmerIsland(Object2IntMap<BlockPos> blockMap, RandomSource random, int baseY) {
            BlockPos centerPos = new BlockPos(LibMathUtils.randomFromTo(random, 325, 67, 91), baseY, LibMathUtils.randomFromTo(random, 325, 67, 91));

            int radiusXZ = random.nextInt(24, 30) + 12;
            int radiusY = random.nextInt(16, 20);
            int rotateFace = (random.nextInt(2) == 1) ? 1 : -1;
            int rotateCount = random.nextInt(5, 7);
            float rotateStart = Mth.TWO_PI * random.nextFloat();
            float rotateStepFirst = Mth.TWO_PI / rotateCount;
            float rotateStep = (0.12F + 0.05F * random.nextFloat()) * rotateFace;
            float radiusCloud;

            LibStructureUtils.ellipsoid(radiusXZ - 4, radiusY - 2, radiusXZ - 4, centerPos, AIR, DIRT, true, blockMap, centerPos.getY() - 2);
            LibStructureUtils.lineSetEllipsoid(LibGeometryUtils.ellipsoidPos(radiusXZ * 0.5F, 1.99F, radiusXZ * 0.5F, centerPos, 0.2F, random), radiusXZ * 0.5F - 3, 1.9F, (float) radiusXZ * 0.5F - 3, DIRT, true, blockMap);

            lineSet(ellipsoidPos(12, 8, 12, centerPos, 0.03F, random), 6.5F, 6.5F, AIR, OBSIDIAN, true, blockMap, centerPos.getY());
            lineSet(ellipsoidPos(8, 4, 8, centerPos, 0.03F, random), 6.5F, 6.5F, AIR, SHIMMER, true, blockMap, centerPos.getY());

            List<Vector3f> cloudPos = LibGeometryUtils.ellipsoidPos(radiusXZ - 5, radiusY - 3, radiusXZ - 5, radiusXZ, radiusY, radiusXZ, centerPos, 0.4F, random, centerPos.getY());
            LibStructureUtils.lineSet(cloudPos, 3.2F, 3.2F, CLOUD, true, blockMap);
            for (int i = 0; i < rotateCount; i++) {
                radiusCloud = 3 + 2 * random.nextFloat();
                LibStructureUtils.lineSet(LibGeometryUtils.rotateCloudPos(rotateStart + i * rotateStepFirst, rotateStep, radiusXZ, radiusXZ / 20.0F, random.nextInt(10, 16), centerPos), radiusCloud, 0, CLOUD, true, blockMap);
                LibStructureUtils.lineSet(LibGeometryUtils.rotateCloudPos(rotateStart + i * rotateStepFirst, -rotateStep, radiusXZ, radiusXZ / -15.0F, random.nextInt(10, 14), centerPos), radiusCloud, 0, CLOUD, true, blockMap);
            }
            List<Vector3f> vctPosList = new ArrayList<>();
            LibGeometryUtils.roundPos(centerPos.offset(0, 25, 0), radiusXZ * 0.5F + 8, random, vctPosList, 5, random.nextInt(2, 7), 0.78539815F);
            for (Vector3f littleCloudPos : vctPosList) {
                BlockPos littleCloudPosInt = new BlockPos(Mth.floor(littleCloudPos.x), Mth.floor((int) littleCloudPos.y + random.nextInt(-5, 6)), Mth.floor(littleCloudPos.z));
                radiusXZ = random.nextInt(5, 8);
                radiusY = random.nextInt(3, 6);
                LibStructureUtils.ellipsoid(radiusXZ - 2, radiusY - 2, radiusXZ - 2, littleCloudPosInt.offset(0, 1, 0), AIR, SHIMMER, true, blockMap, littleCloudPosInt.getY());
                cloudPos = LibGeometryUtils.ellipsoidPos(radiusXZ - 2, radiusY - 2, radiusXZ - 2, radiusXZ, radiusY, radiusXZ, littleCloudPosInt, 0.7F, random, littleCloudPosInt.getY());
                LibStructureUtils.lineSet(cloudPos, 1.5F, 1.5F, random.nextBoolean() ? CLOUD : RAIN_CLOUD, true, blockMap);
            }
        }

        @Override
        public void buildSurface(WorldGenRegion level, StructureManager structureManager, RandomState random, ChunkAccess chunk) {}

        @Override
        public void spawnOriginalMobs(WorldGenRegion level) {}

        @Override
        public int getGenDepth() {
            return 384;
        }

        @Override
        public CompletableFuture<ChunkAccess> fillFromNoise(Executor executor, Blender blender, RandomState random, StructureManager structureManager, ChunkAccess chunk) {
            return CompletableFuture.completedFuture(chunk);
        }

        @Override
        public int getSeaLevel() {
            return 0;
        }

        @Override
        public int getMinY() {
            return 0;
        }

        @Override
        public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState random) {
            return level.getMinBuildHeight();
        }

        @Override
        public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor height, RandomState random) {
            return new NoiseColumn(height.getMinBuildHeight(), new BlockState[]{});
        }

        @Override
        public void addDebugScreenInfo(List<String> info, RandomState random, BlockPos pos) {}
    }
}
