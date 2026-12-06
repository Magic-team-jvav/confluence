package org.confluence.mod.network.s2c;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.confluence.mod.Confluence;
import org.confluence.mod.client.gui.container.HouseSelectionScreen;
import org.mesdag.portlib.network.IPortPacket;
import org.mesdag.portlib.network.PortPacketDistributor;
import org.mesdag.portlib.network.PortRegistryFriendlyByteBuf;
import org.mesdag.portlib.network.chat.PortComponentSerialization;
import org.mesdag.portlib.network.codec.PortStreamCodec;

public record HouseSelectionFeedbackPacketS2C(Component message) implements IPortPacket.S2C {
    public static final ResourceLocation ID = Confluence.asResource("house_selection_feedback");
    public static final PortStreamCodec<PortRegistryFriendlyByteBuf, HouseSelectionFeedbackPacketS2C> STREAM_CODEC = PortComponentSerialization.STREAM_CODEC.map(HouseSelectionFeedbackPacketS2C::new, HouseSelectionFeedbackPacketS2C::message);

    @Override
    public ResourceLocation identifier() {
        return ID;
    }

    @Override
    public void work(Player player) {
        HouseSelectionScreen.showFeedback(message);
    }

    public static void sendToClient(ServerPlayer serverPlayer, Component message) {
        PortPacketDistributor.sendToPlayer(serverPlayer, new HouseSelectionFeedbackPacketS2C(message));
    }
}
