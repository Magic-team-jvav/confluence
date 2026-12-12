package org.confluence.mod.api.event.world;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.eventbus.api.Cancelable;
import net.minecraftforge.eventbus.api.Event;

/**
 * 服务端陨石落地时触发。取消 Pre 会跳过地形生成，只有生成成功后才会触发 Post。
 */
public abstract class MeteoriteLandingEvent extends Event {
    private final ServerLevel level;
    private final BlockPos origin;

    protected MeteoriteLandingEvent(ServerLevel level, BlockPos origin) {
        this.level = level;
        this.origin = origin;
    }

    public ServerLevel getLevel() {
        return level;
    }

    public BlockPos getOrigin() {
        return origin;
    }

    /**
     * 落点已确定，尚未为生成陨石加载周边区块。
     */
    @Cancelable
    public static final class Pre extends MeteoriteLandingEvent {
        public Pre(ServerLevel level, BlockPos origin) {
            super(level, origin);
        }
    }

    /**
     * 陨石地形已生成，临时加载的区块已解除强制加载。
     */
    public static final class Post extends MeteoriteLandingEvent {
        public Post(ServerLevel level, BlockPos origin) {
            super(level, origin);
        }
    }
}
