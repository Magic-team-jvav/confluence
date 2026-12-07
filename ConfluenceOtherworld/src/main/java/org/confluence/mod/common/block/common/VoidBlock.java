package org.confluence.mod.common.block.common;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import org.confluence.mod.common.init.block.ModBlocks;

public class VoidBlock extends LiquidBlock {
    public VoidBlock(FlowingFluid fluid, Properties properties) {
        super(fluid, properties);
    }

    // Retain the old type for saved chunk data; liquid blocks no longer create block entities.
    public static class VoidBlockEntity extends BlockEntity {
        public VoidBlockEntity(BlockPos pos, BlockState state) {
            super(ModBlocks.VOID_BLOCK_ENTITY.get(), pos, state);
        }
    }
}
