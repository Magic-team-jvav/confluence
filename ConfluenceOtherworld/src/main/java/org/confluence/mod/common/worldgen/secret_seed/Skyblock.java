package org.confluence.mod.common.worldgen.secret_seed;

import com.google.common.collect.Lists;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.longs.Long2ObjectArrayMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.objects.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.WeightedRandomList;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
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
import org.confluence.lib.util.LibGeometryUtils;
import org.confluence.lib.util.LibMathUtils;
import org.confluence.lib.util.LibStructureUtils;
import org.confluence.mod.common.block.functional.crafting.SolidifierBlock;
import org.confluence.mod.common.data.saved.KillBoard;
import org.confluence.mod.common.entity.monster.DemonEye;
import org.confluence.mod.common.entity.monster.humanoid.Zombie;
import org.confluence.mod.common.entity.monster.slime.BaseSlime;
import org.confluence.mod.common.entity.monster.slime.VariantSlime;
import org.confluence.mod.common.gameevent.SlimeRainGameEvent;
import org.confluence.mod.common.init.ModLootTables;
import org.confluence.mod.common.init.ModSecretSeeds;
import org.confluence.mod.common.init.block.FunctionalBlocks;
import org.confluence.mod.common.init.block.ModBlocks;
import org.confluence.mod.common.init.block.NatureBlocks;
import org.confluence.mod.common.init.entity.BossEntities;
import org.confluence.mod.common.init.entity.MonsterEntities;
import org.confluence.mod.common.init.item.ConsumableItems;
import org.confluence.mod.common.init.item.ModItems;
import org.confluence.mod.util.OverworldUtils;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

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

    /// 天空之岛的自然刷怪数据。
    public static class Generator extends ChunkGenerator {
        public static final Codec<Generator> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Biome.CODEC.fieldOf("the_void").forGetter(Generator::theVoid),
                Biome.CODEC.optionalFieldOf("plains").forGetter(g -> Optional.of(g.plains))
        ).apply(instance, (v, p) -> {
            if (p.isPresent()) return new Generator(v, p.get());
            if (v instanceof Holder.Reference<Biome> reference &&
                    reference.owner instanceof HolderLookup.RegistryLookup<Biome> lookup
            ) {
                return new Generator(v, lookup.getOrThrow(Biomes.PLAINS));
            }
            return new Generator(v, v);
        }));
        private static final int AIR = 0;
        private static final int CLOUD = 1;
        private static final int WATER = 2;
        private static final int DIRT = 3;
        private static final int RAIN_CLOUD = 4;
        private static final int OBSIDIAN = 5;
        private static final int SHIMMER = 6;

        private final Holder<Biome> theVoid;
        private final Holder<Biome> plains;
        private final transient Reference2ObjectMap<ResourceKey<Biome>, WeightedRandomList<MobSpawnSettings.SpawnerData>> spawnDataCache = new Reference2ObjectOpenHashMap<>();
        private Long2ObjectMap<ObjectBooleanPair<Object2ReferenceMap<BlockPos, BlockState>>> dirtyChunks;

        public Generator(Holder<Biome> theVoid, Holder<Biome> plains) {
            super(new FixedBiomeSource(theVoid), biome -> BiomeGenerationSettings.EMPTY);
            this.theVoid = theVoid;
            this.plains = plains;
        }

        private Holder<Biome> theVoid() {
            return theVoid;
        }

        private Optional<Holder<Biome>> plains() {
            return Optional.of(plains);
        }

        @Override
        protected Codec<Generator> codec() {
            return CODEC;
        }

        /// 延迟到首次 getMobsAt 时初始化，避免 Generator 静态初始化阶段访问注册项。
        @Override
        public WeightedRandomList<MobSpawnSettings.SpawnerData> getMobsAt(Holder<Biome> biome, StructureManager structureManager, MobCategory category, BlockPos pos) {
            WeightedRandomList<MobSpawnSettings.SpawnerData> mobs = (biome.is(Biomes.THE_VOID) ? plains : biome).value().getMobSettings().getMobs(category);
            if (category == MobCategory.MONSTER) {
                return spawnDataCache.computeIfAbsent(biome.getKey(), key -> {
                    List<MobSpawnSettings.SpawnerData> list = new ArrayList<>(mobs.unwrap());
                    list.add(new MobSpawnSettings.SpawnerData(MonsterEntities.VARIANT_SLIME.get(), 2, 1, 1));
                    return WeightedRandomList.create(list);
                });
            }
            return mobs;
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
