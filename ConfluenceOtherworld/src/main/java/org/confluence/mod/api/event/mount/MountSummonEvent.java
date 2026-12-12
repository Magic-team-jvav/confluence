package org.confluence.mod.api.event.mount;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import org.confluence.mod.common.entity.mount.AbstractMountEntity;

/**
 * 服务端从手中或坐骑槽召唤坐骑时触发。
 */
public abstract class MountSummonEvent extends PlayerEvent {
    private final AbstractMountEntity mount;

    protected MountSummonEvent(ServerPlayer player, AbstractMountEntity mount) {
        super(player);
        this.mount = mount;
    }

    public AbstractMountEntity getMount() {return mount;}

    /**
     * 坐骑已绑定主人，尚未加入世界。取消后本次召唤终止。
     */
    public static final class Pre extends MountSummonEvent implements ICancellableEvent {
        public Pre(ServerPlayer player, AbstractMountEntity mount) {
            super(player, mount);
        }
    }

    /**
     * 仅在坐骑加入世界且玩家成功骑乘后触发。
     */
    public static final class Post extends MountSummonEvent {
        public Post(ServerPlayer player, AbstractMountEntity mount) {
            super(player, mount);
        }
    }
}
