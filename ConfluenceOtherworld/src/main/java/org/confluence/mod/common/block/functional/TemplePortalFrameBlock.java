package org.confluence.mod.common.block.functional;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.init.block.FunctionalBlocks;
import org.confluence.mod.util.OverworldUtils;

import java.util.LinkedHashSet;
import java.util.Set;

public class TemplePortalFrameBlock extends Block {
    public static final MapCodec<TemplePortalFrameBlock> CODEC = simpleCodec(TemplePortalFrameBlock::new);
    private static final Component BREAK_WARNING = Component.translatable("message.confluence.temple_portal.break_warning",
            Component.literal("3").withStyle(style -> style.withFont(Confluence.asResource("button"))));

    public TemplePortalFrameBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void attack(BlockState state, Level level, BlockPos pos, Player player) {
        if (!level.isClientSide && !player.isCreative() && !OverworldUtils.isXen(level)) {
            player.displayClientMessage(BREAK_WARNING, true);
        }
    }

    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        // Xen 的门框不提供生存拆除入口；主世界仍按原有 Shift 与镐力条件处理。
        if (OverworldUtils.isXen(player.level()) && !player.isCreative()) return 0;
        // Shift 只是确认；工具仍须通过普通神庙砖相同的镐力/采集等级检查。
        return player.isShiftKeyDown() && player.hasCorrectToolForDrops(state)
                ? super.getDestroyProgress(state, player, level, pos) : 0;
    }

    @Override
    public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player, boolean willHarvest, FluidState fluid) {
        // 在实际移除入口再检查一次，避免加速挖掘等实现绕过挖掘进度判断。
        if (OverworldUtils.isXen(level) && !player.isCreative()) return false;
        return super.onDestroyedByPlayer(state, level, pos, player, willHarvest, fluid);
    }

    @Override
    public boolean canEntityDestroy(BlockState state, BlockGetter level, BlockPos pos, Entity entity) {
        return false;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        super.onRemove(state, level, pos, newState, movedByPiston);
        if (level.isClientSide || newState.is(this)) return;
        // 将刚移除的框架格暂视为仍存在，才能识别原来的门，包含不与门面相邻的四角。
        // 先收集共用边界内的全部位置，再一次清理；缺口和断开的门面均不影响识别。
        Set<BlockPos> interior = new LinkedHashSet<>();
        for (var frame : TemplePortalFrame.findBoundaries(pos,
                p -> p.equals(pos) || level.hasChunkAt(p) && level.getBlockState(p).is(this))) {
            interior.addAll(frame.interiorPositions());
            if (level instanceof ServerLevel serverLevel) TemplePortalTravel.forget(serverLevel, frame);
        }
        FunctionalBlocks.TEMPLE_PORTAL.get().clearWithin(level, interior);
    }
}
