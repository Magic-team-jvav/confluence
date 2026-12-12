package org.confluence.mod.network.s2c;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;
import org.confluence.lib.network.IPacketS2C;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.attachment.PlayerSpecialData;
import org.confluence.mod.common.data.Team;

/// 同步指定玩家的队伍和 PvP 状态。
public record TeamPacketS2C(int playerId, Team team, boolean pvp) implements IPacketS2C {
    public static final byte TEAM_MASK = 0b0001_1111;
    public static final byte PVP_MASK = 0b0100_0000;
    public static final Type<TeamPacketS2C> TYPE = Confluence.createType("team");
    public static final StreamCodec<FriendlyByteBuf, TeamPacketS2C> STREAM_CODEC = new StreamCodec<>() {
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
    public Type<TeamPacketS2C> type() {
        return TYPE;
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
        PacketDistributor.sendToPlayer(sendTo, makePacket(target));
    }

    public static void broadcast(ServerPlayer player) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, makePacket(player));
    }

    private static TeamPacketS2C makePacket(Player player) {
        PlayerSpecialData data = PlayerSpecialData.of(player);
        return new TeamPacketS2C(player.getId(), data.getTeam(), data.isPvP());
    }
}
