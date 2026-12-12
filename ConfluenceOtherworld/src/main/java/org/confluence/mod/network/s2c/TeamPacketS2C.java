package org.confluence.mod.network.s2c;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.attachment.PlayerSpecialData;
import org.confluence.mod.common.data.Team;
import org.mesdag.portlib.network.IPortPacket;
import org.mesdag.portlib.network.PortPacketDistributor;
import org.mesdag.portlib.network.codec.PortStreamCodec;

/// 同步指定玩家的队伍和 PvP 状态。
public record TeamPacketS2C(int playerId, Team team, boolean pvp) implements IPortPacket.S2C {
    public static final byte TEAM_MASK = 0b0001_1111;
    public static final byte PVP_MASK = 0b0100_0000;
    public static final ResourceLocation ID = Confluence.asResource("team");
    public static final PortStreamCodec<FriendlyByteBuf, TeamPacketS2C> STREAM_CODEC = new PortStreamCodec<>() {
        @Override
        public TeamPacketS2C decode(FriendlyByteBuf buffer) {
            byte b = buffer.readByte();
            return new TeamPacketS2C(buffer.readVarInt(), Team.TEAMS[b & TEAM_MASK], (b & PVP_MASK) != 0);
        }

        @Override
        public void encode(FriendlyByteBuf buffer, TeamPacketS2C value) {
            buffer.writeByte((byte) (value.team.ordinal() | (value.pvp ? PVP_MASK : 0)));
            buffer.writeVarInt(value.playerId);
        }
    };

    @Override
    public ResourceLocation identifier() {
        return ID;
    }

    @Override
    public void work(Player player) {
        if (player.level().getEntity(playerId) instanceof Player target) {
            PlayerSpecialData data = PlayerSpecialData.of(target);
            data.setTeam(team);
            data.setPvP(pvp);
        }
    }

    public static void sendToClient(ServerPlayer sendTo, ServerPlayer target) {
        PortPacketDistributor.sendToPlayer(sendTo, makePacket(target));
    }

    public static void broadcast(ServerPlayer player) {
        PortPacketDistributor.sendToPlayersTrackingEntityAndSelf(player, makePacket(player));
    }

    private static TeamPacketS2C makePacket(Player player) {
        PlayerSpecialData data = PlayerSpecialData.of(player);
        return new TeamPacketS2C(player.getId(), data.getTeam(), data.isPvP());
    }
}
