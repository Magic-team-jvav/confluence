package org.confluence.mod.network.s2c;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;
import org.confluence.lib.network.IPacketS2C;
import org.confluence.mod.Confluence;
import org.confluence.mod.client.effect.EnvironmentDebugRenderer;
import org.confluence.mod.common.command.EnvironmentDebug;

/// 仅发送给命令执行者。先移动或重置网格，再应用索引与环境位集组成的增量对。
public record EnvironmentDebugPacketS2C(
        ResourceLocation dimension, BlockPos origin, int selected, boolean reset, int[] changes
) implements IPacketS2C {
    public static final Type<EnvironmentDebugPacketS2C> TYPE = Confluence.createType("environment_debug");
    public static final StreamCodec<FriendlyByteBuf, EnvironmentDebugPacketS2C> STREAM_CODEC = StreamCodec.ofMember(
            EnvironmentDebugPacketS2C::write, EnvironmentDebugPacketS2C::read
    );

    @Override
    public Type<EnvironmentDebugPacketS2C> type() {
        return TYPE;
    }

    @Override
    public void work(Player player) {
        EnvironmentDebugRenderer.accept(this, player);
    }

    public void send(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, this);
    }

    private void write(FriendlyByteBuf buffer) {
        buffer.writeResourceLocation(dimension);
        buffer.writeBlockPos(origin);
        buffer.writeVarInt(selected);
        buffer.writeBoolean(reset);
        buffer.writeVarIntArray(changes);
    }

    private static EnvironmentDebugPacketS2C read(FriendlyByteBuf buffer) {
        return new EnvironmentDebugPacketS2C(
                buffer.readResourceLocation(), buffer.readBlockPos(), buffer.readVarInt(),
                buffer.readBoolean(), buffer.readVarIntArray(EnvironmentDebug.MAX_CHANGES)
        );
    }
}
