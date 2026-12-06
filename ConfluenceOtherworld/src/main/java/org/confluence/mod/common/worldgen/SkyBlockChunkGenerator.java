package org.confluence.mod.common.worldgen;

import com.google.common.collect.Lists;
import com.mojang.serialization.Codec;
import it.unimi.dsi.fastutil.longs.Long2ObjectArrayMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.objects.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeGenerationSettings;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.FixedBiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import org.confluence.lib.util.LibGeometryUtils;
import org.confluence.lib.util.LibMathUtils;
import org.confluence.lib.util.LibStructureUtils;
import org.confluence.mod.common.block.functional.crafting.SolidifierBlock;
import org.confluence.mod.common.init.block.FunctionalBlocks;
import org.confluence.mod.common.init.block.ModBlocks;
import org.confluence.mod.common.init.block.NatureBlocks;
import org.confluence.mod.util.OverworldUtils;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

import static org.confluence.lib.util.LibGeometryUtils.ellipsoidPos;
import static org.confluence.lib.util.LibStructureUtils.lineSet;

public class SkyBlockChunkGenerator extends ChunkGenerator {
    public static final Codec<SkyBlockChunkGenerator> CODEC = Biome.CODEC.fieldOf("the_void").xmap(SkyBlockChunkGenerator::new, SkyBlockChunkGenerator::theVoid).codec();
    private static final int AIR = 0;
    private static final int CLOUD = 1;
    private static final int WATER = 2;
    private static final int DIRT = 3;
    private static final int RAIN_CLOUD = 4;
    private static final int OBSIDIAN = 5;
    private static final int SHIMMER = 6;

    private final Holder<Biome> theVoid;
    private Long2ObjectMap<ObjectBooleanPair<Object2ReferenceMap<BlockPos, BlockState>>> dirtyChunks;

    public SkyBlockChunkGenerator(Holder<Biome> theVoid) {
        super(new FixedBiomeSource(theVoid), biome -> BiomeGenerationSettings.EMPTY);
        this.theVoid = theVoid;
    }

    private Holder<Biome> theVoid() {
        return theVoid;
    }

    @Override
    protected Codec<SkyBlockChunkGenerator> codec() {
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
