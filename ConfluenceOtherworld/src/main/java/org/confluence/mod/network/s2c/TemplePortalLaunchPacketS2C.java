package org.confluence.mod.network.s2c;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.confluence.lib.network.IPacketS2C;
import org.confluence.mod.Confluence;
import org.confluence.mod.client.renderer.TemplePortalTransition;

/** 初速度必须等目标地形就绪再释放，不能在跨维度加载期间提前消耗。 */
public record TemplePortalLaunchPacketS2C(Vec3 position, Vec3 velocity) implements IPacketS2C {
    public static final Type<TemplePortalLaunchPacketS2C> TYPE = Confluence.createType("temple_portal_launch");
    public static final StreamCodec<ByteBuf, TemplePortalLaunchPacketS2C> STREAM_CODEC = StreamCodec.of(
            (buffer, packet) -> {
                buffer.writeDouble(packet.position.x).writeDouble(packet.position.y).writeDouble(packet.position.z);
                buffer.writeDouble(packet.velocity.x).writeDouble(packet.velocity.y).writeDouble(packet.velocity.z);
            }, buffer -> new TemplePortalLaunchPacketS2C(
                    new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble()),
                    new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble())));

    @Override
    public Type<TemplePortalLaunchPacketS2C> type() { return TYPE; }

    @Override
    public void work(Player player) { TemplePortalTransition.queueLaunch(player, position, velocity); }
}
