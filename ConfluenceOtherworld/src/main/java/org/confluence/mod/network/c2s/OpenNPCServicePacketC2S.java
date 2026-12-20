package org.confluence.mod.network.c2s;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.entity.npc.BaseNPC;
import org.confluence.mod.common.entity.npc.NurseNPC;
import org.confluence.mod.common.gameevent.EliteRaidGameEvent;
import org.confluence.mod.common.init.entity.NpcEntities;
import org.mesdag.portlib.network.IPortPacket;
import org.mesdag.portlib.network.PortPacketDistributor;
import org.mesdag.portlib.network.PortRegistryFriendlyByteBuf;
import org.mesdag.portlib.network.codec.PortByteBufCodecs;
import org.mesdag.portlib.network.codec.PortStreamCodec;

/// 从已建立的 NPC 交互会话进入服务菜单，不接受客户端提供物品或授权信息。
public record OpenNPCServicePacketC2S(int entityId, byte service) implements IPortPacket.C2S {
    public static final byte TRADE = 0;
    public static final byte REFORGE = 1;
    public static final byte HEAL = 2;
    public static final byte START_RAID = 3;
    public static final byte PLACE_BANNER = 4;
    public static final ResourceLocation ID = Confluence.asResource("open_npc_service");
    public static final PortStreamCodec<PortRegistryFriendlyByteBuf, OpenNPCServicePacketC2S> STREAM_CODEC = PortStreamCodec.composite(
            PortByteBufCodecs.VAR_INT, OpenNPCServicePacketC2S::entityId,
            PortByteBufCodecs.BYTE, OpenNPCServicePacketC2S::service, OpenNPCServicePacketC2S::new);

    @Override
    public void work(ServerPlayer player) {
        if (!(player.level().getEntity(entityId) instanceof BaseNPC npc)) return;
        switch (service) {
            case START_RAID, PLACE_BANNER -> {
                if (npc.getType() != NpcEntities.LIAISON.get() || npc.getInteractingPlayer() != player || !npc.canStartInteraction(player))
                    return;
                if (service == PLACE_BANNER) EliteRaidGameEvent.INSTANCE.toggleBanner(player);
                else EliteRaidGameEvent.INSTANCE.request(player, npc.blockPosition());
            }
            case TRADE -> npc.openTradeMenu(player);
            case REFORGE -> npc.openReforgeMenu(player);
            case HEAL -> {
                if (npc instanceof NurseNPC nurse) nurse.healPlayer(player);
            }
        }
    }

    @Override
    public ResourceLocation identifier() {return ID;}

    public static void sendToServer(int entityId, byte service) {
        PortPacketDistributor.sendToServer(new OpenNPCServicePacketC2S(entityId, service));
    }
}
