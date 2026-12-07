package org.confluence.mod.common.block.functional;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;

public class SturdyTempleBricksBlock extends Block {
    public static final MapCodec<SturdyTempleBricksBlock> CODEC = simpleCodec(SturdyTempleBricksBlock::new);

    public SturdyTempleBricksBlock(Properties properties) {
        super(properties.strength(-1, 3600000).pushReaction(PushReaction.BLOCK));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    public boolean canEntityDestroy(BlockState state, BlockGetter level, BlockPos pos, Entity entity) {
        return false;
    }
}
