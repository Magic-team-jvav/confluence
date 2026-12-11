package org.confluence.mod.common.worldgen.structure;

import com.mojang.serialization.MapCodec;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import org.confluence.lib.common.worldgen.structure.GridPiece;
import org.confluence.lib.util.LibMathUtils;
import org.confluence.lib.util.LibUtils;
import org.confluence.mod.common.init.ModStructures;
import org.confluence.mod.common.init.block.NatureBlocks;
import org.confluence.mod.util.OverworldUtils;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.confluence.lib.util.LibGeometryUtils.ellipsoidPos;
import static org.confluence.lib.util.LibGeometryUtils.frustumSetPos;
import static org.confluence.lib.util.LibStructureUtils.ellipsoid;

public final class SpiderNestStructure extends Structure {
    public static final MapCodec<SpiderNestStructure> CODEC = simpleCodec(SpiderNestStructure::new);
    /// 主干上下跨度的一半，与大理石洞、花岗岩洞同量级。
    private static final int NEST_HALF_HEIGHT = 14;
    /// 洞壁之外的空气里贴壁点缀蛛网的概率；只做稀疏装饰，避免整洞蛛网拖慢渲染与碰撞。
    private static final float COBWEB_CHANCE = 0.12F;
    /// 蛛网总量上限：即使洞室被放大，蛛网数量也不会随体积线性增长。
    private static final int MAX_COBWEBS = 320;
    private static final float SPIDER_EGG_CHANCE = 0.02F;
    /// 蜘蛛卵总量上限，避免大洞室里地面被蜘蛛卵铺满。
    private static final int MAX_SPIDER_EGGS = 48;

    public SpiderNestStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        int minimum = context.heightAccessor().getMinBuildHeight() + 16 + NEST_HALF_HEIGHT;
        int maximum = Math.min(OverworldUtils.getUndergroundY() - 8,
                context.chunkGenerator().getFirstFreeHeight(context.chunkPos().getMiddleBlockX(), context.chunkPos().getMiddleBlockZ(), Heightmap.Types.WORLD_SURFACE_WG, context.heightAccessor(), context.randomState()) - 20);
        if (maximum <= minimum) return Optional.empty();
        BlockPos center = context.chunkPos().getMiddleBlockPosition(context.random().nextInt(minimum, maximum + 1));
        return Optional.of(new GenerationStub(center, builder -> {
            Object2IntMap<BlockPos> blocks = new Object2IntOpenHashMap<>();
            WorldgenRandom random = context.random();
            /// 与大理石洞、花岗岩洞同构：先铺一条带扰动的竖直主干，再沿主干撒洞室节点，最后挖空内侧。
            Vector3f start = new Vector3f(center.getX() + random.nextInt(-3, 4), center.getY() + NEST_HALF_HEIGHT, center.getZ() + random.nextInt(-3, 4));
            Vector3f end = new Vector3f(center.getX() + random.nextInt(-3, 4), center.getY() - NEST_HALF_HEIGHT, center.getZ() + random.nextInt(-3, 4));
            List<Vector3f> spine = frustumSetPos(start, end, random.nextInt(30, 33) + 0.5F, random.nextInt(30, 33) + 0.5F, 0.0002F, random);
            List<Vector3f> nodes = new ArrayList<>();
            for (Vector3f point : spine) {
                nodes.addAll(ellipsoidPos(12.5F, 9.5F, 12.5F, LibMathUtils.fromVector3f(point), 0.002F, random));
            }
            /// 先把所有洞室节点铺成蛛巢石，再统一挖空，相交处不会互相切断洞壁。
            for (Vector3f point : nodes) {
                ellipsoid(10.5F, 7.5F, 10.5F, LibMathUtils.fromVector3f(point), 1, true, blocks);
            }
            for (Vector3f point : nodes) {
                ellipsoid(random.nextInt(5, 8) + 0.5F, 5.5F, random.nextInt(5, 8) + 0.5F, LibMathUtils.fromVector3f(point), 0, true, blocks);
            }
            List<BlockPos> interior = new ArrayList<>();
            for (BlockPos pos : blocks.keySet()) {
                if (blocks.getInt(pos) == 0) interior.add(pos);
            }
            spreadDecorations(blocks, interior, random);
            /// 洞壁使用蜘蛛巢作为迷你群系的计数方块，蛛网只负责洞内稀疏装饰，蜘蛛卵是稀有的地面点缀。
            GridPiece.addPieces(blocks, new ArrayList<>(List.of(Blocks.AIR.defaultBlockState(), NatureBlocks.SPIDER_NEST_STONE.get().defaultBlockState(), Blocks.COBWEB.defaultBlockState(), NatureBlocks.SPIDER_EGGS.get().defaultBlockState())), builder);
        }));
    }

    /// 洞内装饰：贴地空气里少量蜘蛛卵，贴壁空气里稀疏蛛网；两者都设总量上限，避免过量方块导致卡顿。
    private static void spreadDecorations(Object2IntMap<BlockPos> blocks, List<BlockPos> interior, RandomSource random) {
        int cobwebs = 0;
        int eggs = 0;
        for (BlockPos pos : interior) {
            if (eggs < MAX_SPIDER_EGGS && blocks.getInt(pos.below()) == 1 && random.nextFloat() < SPIDER_EGG_CHANCE) {
                blocks.put(pos, 3);
                ++eggs;
                continue;
            }
            if (cobwebs >= MAX_COBWEBS || random.nextFloat() >= COBWEB_CHANCE) continue;
            if (!nearWall(blocks, pos)) continue;
            blocks.put(pos, 2);
            ++cobwebs;
        }
    }

    /// 蛛网只挂在离洞壁两格以内的位置，洞室中心保持通透。
    private static boolean nearWall(Object2IntMap<BlockPos> blocks, BlockPos pos) {
        for (Direction direction : LibUtils.DIRECTIONS) {
            if (blocks.getInt(pos.relative(direction, 2)) == 1) return true;
        }
        return false;
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.SPIDER_NEST.get();
    }
}
