package org.confluence.mod.network.c2s;

import io.netty.buffer.ByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.attachment.YoyoSession;
import org.mesdag.portlib.network.IPortPacket;
import org.mesdag.portlib.network.PortPacketDistributor;
import org.mesdag.portlib.network.codec.PortStreamCodec;

/// 两种按键共用同一套控制动作。物品、目标和射程由服务端确定。
public record YoyoControlPacketC2S(Action action, int amount) implements IPortPacket.C2S {
    public static final ResourceLocation ID = Confluence.asResource("yoyo_control");
    public static final PortStreamCodec<ByteBuf, YoyoControlPacketC2S>
            STREAM_CODEC = new PortStreamCodec<>() {
        @Override
        public YoyoControlPacketC2S decode(ByteBuf buffer) {
            int ordinal = buffer.readUnsignedByte();
            if (ordinal >= Action.values().length) {
                throw new IllegalArgumentException("Unknown yoyo control action");
            }
            return new YoyoControlPacketC2S(Action.values()[ordinal], buffer.readByte());
        }

        @Override
        public void encode(ByteBuf buffer, YoyoControlPacketC2S packet) {
            buffer.writeByte(packet.action.ordinal());
            buffer.writeByte(packet.amount);
        }
    };

    public YoyoControlPacketC2S {
        if (action == Action.ADJUST_RANGE && amount != -1 && amount != 1 || action != Action.ADJUST_RANGE && amount != 0) {
            throw new IllegalArgumentException("Invalid yoyo control amount");
        }
    }

    @Override
    public ResourceLocation identifier() {
        return ID;
    }

    @Override
    public void work(ServerPlayer player) {
        YoyoSession session = YoyoSession.of(player);
        switch (action) {
            case PRESS -> session.press(player);
            case RELEASE -> session.release(player);
            case CANCEL -> session.cancel();
            case ADJUST_RANGE -> session.adjustRange(player, amount);
        }
    }

    public static void sendPress() {
        PortPacketDistributor.sendToServer(new YoyoControlPacketC2S(Action.PRESS, 0));
    }

    public static void sendRelease() {
        PortPacketDistributor.sendToServer(new YoyoControlPacketC2S(Action.RELEASE, 0));
    }

    public static void sendCancel() {
        PortPacketDistributor.sendToServer(new YoyoControlPacketC2S(Action.CANCEL, 0));
    }

    public static void sendRangeAdjustment(int amount) {
        PortPacketDistributor.sendToServer(new YoyoControlPacketC2S(Action.ADJUST_RANGE, amount));
    }

    public enum Action {
        PRESS,
        RELEASE,
        ADJUST_RANGE,
        CANCEL
    }
}
