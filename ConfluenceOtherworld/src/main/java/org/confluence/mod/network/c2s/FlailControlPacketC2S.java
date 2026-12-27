package org.confluence.mod.network.c2s;

import io.netty.buffer.ByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.attachment.FlailSession;
import org.mesdag.portlib.network.IPortPacket;
import org.mesdag.portlib.network.PortPacketDistributor;
import org.mesdag.portlib.network.codec.PortStreamCodec;

/// 只发送按键动作，服务端根据当前主手与在场链球决定能否执行。
public record FlailControlPacketC2S(Action action) implements IPortPacket.C2S {
    public static final ResourceLocation ID = Confluence.asResource("flail_control");
    public static final PortStreamCodec<ByteBuf, FlailControlPacketC2S>
            STREAM_CODEC = new PortStreamCodec<>() {
        @Override
        public FlailControlPacketC2S decode(ByteBuf buffer) {
            int ordinal = buffer.readUnsignedByte();
            if (ordinal >= Action.values().length) {
                throw new IllegalArgumentException("Unknown flail control action");
            }
            return new FlailControlPacketC2S(Action.values()[ordinal]);
        }

        @Override
        public void encode(ByteBuf buffer, FlailControlPacketC2S packet) {
            buffer.writeByte(packet.action.ordinal());
        }
    };

    @Override
    public ResourceLocation identifier() {
        return ID;
    }

    @Override
    public void work(ServerPlayer player) {
        FlailSession session = FlailSession.of(player);
        switch (action) {
            case PRESS -> session.press(player);
            case RELEASE -> session.release(player);
            case CANCEL -> session.cancel();
            case SWITCH_MODE -> session.switchMode(player);
        }
    }

    public static void send(Action action) {
        PortPacketDistributor.sendToServer(new FlailControlPacketC2S(action));
    }

    public enum Action {
        RELEASE,
        PRESS,
        CANCEL,
        SWITCH_MODE
    }
}
