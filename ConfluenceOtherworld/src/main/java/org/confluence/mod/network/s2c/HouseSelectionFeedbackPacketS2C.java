package org.confluence.mod.network.s2c;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;
import org.confluence.lib.network.IPacketS2C;
import org.confluence.mod.Confluence;
import org.confluence.mod.client.gui.container.HouseSelectionScreen;

public record HouseSelectionFeedbackPacketS2C(Component message) implements IPacketS2C {
    public static final Type<HouseSelectionFeedbackPacketS2C> TYPE = Confluence.createType("house_selection_feedback");
    public static final StreamCodec<RegistryFriendlyByteBuf, HouseSelectionFeedbackPacketS2C> STREAM_CODEC = ComponentSerialization.STREAM_CODEC.map(HouseSelectionFeedbackPacketS2C::new, HouseSelectionFeedbackPacketS2C::message);

    @Override
    public Type<HouseSelectionFeedbackPacketS2C> type() {
        return TYPE;
    }

    @Override
    public void work(Player player) {
        HouseSelectionScreen.showFeedback(message);
    }

    public static void sendToClient(ServerPlayer serverPlayer, Component message) {
        PacketDistributor.sendToPlayer(serverPlayer, new HouseSelectionFeedbackPacketS2C(message));
    }
}
