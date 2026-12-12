package org.confluence.mod.api.event.gameevent;

import net.minecraft.resources.ResourceKey;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;
import org.confluence.mod.client.gameevent.AfterRenderSky;
import org.confluence.mod.common.gameevent.GameEvent;

import java.util.Map;

/**
 * 在模组事件总线上为世界事件注册天空绘制完成后的渲染回调。
 */
public class GameEventAfterRenderSkyRegisterEvent extends Event implements IModBusEvent {
    private final Map<ResourceKey<? extends GameEvent>, AfterRenderSky> map;

    public GameEventAfterRenderSkyRegisterEvent(Map<ResourceKey<? extends GameEvent>, AfterRenderSky> map) {
        this.map = map;
    }

    /** 指定事件运行期间的天空渲染回调。每个事件键只能注册一次。 */
    public <E extends GameEvent> void register(ResourceKey<E> key, AfterRenderSky afterRenderSky) {
        if (map.containsKey(key)) {
            throw new IllegalArgumentException("Duplicated Callback: " + key);
        }
        map.put(key, afterRenderSky);
    }
}
