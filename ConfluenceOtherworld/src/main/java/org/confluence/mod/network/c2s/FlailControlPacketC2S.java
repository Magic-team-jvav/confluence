package org.confluence.mod.network.c2s;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import org.confluence.lib.network.IPacketC2S;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.attachment.FlailSession;

/// 只发送按键动作，服务端根据当前主手与在场链球决定能否执行。
public record FlailControlPacketC2S(Action action) implements IPacketC2S {
    public static final Type<FlailControlPacketC2S> TYPE = Confluence.createType("flail_control");
    public static final StreamCodec<ByteBuf, FlailControlPacketC2S>
            STREAM_CODEC = new StreamCodec<>() {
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
    public Type<FlailControlPacketC2S> type() {
        return TYPE;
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
        PacketDistributor.sendToServer(new FlailControlPacketC2S(action));
    }

    public enum Action {
        RELEASE,
        PRESS,
        CANCEL,
        SWITCH_MODE
    }
}
