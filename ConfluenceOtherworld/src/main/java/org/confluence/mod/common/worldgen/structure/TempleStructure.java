package org.confluence.mod.common.worldgen.structure;

import com.mojang.serialization.MapCodec;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import org.confluence.lib.common.worldgen.structure.GridPiece;
import org.confluence.mod.common.init.ModStructures;
import org.confluence.mod.common.init.block.DecorativeBlocks;

import java.util.List;
import java.util.Optional;

import static org.confluence.lib.util.LibStructureUtils.getHeight;

/// 神庙结构草稿：目前只在起点放置一块普通神庙砖。
public class TempleStructure extends Structure {
    public static final MapCodec<TempleStructure> CODEC = simpleCodec(TempleStructure::new);

    public TempleStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        int x = context.chunkPos().getMiddleBlockX();
        int z = context.chunkPos().getMiddleBlockZ();
        BlockPos origin = new BlockPos(x, getHeight(x, z, context) + 1, z);
        return Optional.of(new GenerationStub(origin, builder -> {
            Object2IntMap<BlockPos> blocks = new Object2IntOpenHashMap<>();
            generateTemple(origin, blocks);
            GridPiece.addPieces(blocks, List.of(DecorativeBlocks.LIHZAHRD_BRICKS.FULL.get().defaultBlockState()), builder);
        }));
    }

    /// 在这里手写神庙几何；坐标相对 origin 偏移，材质下标对应上面的方块列表。
    private void generateTemple(BlockPos origin, Object2IntMap<BlockPos> blocks) {
        // TODO: 替换为实际的神庙生成内容。
        blocks.put(origin, 0);
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.TEMPLE.get();
    }
}
