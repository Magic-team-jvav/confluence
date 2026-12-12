package org.confluence.mod.api.event.gameevent;

import net.minecraft.resources.ResourceKey;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;
import org.confluence.mod.common.gameevent.GameEvent;

import java.util.Map;

/**
 * 在模组事件总线上注册世界事件。每个事件键只能注册一次。
 */
public class CustomGameEventRegisterEvent extends Event implements IModBusEvent {
    private final Map<ResourceKey<? extends GameEvent>, GameEvent> map;

    public CustomGameEventRegisterEvent(Map<ResourceKey<? extends GameEvent>, GameEvent> map) {
        this.map = map;
    }

    /**
     * 按事件自身的键注册。入侵事件需覆写 {@link GameEvent#isInvasion()}。
     */
    public void register(GameEvent event) {
        var key = event.key();
        if (map.putIfAbsent(key, event) != null)
            throw new IllegalArgumentException("Duplicate game event: " + key);
    }

    /**
     * 返回当前已注册的事件是否占用了指定键。
     */
    public boolean isRegistered(ResourceKey<? extends GameEvent> key) {
        return map.containsKey(key);
    }

    /**
     * @param key 用于存档和网络同步的标识，必须与 {@link GameEvent#key()} 相同。
     * @param event 在服务端运行的事件实例。
     * @throws IllegalArgumentException 标识不匹配或已注册时抛出。
     */
    public <E extends GameEvent> void register(ResourceKey<E> key, E event) {
        if (key != event.key())
            throw new IllegalArgumentException("Registration key does not match the game event key");
        register(event);
    }
}
