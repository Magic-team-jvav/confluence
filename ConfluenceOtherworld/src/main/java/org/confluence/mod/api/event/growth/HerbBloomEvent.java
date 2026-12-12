package org.confluence.mod.api.event.growth;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.level.BlockEvent;

/**
 * 服务端在药草开花和闭合前检查开花条件。已开花的药草也会触发此事件。
 */
public final class HerbBloomEvent extends BlockEvent {
    private boolean canBloom;

    public HerbBloomEvent(ServerLevel level, BlockPos pos, BlockState state, boolean canBloom) {
        super(level, pos, state);
        this.canBloom = canBloom;
    }

    public boolean canBloom() {
        return canBloom;
    }

    /**
     * 设置本次环境检查是否允许药草开花。
     */
    public void setCanBloom(boolean canBloom) {
        this.canBloom = canBloom;
    }
}
