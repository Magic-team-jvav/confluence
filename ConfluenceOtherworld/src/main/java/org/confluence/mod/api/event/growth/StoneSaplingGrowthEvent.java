package org.confluence.mod.api.event.growth;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.eventbus.api.Event;

/// 石树苗随机生长时在服务端触发，检查骨粉能否使用时两端都可能触发。
/// 允许生长后仍由树木生成器检查空间。
public final class StoneSaplingGrowthEvent extends Event {
    private final LevelReader level;
    private final BlockPos pos;
    private final BlockState state;
    private final Cause cause;
    private boolean allowed;

    public StoneSaplingGrowthEvent(LevelReader level, BlockPos pos, BlockState state, Cause cause, boolean allowed) {
        this.level = level;
        this.pos = pos;
        this.state = state;
        this.cause = cause;
        this.allowed = allowed;
    }

    public LevelReader getLevel() {
        return level;
    }

    public BlockPos getPos() {
        return pos;
    }

    public BlockState getState() {
        return state;
    }

    public Cause getCause() {
        return cause;
    }

    public boolean isAllowed() {
        return allowed;
    }

    /// 指定本次随机刻或骨粉催生能否使石树苗生长。
    public void setAllowed(boolean allowed) {
        this.allowed = allowed;
    }

    /// 区分自然生长检查和骨粉使用条件检查。
    public enum Cause {
        RANDOM_TICK,
        BONEMEAL
    }
}
