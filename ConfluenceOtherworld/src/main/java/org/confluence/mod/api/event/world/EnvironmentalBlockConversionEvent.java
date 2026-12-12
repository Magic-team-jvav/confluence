package org.confluence.mod.api.event.world;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.eventbus.api.Event;
import org.confluence.mod.common.block.functional.terraform.Solution;

/**
 * 环境改造机器即将替换方块时在服务端触发。仅影响当前方块，群系转换独立结算。
 */
public final class EnvironmentalBlockConversionEvent extends Event {
    private final ServerLevel level;
    private final BlockPos pos;
    private final Solution solution;
    private final BlockState source;
    private BlockState target;

    public EnvironmentalBlockConversionEvent(ServerLevel level, BlockPos pos, Solution solution, BlockState source, BlockState target) {
        this.level = level;
        this.pos = pos;
        this.solution = solution;
        this.source = source;
        this.target = target;
    }

    public ServerLevel getLevel() {
        return level;
    }

    public BlockPos getPos() {
        return pos;
    }

    public Solution getSolution() {
        return solution;
    }

    public BlockState getSource() {
        return source;
    }

    public BlockState getTarget() {
        return target;
    }

    /**
     * @param target 要写入的方块状态。传入 {@link #getSource()} 可保留原方块。
     */
    public void setTarget(BlockState target) {
        this.target = target;
    }
}
