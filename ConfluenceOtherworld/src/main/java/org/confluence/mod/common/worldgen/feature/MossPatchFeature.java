package org.confluence.mod.common.worldgen.feature;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.core.SectionPos;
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

/// 一大片单一品种的苔藓。
///
/// **为什么不是“从一个点往外铺”**：`ChunkStatus.FEATURES` 的 `blockStateWriteRadius` 是 1，
/// 一个地物实例只能改自己所在区块 ±1 区块（48×48）内的方块，写更远会被
/// `WorldGenRegion#ensureCanWrite` 直接丢弃（开发环境还会抛 "Detected setBlock in a far chunk"）。
/// 所以靠加大搜索半径永远做不出超过 48 格的斑块。
///
/// **这里的做法**：把世界切成 `cell_size` 见方的粗网格，每个网格用哈希掷一次骰子，
/// 决定是否长苔藓、长哪种苔藓、圆心/半径/竖直厚度；每个区块只遍历**自己 16×16 的列**，
/// 落在圆内的列就把该列石头/深板岩上的空气面全部挂上苔藓。
/// 因为参数是纯函数（同一网格在所有区块里算出来完全一致），拼起来就是一整片同色苔藓，
/// 而单区块开销只跟自己 16×16×2×`half_height` 的体量有关，**与斑块半径无关**——
/// 半径 240 和半径 24 的耗时是一样的。
public class MossPatchFeature extends Feature<MossPatchFeature.Config> {
    /// 单个区块最多铺多少格，兜底防止极端洞穴把单区块写爆。
    public static final int MAX_PER_CHUNK = 256;
    private static final Direction[] DIRECTIONS = Direction.values();
    /// 与其它哈希用途区分开的盐。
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
        // 16×16 的区块最多横跨 2×2 个网格，逐个网格算自己那一份
        for (int cellX = Math.floorDiv(chunkMinX, cellSize), lastX = Math.floorDiv(chunkMinX + 15, cellSize); cellX <= lastX; cellX++) {
            for (int cellZ = Math.floorDiv(chunkMinZ, cellSize), lastZ = Math.floorDiv(chunkMinZ + 15, cellSize); cellZ <= lastZ; cellZ++) {
                RandomSource random = createRandom(level, cellX, cellZ);
                if (random.nextFloat() >= config.chance()) continue;
                Holder<Block> holder = config.mosses().getRandomElement(random).orElse(null);
                if (holder == null || !(holder.value() instanceof MultifaceBlock moss)) continue;

                int radius = config.radius();
                // 圆心限制在网格中部，保证相邻网格的斑块不会互相重叠（不同苔藓叠在一起会互相顶掉）
                int margin = Math.max(0, cellSize - 2 * radius);
                int centerX = cellX * cellSize + radius + (margin > 0 ? random.nextInt(margin) : 0);
                int centerZ = cellZ * cellSize + radius + (margin > 0 ? random.nextInt(margin) : 0);
                int radiusSqr = radius * radius;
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
            boolean touched = false;
            for (Direction direction : DIRECTIONS) {
                neighbor.setWithOffset(cursor, direction);
                if (!isSupport(level.getBlockState(neighbor))) continue;
                BlockState placedState = moss.getStateForPlacement(current, level, cursor, direction);
                if (placedState == null) continue;
                level.setBlock(cursor, placedState, 3);
                current = placedState;
                touched = true;
                if (++placed >= limit) break;
            }
            if (touched) level.getChunk(cursor).markPosForPostprocessing(cursor.immutable());
            if (placed >= limit) break;
        }
        return placed;
    }

    /// 网格骰子：同一网格在所有区块里算出的种子必须完全一致。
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
