package org.confluence.mod.api.event.gameevent;

import net.minecraft.resources.ResourceKey;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;
import org.confluence.mod.client.gameevent.GameEventSyncCallback;
import org.confluence.mod.common.gameevent.GameEvent;

import java.util.Map;

/**
 * 在模组事件总线上注册世界事件的同步回调。每个事件键只能注册一次。
 */
public class GameEventSyncCallbackRegisterEvent extends Event implements IModBusEvent {
    private final Map<ResourceKey<? extends GameEvent>, GameEventSyncCallback> map;

    public GameEventSyncCallbackRegisterEvent(Map<ResourceKey<? extends GameEvent>, GameEventSyncCallback> map) {
        this.map = map;
    }

    /** 客户端收到该事件的状态同步时调用。玩家进入世界时也会同步已经开始的事件。 */
    public <E extends GameEvent> void register(ResourceKey<E> key, GameEventSyncCallback callback) {
        if (map.containsKey(key)) {
            throw new IllegalArgumentException("Duplicated Callback: " + key);
        }
        map.put(key, callback);
    }
}
