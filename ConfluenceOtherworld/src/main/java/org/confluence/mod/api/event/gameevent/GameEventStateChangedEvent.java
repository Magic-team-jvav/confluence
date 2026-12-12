package org.confluence.mod.api.event.gameevent;

import net.minecraftforge.eventbus.api.Event;
import org.confluence.mod.common.gameevent.GameEvent;

/**
 * 服务端完成世界事件的启动或结束处理后触发。读档恢复和向玩家同步已有状态时不触发。
 */
public final class GameEventStateChangedEvent extends Event {
    private final GameEvent gameEvent;
    private final boolean started;

    public GameEventStateChangedEvent(GameEvent gameEvent, boolean started) {
        this.gameEvent = gameEvent;
        this.started = started;
    }

    public GameEvent getGameEvent() {
        return gameEvent;
    }

    public boolean isStarted() {
        return started;
    }
}
