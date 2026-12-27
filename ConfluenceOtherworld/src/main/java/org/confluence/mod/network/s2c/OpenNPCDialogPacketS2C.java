package org.confluence.mod.network.s2c;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.player.Player;
import org.confluence.lib.network.IPacketS2C;
import org.confluence.mod.Confluence;
import org.confluence.mod.client.gui.npc.NPCDialogScreen;
import org.confluence.mod.common.entity.npc.mood.NPCMood;

/// 发送开场白需要的服务端状态。首次获救的判定取自本次交互前后。
public record OpenNPCDialogPacketS2C(
        int entityId, boolean canTrade, boolean rescued, boolean homeless, int deaths, NPCMood mood
) implements IPacketS2C {
    public static final Type<OpenNPCDialogPacketS2C> TYPE = Confluence.createType("open_npc_dialog");
    public static final StreamCodec<RegistryFriendlyByteBuf, OpenNPCDialogPacketS2C> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, OpenNPCDialogPacketS2C::entityId,
            ByteBufCodecs.BOOL, OpenNPCDialogPacketS2C::canTrade,
            ByteBufCodecs.BOOL, OpenNPCDialogPacketS2C::rescued,
            ByteBufCodecs.BOOL, OpenNPCDialogPacketS2C::homeless,
            ByteBufCodecs.VAR_INT, OpenNPCDialogPacketS2C::deaths,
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
    public Type<OpenNPCDialogPacketS2C> type() {
        return TYPE;
    }
}
