package org.confluence.mod.common.block.natural.sapling;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.grower.AbstractTreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.confluence.mod.api.event.growth.StoneSaplingGrowthEvent;
import org.mesdag.portlib.event.PortEventHandler;

public class StoneSaplingBlock extends SaplingBlock {
    public StoneSaplingBlock(AbstractTreeGrower treeGrower) {
        super(treeGrower, BlockBehaviour.Properties.copy(Blocks.OAK_SAPLING));
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!level.isAreaLoaded(pos, 1)) return;
        boolean allowed = level.getMaxLocalRawBrightness(pos.above()) <= 10 && random.nextInt(10) == 0 && pos.getY() <= 40;
        if (PortEventHandler.postEventWithReturn(new StoneSaplingGrowthEvent(level, pos, state,
                StoneSaplingGrowthEvent.Cause.RANDOM_TICK, allowed)).isAllowed()) {
            this.advanceTree(level, pos, state, random);
        }
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state, boolean isClient) {
        return PortEventHandler.postEventWithReturn(new StoneSaplingGrowthEvent(level, pos, state,
                StoneSaplingGrowthEvent.Cause.BONEMEAL, false)).isAllowed();
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockState blockBelow = level.getBlockState(pos.below());
        return blockBelow.is(Blocks.DEEPSLATE) || blockBelow.is(Blocks.STONE);
    }
}
