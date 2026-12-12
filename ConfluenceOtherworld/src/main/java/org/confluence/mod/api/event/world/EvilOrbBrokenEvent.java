package org.confluence.mod.api.event.world;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.eventbus.api.Event;

/**
 * 服务端在暗影珠或猩红之心计入世界进度后、检查对应 Boss 是否已存在前触发。爆炸破坏也会计数。
 */
public final class EvilOrbBrokenEvent extends Event {
    private final ServerLevel level;
    private final BlockPos pos;
    private final BlockState state;
    private final int count;
    private boolean summonBoss;

    public EvilOrbBrokenEvent(ServerLevel level, BlockPos pos, BlockState state, int count, boolean summonBoss) {
        this.level = level;
        this.pos = pos.immutable();
        this.state = state;
        this.count = count;
        this.summonBoss = summonBoss;
    }

    public ServerLevel getLevel() {
        return level;
    }

    public BlockPos getPos() {
        return pos;
    }

    public BlockState getState() {
        return state;
    }

    /**
     * @return 暗影珠与猩红之心共用的累计破坏次数，包含本次
     */
    public int getCount() {
        return count;
    }

    /**
     * @return 是否尝试召唤对应 Boss，默认每破坏三个触发一次
     */
    public boolean shouldSummonBoss() {
        return summonBoss;
    }

    /**
     * 指定本次破坏是否尝试召唤 Boss。已有同种 Boss 时仍会跳过召唤，累计次数不受影响。
     */
    public void setSummonBoss(boolean summonBoss) {
        this.summonBoss = summonBoss;
    }
}
