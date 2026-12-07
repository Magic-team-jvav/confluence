package org.confluence.mod.common.worldgen.secret_seed;

import com.google.common.collect.Lists;
import com.mojang.serialization.MapCodec;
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
import java.util.function.Supplier;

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

    /// 天空之岛的额外掉落
    public static void addExtraDrops(LivingEntity living, ServerLevel level, double x, double y, double z, Collection<ItemEntity> drops) {
        if (!ModSecretSeeds.SKYBLOCK.match(level)) return;
        RandomSource random = living.getRandom();

        switch (living) {
            case BaseSlime slime -> {
                if (living instanceof VariantSlime || !OverworldUtils.aboveSurface(y)) return;
                if (slime.getType() == MonsterEntities.PINK_SLIME.get()
                        || slime.getType() == MonsterEntities.BLACK_SLIME.get()
                        || slime.getType() == MonsterEntities.BABY_SLIME.get()) return;
                // 源码在 Skyblock 下把尝试次数从 1 提高到 5，史莱姆雨再 +2。
                int tries = 5;
                if (SlimeRainGameEvent.INSTANCE.started()) tries += 2;
                boolean fullMoon = level.getMoonPhase() == 0;
                for (int i = 0; i < tries; i++) {
                    if (random.nextInt(15) == 0) { // 通用额外掉落
                        addSlimeCarry(level, living, drops);
                        return;
                    }
                    if (random.nextInt(20) != 0) continue;
                    // 满月时必定进入种子/橡实分支，否则只有 1/2；另一半是云史莱姆。
                    if (fullMoon || random.nextBoolean()) {
                        ItemStack bonus = random.nextBoolean()
                                ? Items.OAK_SAPLING.getDefaultInstance() // 橡实
                                : rollSlimeSeed(random).getDefaultInstance();
                        drops.add(new ItemEntity(level, x, y, z, bonus));
                    }
                    return; // 每只史莱姆最多一个额外掉落
                }
            }
            case Zombie ignored -> {
                if (random.nextFloat() < 0.5F) {
                    drops.add(new ItemEntity(level, x, y, z, new ItemStack(Items.OAK_LOG, random.nextIntBetweenInclusive(5, 20))));
                }
            }
            case DemonEye ignored -> {
                if (KillBoard.INSTANCE.isDefeated(BossEntities.EYE_OF_CTHULHU.get()) && random.nextInt(50) == 0) {
                    drops.add(new ItemEntity(level, x, y, z, ConsumableItems.SUSPICIOUS_LOOKING_EYE.toStack()));
                }
            }
            default -> {
            }
        }
    }

    private static Item rollSlimeSeed(RandomSource random) {
        if (random.nextInt(50) == 0) return ModItems.MUSHROOM_GRASS_SEED.get();
        if (random.nextInt(10) == 0) return ModItems.JUNGLE_GRASS_SEED.get();
        return ModItems.GRASS_SEED.get();
    }

    private static void addSlimeCarry(ServerLevel level, LivingEntity living, Collection<ItemEntity> drops) {
        LootTable table = level.getServer().reloadableRegistries().getLootTable(ModLootTables.SLIME_CARRY);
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

    /// 该种子的世界只有云块与泥土构成的岛屿，群系固定为虚空，原版自然刷怪既没有候选生物
    /// （虚空群系不提供刷怪表），也缺少可用的生成方块（云块的 `isValidSpawn` 恒为 false），
    /// 因此由本生成器接管岛屿表面的刷怪，并按 wiki 的规则还原：
    /// - 岛上以史莱姆为主，白天被动、夜晚敌对；
    /// - 按高度层有概率把史莱姆替换成对应变体（详见 {@link VariantSlime}）；
    /// - 夜晚额外出现僵尸与恶魔之眼；
    /// - 刷怪频率是普通世界的两倍；
    /// - 单个城镇 NPC 不影响刷怪频率，两个及以上才按正常规则抑制刷怪。
    public static class Spawner implements CustomSpawner {
        /// 天空之岛的刷怪频率倍率，对应 wiki 的“Spawn rate is doubled”。
        public static final double SPAWN_RATE_MULTIPLIER = 2.0;
        /// 一次刷怪尝试的基础间隔（tick），实际间隔再按玩家的刷怪速度倍率折算。
        public static final int BASE_INTERVAL_MIN = 160;
        public static final int BASE_INTERVAL_MAX = 240;
        /// 生成点与玩家的水平距离；泰拉的刷怪距离约为 62~84 格，这里按岛屿尺寸收缩。
        public static final int SPAWN_DISTANCE_MIN = 24;
        public static final int SPAWN_DISTANCE_MAX = 48;
        /// 以玩家为基准向上搜索岛屿表面的高度，避免选到岛外的高空小云团。
        public static final int VERTICAL_SEARCH = 24;
        /// 玩家周围敌怪上限，防止小岛被刷满；每次尝试只补充剩余名额，整组生成也不会越线。
        public static final int MAX_NEARBY_ENEMIES = 12;
        public static final double ENEMY_CHECK_RADIUS = 48.0;
        /// 变体史莱姆替换普通史莱姆的基础概率；wiki 在低方块阈值世界使用 1/20。
        public static final double VARIANT_CHANCE = 1.0 / 20.0;
        /// 困难模式前，洞穴层生成宝箱怪（掉落金箱战利品）的概率。
        public static final float MIMIC_CHANCE = 1.0F / 200.0F;
        /// 心之史莱姆同一时间只允许存在一只，判定半径取 128 格。
        public static final double HEART_SLIME_CHECK_RADIUS = 128.0;

        /// 变体条目：它“装着”的物品（同时决定名称与额外掉落）、渲染颜色以及抽取权重。
        public record VariantEntry(Supplier<? extends ItemLike> item, int tint,
                                   int weight) implements WeightedEntry {
            @Override
            public Weight getWeight() {
                return Weight.of(weight);
            }
        }

        /// 按高度层划分的变体池。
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
                variant(MaterialItems.RAW_COBALT, 0x2D5FD7, 2),
                variant(MaterialItems.RAW_PALLADIUM, 0xDB7A2A, 2),
                variant(MaterialItems.RAW_MYTHRIL, 0x3FA66B, 2),
                variant(MaterialItems.RAW_ORICHALCUM, 0xE065B0, 2),
                variant(MaterialItems.RAW_ADAMANTITE, 0xC23B2E, 2),
                variant(MaterialItems.RAW_TITANIUM, 0xC9C9D6, 2)
        );
        private static final WeightedRandomList<VariantEntry> NO_VARIANTS = WeightedRandomList.create();

        private static VariantEntry variant(Supplier<? extends ItemLike> item, int tint, int weight) {
            return new VariantEntry(item, tint, weight);
        }

        /// 白天的地表刷怪池：绿、蓝、紫史莱姆与稀有的粉史莱姆。
        private static final WeightedRandomList<MobSpawnSettings.SpawnerData> DAY_SPAWNS = WeightedRandomList.create(
                new MobSpawnSettings.SpawnerData(MonsterEntities.GREEN_SLIME.get(), 45, 1, 3),
                new MobSpawnSettings.SpawnerData(MonsterEntities.BLUE_SLIME.get(), 30, 1, 2),
                new MobSpawnSettings.SpawnerData(MonsterEntities.PURPLE_SLIME.get(), 15, 1, 2),
                new MobSpawnSettings.SpawnerData(MonsterEntities.PINK_SLIME.get(), 2, 1, 1)
        );
        /// 夜晚的地表刷怪池：僵尸与恶魔之眼，史莱姆在夜间同样敌对，因此保留较低的权重。
        private static final WeightedRandomList<MobSpawnSettings.SpawnerData> NIGHT_SPAWNS = WeightedRandomList.create(
                new MobSpawnSettings.SpawnerData(MonsterEntities.ZOMBIE.get(), 60, 1, 2),
                new MobSpawnSettings.SpawnerData(MonsterEntities.DEMON_EYE.get(), 40, 1, 2),
                new MobSpawnSettings.SpawnerData(MonsterEntities.GREEN_SLIME.get(), 20, 1, 2),
                new MobSpawnSettings.SpawnerData(MonsterEntities.BLUE_SLIME.get(), 15, 1, 2)
        );

        /// 玩家各自的下一轮刷怪时间，避免每次 tick 都尝试生成。
        private final Map<UUID, Long> nextSpawnTimes = new HashMap<>();

        @Override
        public int tick(ServerLevel level, boolean spawnEnemies, boolean spawnFriendlies) {
            if (!spawnEnemies || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING))
                return 0;
            Long2ObjectMap<NaturalSpawnerUtils.ChunkSpawnData> chunkSpawnData = NaturalSpawnerUtils
                    .getDimensionChunkSpawnData(level.dimension());
            if (chunkSpawnData == null) return 0;
            long gameTime = level.getGameTime();
            RandomSource random = level.random;
            int spawned = 0;
            for (ServerPlayer player : level.players()) {
                if (!player.isAlive() || player.isSpectator()) continue;
                Long nextSpawnTime = nextSpawnTimes.get(player.getUUID());
                if (nextSpawnTime != null && gameTime < nextSpawnTime) continue;

                NaturalSpawnerUtils.ChunkSpawnData spawnData = chunkSpawnData
                        .getOrDefault(player.chunkPosition().toLong(), NaturalSpawnerUtils.ChunkSpawnData.DEFAULT);
                double speed = spawnData.speedMultiplier() * SPAWN_RATE_MULTIPLIER;
                nextSpawnTimes.put(player.getUUID(),
                        gameTime + (speed <= 0 ? BASE_INTERVAL_MAX : nextInterval(random, speed)));
                if (speed <= 0) continue;

                // 单个 NPC 的刷怪抑制被忽略，两个及以上才按城镇规则处理。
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
            // 一次最多补足剩余名额，避免整组刷出后越过上限。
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
                // 云块不会被原版判定为可生成方块，这里改用支撑面与碰撞箱自行检查。
                if (!level.noCollision(entity) || !mob.checkSpawnObstruction(level)) continue;
                groupData = mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.NATURAL, groupData);
                restrictArmedZombie(entity);
                level.addFreshEntityWithPassengers(entity);
                spawned++;
            }
            return spawned;
        }

        /// 对应 wiki 的“Armed Zombies cannot spawn until a pre-Hardmode boss has been defeated”。
        private static void restrictArmedZombie(Entity entity) {
            if (!(entity instanceof Zombie zombie) || zombie.getVariant() != Zombie.Variant.ARMED)
                return;
            boolean defeatedPreHardmodeBoss = KillBoard.INSTANCE.isAnyDefeated(
                    BossEntities.KING_SLIME.get(), BossEntities.EYE_OF_CTHULHU.get(),
                    BossEntities.EATER_OF_WORLDS.get(), BossEntities.BRAIN_OF_CTHULHU.get(),
                    BossEntities.QUEEN_BEE.get(), BossEntities.SKELETRON.get(), BossEntities.DEERCLOPS.get()
            );
            if (!defeatedPreHardmodeBoss) zombie.setVariant(Zombie.Variant.NORMAL);
        }

        /// 按高度层决定是否把普通史莱姆替换成变体史莱姆；未命中概率时仍生成原史莱姆。
        private static @Nullable Entity createSpawnedEntity(ServerLevel level, BlockPos pos,
                                                            MobSpawnSettings.SpawnerData spawnerData, RandomSource random) {
            // wiki：困难模式前，洞穴层可以生成掉落金箱战利品的宝箱怪。
            if (!ModUtils.isHardmode() && pos.getY() < OverworldUtils.getUndergroundY()
                    && random.nextFloat() < MIMIC_CHANCE) {
                Entity mimic = MonsterEntities.GOLDEN_MIMIC.get().create(level);
                if (mimic != null) return mimic;
            }
            Entity base = spawnerData.type.create(level);
            // 只有史莱姆会被替换，夜晚池里的僵尸与恶魔之眼不受影响。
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
            if (entry.item().get() == ConsumableItems.LIFE_CRYSTAL.get() && hasHeartSlimeNearby(level, pos)) {
                return null;
            }
            return entry;
        }

        private static WeightedRandomList<VariantEntry> variantPool(int y) {
            // 云史莱姆对应 wiki 的“Spawns above surface”，地表与太空层都算。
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

        /// 在玩家周围找一处岛屿表面：下方是完整支撑面、上方两格无碰撞且没有流体。
        private static @Nullable BlockPos findSpawnPos(ServerLevel level, BlockPos origin, EntityType<?> type, RandomSource random) {
            for (int attempt = 0; attempt < 12; attempt++) {
                double angle = random.nextDouble() * Mth.TWO_PI;
                int distance = SPAWN_DISTANCE_MIN + random.nextInt(SPAWN_DISTANCE_MAX - SPAWN_DISTANCE_MIN + 1);
                int x = origin.getX() + Mth.floor(Mth.cos((float) angle) * distance);
                int z = origin.getZ() + Mth.floor(Mth.sin((float) angle) * distance);
                BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, 0, z);
                if (LibUtils.getChunkIfLoaded(level, pos) == null) continue;
                if (!level.getWorldBorder().isWithinBounds(x, z)) continue;
                pos.setY(level.getHeight(Heightmap.Types.MOTION_BLOCKING, x,z));
                if (Math.abs(pos.getY() - origin.getY()) > VERTICAL_SEARCH) continue;
                if (level.isOutsideBuildHeight(pos) || !level.getFluidState(pos).isEmpty()
                        || !level.getFluidState(pos.above()).isEmpty()) continue;
                // 不能生成在其他玩家身边，同时保证离当前玩家足够远。
                if (level.getNearestPlayer(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, SPAWN_DISTANCE_MIN, false) != null)
                    continue;
                if (!level.noCollision(type.getSpawnAABB(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5)))
                    continue;
                return pos;
            }
            return null;
        }
    }

    public static class Generator extends ChunkGenerator {
        public static final MapCodec<Generator> CODEC = Biome.CODEC.fieldOf("the_void").xmap(Generator::new, Generator::theVoid);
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
        protected MapCodec<Generator> codec() {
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

            LibStructureUtils.lineSet(LibGeometryUtils.ellipsoidPos(12, 8, 12, centerPos, 0.03F, random), 6.5F, 6.5F, AIR, OBSIDIAN, true, blockMap, centerPos.getY());
            LibStructureUtils.lineSet(LibGeometryUtils.ellipsoidPos(8, 4, 8, centerPos, 0.03F, random), 6.5F, 6.5F, AIR, SHIMMER, true, blockMap, centerPos.getY());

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
        public CompletableFuture<ChunkAccess> fillFromNoise(Blender blender, RandomState randomState, StructureManager structureManager, ChunkAccess chunk) {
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
