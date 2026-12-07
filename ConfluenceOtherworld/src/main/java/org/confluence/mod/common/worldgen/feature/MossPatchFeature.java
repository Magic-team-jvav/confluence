package org.confluence.mod.common.worldgen.feature;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

/// 各区块根据同一网格种子拼接苔藓斑块，写入限制在当前区块。
public class MossPatchFeature extends Feature<MossPatchFeature.Config> {
    public static final int MAX_PER_CHUNK = 256;
    private static final Direction[] DIRECTIONS = Direction.values();
    private static final long SALT = 0x9E37_79B9_7F4A_7C15L;

    public MossPatchFeature(Codec<Config> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<Config> context) {
        WorldGenLevel level = context.level();
        BlockPos origin = context.origin();
        Config config = context.config();
        int cellSize = config.cellSize();
        int radius = config.radius();
        int radiusSqr = radius * radius;
        int margin = Math.max(0, cellSize - 2 * radius);
        // 圆心距网格最小坐标至少 radius，只有末端可能越过网格。
        int spill = Math.max(0, 2 * radius - cellSize + 1);
        int chunkMinX = SectionPos.blockToSectionCoord(origin.getX()) << 4;
        int chunkMinZ = SectionPos.blockToSectionCoord(origin.getZ()) << 4;
        int minY = level.getMinBuildHeight() + 8;
        int maxY = level.getMaxBuildHeight() - 8;
        // 斑块中心层只落在“石头/深板岩为主”的地带：世界底部往上 96 格（主世界即 -56..39）
        int bandLow = minY;
        int bandSpan = Math.max(1, Math.min(maxY - minY, 96));

        int placed = 0;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        BlockPos.MutableBlockPos neighbor = new BlockPos.MutableBlockPos();
        for (int cellX = Math.floorDiv(chunkMinX - spill, cellSize), lastX = Math.floorDiv(chunkMinX + 15, cellSize); cellX <= lastX; cellX++) {
            for (int cellZ = Math.floorDiv(chunkMinZ - spill, cellSize), lastZ = Math.floorDiv(chunkMinZ + 15, cellSize); cellZ <= lastZ; cellZ++) {
                RandomSource random = createRandom(level, cellX, cellZ);
                if (random.nextFloat() >= config.chance()) continue;
                Holder<Block> holder = config.mosses().getRandomElement(random).orElse(null);
                if (holder == null || !(holder.value() instanceof MultifaceBlock moss)) continue;

                int centerX = cellX * cellSize + radius + (margin > 0 ? random.nextInt(margin) : 0);
                int centerZ = cellZ * cellSize + radius + (margin > 0 ? random.nextInt(margin) : 0);
                int centerY = bandLow + random.nextInt(bandSpan);
                int fromY = Math.max(level.getMinBuildHeight(), centerY - config.halfHeight());
                int toY = Math.min(level.getMaxBuildHeight() - 1, centerY + config.halfHeight());

                for (int x = chunkMinX, endX = chunkMinX + 15; x <= endX; x++) {
                    int dx = x - centerX;
                    int dxSqr = dx * dx;
                    if (dxSqr > radiusSqr) continue;
                    for (int z = chunkMinZ, endZ = chunkMinZ + 15; z <= endZ; z++) {
                        int dz = z - centerZ;
                        if (dxSqr + dz * dz > radiusSqr) continue;
                        placed += fillColumn(level, cursor, neighbor, x, z, fromY, toY, moss, MAX_PER_CHUNK - placed);
                        if (placed >= MAX_PER_CHUNK) return true;
                    }
                }
            }
        }
        return placed > 0;
    }

    /// 把一列里所有“贴着石头/深板岩”的空气面挂上苔藓，返回实际放置数量。
    private static int fillColumn(WorldGenLevel level, BlockPos.MutableBlockPos cursor, BlockPos.MutableBlockPos neighbor,
                                  int x, int z, int fromY, int toY, MultifaceBlock moss, int limit) {
        int placed = 0;
        for (int y = fromY; y <= toY; y++) {
            cursor.set(x, y, z);
            BlockState state = level.getBlockState(cursor);
            if (!isReplaceable(state)) continue;
            BlockState current = state;
            for (Direction direction : DIRECTIONS) {
                neighbor.setWithOffset(cursor, direction);
                if (!isSupport(level.getBlockState(neighbor))) continue;
                BlockState placedState = moss.getStateForPlacement(current, level, cursor, direction);
                if (placedState == null) continue;
                current = placedState;
            }
            if (current != state && level.setBlock(cursor, current, 3)) {
                level.getChunk(cursor).markPosForPostprocessing(cursor.immutable());
                if (++placed >= limit) break;
            }
        }
        return placed;
    }

    private static RandomSource createRandom(WorldGenLevel level, int cellX, int cellZ) {
        long seed = level.getLevel().getSeed()
                ^ (cellX * 341873128712L)
                ^ (cellZ * 132897987541L)
                ^ SALT;
        return RandomSource.create(seed);
    }

    private static boolean isReplaceable(BlockState state) {
        return state.isAir() || state.is(Blocks.WATER);
    }

    private static boolean isSupport(BlockState state) {
        return state.is(Blocks.STONE) || state.is(Blocks.DEEPSLATE);
    }

    /// @param mosses     候选苔藓，等概率抽一种（整片同色）
    /// @param cellSize   粗网格边长，越大斑块越稀疏、越不容易互相重叠
    /// @param radius     斑块半径（格），单个斑块直径 = 2×radius
    /// @param chance     每个网格真正长苔藓的概率
    /// @param halfHeight 竖直方向半厚度（格），绕哈希决定的中心层上下各铺这么多
    public record Config(HolderSet<Block> mosses, int cellSize, int radius, float chance, int halfHeight) implements FeatureConfiguration {
        public static final Codec<Config> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                RegistryCodecs.homogeneousList(Registries.BLOCK).fieldOf("mosses").forGetter(Config::mosses),
                Codec.intRange(16, 8192).fieldOf("cell_size").forGetter(Config::cellSize),
                Codec.intRange(4, 2048).fieldOf("radius").forGetter(Config::radius),
                Codec.floatRange(0.0F, 1.0F).fieldOf("chance").forGetter(Config::chance),
                Codec.intRange(1, 64).fieldOf("half_height").forGetter(Config::halfHeight)
        ).apply(instance, Config::new));
    }
}
