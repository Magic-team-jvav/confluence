package org.confluence.mod.common.item.common;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.confluence.mod.common.block.functional.TemplePortalFrame;
import org.confluence.mod.common.block.functional.TemplePortalBlock;
import org.confluence.mod.common.block.functional.TemplePortalTravel;
import org.confluence.mod.common.init.block.FunctionalBlocks;
import org.confluence.mod.util.OverworldUtils;

/// 开发用、不消耗的开启工具；对完整框架的任意一格使用即可。
public class TemplePortalActivatorItem extends Item {
    public TemplePortalActivatorItem() {
        super(new Properties().stacksTo(1));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        var level = context.getLevel();
        var player = context.getPlayer();
        BlockPos clicked = context.getClickedPos();
        BlockState clickedState = level.getBlockState(clicked);
        if (!clickedState.is(FunctionalBlocks.TEMPLE_PORTAL_FRAME) && !clickedState.is(FunctionalBlocks.TEMPLE_PORTAL)) return InteractionResult.PASS;
        if (player == null || !player.mayBuild() || !level.mayInteract(player, clicked)) return InteractionResult.FAIL;
        var frame = TemplePortalFrame.find(clicked,
                pos -> level.getBlockState(pos).is(FunctionalBlocks.TEMPLE_PORTAL_FRAME),
                pos -> {
                    BlockState state = level.getBlockState(pos);
                    return state.isAir() || state.is(FunctionalBlocks.TEMPLE_PORTAL);
                });
        if (frame.isEmpty()) {
            if (!level.isClientSide) player.displayClientMessage(Component.translatable("message.confluence.temple_portal.invalid_frame"), true);
            return InteractionResult.FAIL;
        }
        var interior = frame.get().interiorPositions();
        for (BlockPos pos : interior) {
            if (!level.mayInteract(player, pos) || !player.mayUseItemAt(pos, context.getClickedFace(), context.getItemInHand())) return InteractionResult.FAIL;
        }
        if (level instanceof ServerLevel serverLevel) {
            if (OverworldUtils.getLevel(serverLevel.getServer(), OverworldUtils.xen()) == null) {
                player.displayClientMessage(Component.translatable("message.confluence.temple_portal.missing_dimension"), true);
                return InteractionResult.FAIL;
            }
            if (OverworldUtils.isOverworld(serverLevel) && !TemplePortalTravel.preparePair(serverLevel, frame.get())) {
                player.displayClientMessage(Component.translatable("message.confluence.temple_portal.cannot_pair"), true);
                return InteractionResult.FAIL;
            }
            BlockState portal = FunctionalBlocks.TEMPLE_PORTAL.get().defaultBlockState()
                    .setValue(TemplePortalBlock.HANGING, OverworldUtils.isXen(serverLevel));
            // 整片门面放完后再通知邻居。
            for (BlockPos pos : interior) level.setBlock(pos, portal, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            for (BlockPos pos : interior) {
                portal.updateNeighbourShapes(level, pos, Block.UPDATE_ALL);
                level.updateNeighborsAt(pos, portal.getBlock());
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
