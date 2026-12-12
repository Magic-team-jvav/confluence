package org.confluence.mod.api.event.world;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import java.util.List;

/**
 * 困难模式下，服务端在玩家摧毁祭坛并解锁一批矿石后触发。所有批次解锁后不再触发。
 */
public final class OreRevealEvent extends PlayerEvent {
    private final BlockPos pos;
    private final int step;
    private final List<BlockState> ores;

    public OreRevealEvent(ServerPlayer player, BlockPos pos, int step, List<BlockState> ores) {
        super(player);
        this.pos = pos.immutable();
        this.step = step;
        this.ores = List.copyOf(ores);
    }

    public BlockPos getPos() {
        return pos;
    }

    /**
     * @return 本次解锁的批次编号，从 0 开始，跨矿种连续计数
     */
    public int getStep() {
        return step;
    }

    /**
     * @return 本批次解除伪装的矿石状态，列表不可修改
     */
    public List<BlockState> getOres() {
        return ores;
    }
}
