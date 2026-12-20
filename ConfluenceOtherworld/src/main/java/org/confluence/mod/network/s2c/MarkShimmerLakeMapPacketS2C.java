package org.confluence.mod.network.s2c;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import org.confluence.mod.Confluence;
import org.confluence.mod.client.handler.ClientPacketHandler;
import org.mesdag.portlib.diff.Diff;
import org.mesdag.portlib.network.IPortPacket;
import org.mesdag.portlib.network.codec.PortStreamCodec;

@Diff
public record MarkShimmerLakeMapPacketS2C(int[] ids) implements IPortPacket.S2C {
    public static final ResourceLocation ID = Confluence.asResource("mark_shimmer_lake_map");
    public static final PortStreamCodec<FriendlyByteBuf, MarkShimmerLakeMapPacketS2C> STREAM_CODEC = PortStreamCodec.ofMember(
            (packet, buffer) -> buffer.writeVarIntArray(packet.ids),
            buffer -> new MarkShimmerLakeMapPacketS2C(buffer.readVarIntArray())
    );

    @Override
    public void work(Player player) {}

    @Override
    public void handle(Context context) {
        context.enqueueWork(() -> ClientPacketHandler.handleShimmerLakeMap(ids));
    }

    @Override
    public ResourceLocation identifier() {
        return ID;
    }
}
