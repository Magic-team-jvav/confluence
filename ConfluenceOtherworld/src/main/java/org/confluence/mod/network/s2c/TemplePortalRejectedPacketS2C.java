package org.confluence.mod.network.s2c;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.player.Player;
import org.confluence.lib.network.IPacketS2C;
import org.confluence.mod.Confluence;
import org.confluence.mod.client.renderer.TemplePortalTransition;

/** 服务端拒绝传送时结束客户端的预渐黑，不用超时猜测网络或加载是否已经完成。 */
public record TemplePortalRejectedPacketS2C() implements IPacketS2C {
    public static final TemplePortalRejectedPacketS2C INSTANCE = new TemplePortalRejectedPacketS2C();
    public static final Type<TemplePortalRejectedPacketS2C> TYPE = Confluence.createType("temple_portal_rejected");
    public static final StreamCodec<ByteBuf, TemplePortalRejectedPacketS2C> STREAM_CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public Type<TemplePortalRejectedPacketS2C> type() { return TYPE; }

    @Override
    public void work(Player player) { TemplePortalTransition.rejectEntry(); }
}
