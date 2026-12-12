package org.confluence.mod.network.c2s;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.entity.player.Player;
import org.confluence.mod.Confluence;
import org.confluence.mod.api.event.player.TeamSettingsChangeEvent;
import org.confluence.mod.common.attachment.PlayerSpecialData;
import org.confluence.mod.common.data.Team;
import org.confluence.mod.network.s2c.TeamPacketS2C;
import org.mesdag.portlib.event.PortEventHandler;
import org.mesdag.portlib.network.IPortPacket;
import org.mesdag.portlib.network.PortPacketDistributor;
import org.mesdag.portlib.network.codec.PortByteBufCodecs;
import org.mesdag.portlib.network.codec.PortStreamCodec;

/// 请求修改发送者自己的队伍和 PvP 设置。
public record TeamSettingsPacketC2S(Team team, boolean pvp) implements IPortPacket.C2S {
    public static final ResourceLocation ID = Confluence.asResource("team_settings");
    public static final PortStreamCodec<FriendlyByteBuf, TeamSettingsPacketC2S> STREAM_CODEC = PortStreamCodec.composite(
            Team.STREAM_CODEC, TeamSettingsPacketC2S::team,
            PortByteBufCodecs.BOOL, TeamSettingsPacketC2S::pvp,
            TeamSettingsPacketC2S::new
    );

    @Override
    public ResourceLocation identifier() {
        return ID;
    }

    @Override
    public void work(ServerPlayer player) {
        PlayerSpecialData data = PlayerSpecialData.of(player);
        if (data.getTeam() == team && data.isPvP() == pvp) return;
        var event = new TeamSettingsChangeEvent(player, data.getTeam(), team, data.isPvP(), pvp);
        if (PortEventHandler.postEventWithReturn(event).isCanceled()) {
            TeamPacketS2C.sendToClient(player, player);
            return;
        }
        PlayerList playerList = player.server.getPlayerList();
        int textColor = team.getColor().getTextColor();
        if (data.getTeam() != team) {
            if (team == Team.WHITE) {
                playerList.broadcastSystemMessage(Component.translatable(
                        "message.confluence.leave_team", player.getName()
                ).withColor(textColor), false);
            } else {
                playerList.broadcastSystemMessage(Component.translatable(
                        "message.confluence.join_team", player.getName(), team.getLowerCaseName()
                ).withColor(textColor), false);
            }
            data.setTeam(team);
        }
        if (data.isPvP() != pvp) {
            playerList.broadcastSystemMessage(Component.translatable(
                    pvp ? "message.confluence.enable_pvp" : "message.confluence.disable_pvp", player.getName()
            ).withColor(textColor), false);
            data.setPvP(pvp);
        }
        TeamPacketS2C.broadcast(player);
    }

    public static void sendToServer(Player player) {
        PlayerSpecialData data = PlayerSpecialData.of(player);
        PortPacketDistributor.sendToServer(new TeamSettingsPacketC2S(data.getTeam(), data.isPvP()));
    }
}
