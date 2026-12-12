package org.confluence.mod.api.event.player;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraftforge.event.entity.player.PlayerEvent;

/**
 * 服务端生成汇流死亡界面的等待时间时触发。此值控制客户端复活按钮的倒计时。
 */
public final class RespawnDelayEvent extends PlayerEvent {
    private final boolean bossPresent;
    private int seconds;

    public RespawnDelayEvent(ServerPlayer player, boolean bossPresent, int seconds) {
        super(player);
        this.bossPresent = bossPresent;
        setSeconds(seconds);
    }

    /**
     * @return 死亡时是否有存活的汇流 Boss 向该玩家显示血条。非 Boss 战默认等待 0 秒。
     */
    public boolean isBossPresent() {
        return bossPresent;
    }

    public int getSeconds() {
        return seconds;
    }

    /**
     * @param seconds 等待秒数，客户端按每秒 20 刻换算
     */
    public void setSeconds(int seconds) {
        this.seconds = Mth.clamp(seconds, 0, Integer.MAX_VALUE / 20);
    }
}
