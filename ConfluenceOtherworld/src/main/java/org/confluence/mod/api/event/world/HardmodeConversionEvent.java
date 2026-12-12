package org.confluence.mod.api.event.world;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.eventbus.api.Event;

/**
 * 服务端首次生成困难模式地形转换计划前触发。跳过地形转换仍会进入困难模式，继续存档中的转换计划时不会再次触发。
 */
public final class HardmodeConversionEvent extends Event {
    private final ServerLevel level;
    private BlockPos origin;
    private boolean enabled;

    public HardmodeConversionEvent(ServerLevel level, BlockPos origin, boolean enabled) {
        this.level = level;
        this.origin = origin;
        this.enabled = enabled;
    }

    public ServerLevel getLevel() {
        return level;
    }

    public BlockPos getOrigin() {
        return origin;
    }

    public boolean isEnabled() {
        return enabled;
    }

    /**
     * @param origin 转换区域的水平中心，纵坐标固定在世界底部
     */
    public void setOrigin(BlockPos origin) {
        this.origin = origin.atY(level.getMinBuildHeight()).immutable();
    }

    /**
     * 关闭后仍进入困难模式，只跳过地形转换。
     */
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }
}
