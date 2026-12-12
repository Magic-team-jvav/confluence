package org.confluence.mod.api.event.world;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.eventbus.api.Event;
import org.confluence.mod.common.gameevent.GameEvent;

/**
 * 服务端首次将击败记录写入当前存档后触发。重复击败、读取存档和客户端同步均不会触发。
 */
public abstract class FirstDefeatEvent extends Event {
    /**
     * 此时已根据击败记录更新世界进度。
     */
    public static final class Boss extends FirstDefeatEvent {
        private final EntityType<?> type;

        public Boss(EntityType<?> type) {
            this.type = type;
        }

        public EntityType<?> getType() {
            return type;
        }
    }

    /**
     * 当前存档首次记录指定世界事件已被击败时触发。
     */
    public static final class WorldEvent extends FirstDefeatEvent {
        private final ResourceKey<? extends GameEvent> key;

        public WorldEvent(ResourceKey<? extends GameEvent> key) {
            this.key = key;
        }

        public ResourceKey<? extends GameEvent> getKey() {
            return key;
        }
    }
}
