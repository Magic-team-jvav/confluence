package org.confluence.mod.common.block.natural;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import org.confluence.mod.common.init.entity.MonsterEntities;
import org.jetbrains.annotations.Nullable;

public final class IceMelonBlock extends Block {
    public IceMelonBlock() {
        super(Properties.ofFullCopy(Blocks.STONE_BRICKS).mapColor(MapColor.TERRACOTTA_BLUE));
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (!(level instanceof ServerLevel server) || !level.getBlockState(pos.below()).is(Blocks.ICE) || !level.getBlockState(pos.below(2)).is(Blocks.ICE))
            return;
        var golem = MonsterEntities.ICE_MELON_GOLEM.get().create(server);
        if (golem == null) return;
        golem.moveTo(pos.below(2), placer == null ? 0 : placer.getYRot(), 0);
        if (!server.addFreshEntity(golem)) return;
        for (int i = 0; i < 3; i++) level.removeBlock(pos.below(i), false);
    }
}
