package org.confluence.mod.network.s2c;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import org.confluence.mod.Confluence;
import org.confluence.mod.client.gui.npc.NPCDialogScreen;
import org.confluence.mod.common.entity.npc.mood.NPCMood;
import org.mesdag.portlib.network.IPortPacket;
import org.mesdag.portlib.network.PortRegistryFriendlyByteBuf;
import org.mesdag.portlib.network.codec.PortByteBufCodecs;
import org.mesdag.portlib.network.codec.PortStreamCodec;

/// 发送开场白需要的服务端状态。首次获救的判定取自本次交互前后。
public record OpenNPCDialogPacketS2C(
        int entityId, boolean canTrade, boolean rescued, boolean homeless, int deaths, NPCMood mood
) implements IPortPacket.S2C {
    public static final ResourceLocation ID = Confluence.asResource("open_npc_dialog");
    public static final PortStreamCodec<PortRegistryFriendlyByteBuf, OpenNPCDialogPacketS2C> STREAM_CODEC = PortStreamCodec.composite(
            PortByteBufCodecs.VAR_INT, OpenNPCDialogPacketS2C::entityId,
            PortByteBufCodecs.BOOL, OpenNPCDialogPacketS2C::canTrade,
            PortByteBufCodecs.BOOL, OpenNPCDialogPacketS2C::rescued,
            PortByteBufCodecs.BOOL, OpenNPCDialogPacketS2C::homeless,
            PortByteBufCodecs.VAR_INT, OpenNPCDialogPacketS2C::deaths,
            NPCMood.STREAM_CODEC, OpenNPCDialogPacketS2C::mood,
            OpenNPCDialogPacketS2C::new
    );

    public OpenNPCDialogPacketS2C(int entityId) {
        this(entityId, false, false, false, 0, NPCMood.NONE);
    }

    @Override
    public void work(Player player) {
        NPCDialogScreen.open(entityId, canTrade, rescued, homeless, deaths, mood);
    }

    @Override
    public ResourceLocation identifier() {
        return ID;
    }
}
