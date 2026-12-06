package org.confluence.mod.network.s2c;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import org.confluence.lib.network.IPacketS2C;
import org.confluence.lib.util.LibStreamCodecUtils;
import org.confluence.mod.Confluence;
import org.confluence.mod.client.gui.container.HouseSelectionScreen;
import org.confluence.mod.common.data.saved.HouseHandler;
import org.confluence.mod.common.data.spawner.NPCSpawner;
import org.confluence.mod.common.entity.npc.BaseNPC;
import org.confluence.mod.common.init.entity.NpcEntities;

import java.util.ArrayList;
import java.util.List;

public record AvailableHouseSelectPacketS2C(boolean[] available,
                                            List<RoomMarker> rooms) implements IPacketS2C {
    public static final Type<AvailableHouseSelectPacketS2C> TYPE = Confluence.createType("available_house_select");
    public static final int size = 25;
    public static final int traveling_merchant = 20;
    public static final int angler = 21;
    public static final StreamCodec<ByteBuf, AvailableHouseSelectPacketS2C> STREAM_CODEC = StreamCodec.ofMember(AvailableHouseSelectPacketS2C::write, AvailableHouseSelectPacketS2C::read);
    private static EntityType<?>[] TYPES;

    public record RoomMarker(int slot, BlockPos center, BlockPos min, BlockPos max) {
        public boolean contains(BlockPos pos) {
            return pos.getX() >= min.getX() && pos.getX() <= max.getX()
                    && pos.getY() >= min.getY() && pos.getY() <= max.getY()
                    && pos.getZ() >= min.getZ() && pos.getZ() <= max.getZ();
        }
    }

    private void write(ByteBuf buffer) {
        LibStreamCodecUtils.booleanArray(size).encode(buffer, available);
        buffer.writeInt(rooms.size());
        for (RoomMarker marker : rooms) {
            buffer.writeByte(marker.slot());
            buffer.writeLong(marker.center().asLong());
            buffer.writeLong(marker.min().asLong());
            buffer.writeLong(marker.max().asLong());
        }
    }

    private static AvailableHouseSelectPacketS2C read(ByteBuf buffer) {
        boolean[] available = LibStreamCodecUtils.booleanArray(size).decode(buffer);
        int count = buffer.readInt();
        if (count < 0 || count > buffer.readableBytes() / 25)
            throw new IllegalArgumentException("Invalid room count");
        List<RoomMarker> rooms = new ArrayList<>(count);
        for (int i = 0; i < count; i++)
            rooms.add(new RoomMarker(buffer.readUnsignedByte(), BlockPos.of(buffer.readLong()),
                    BlockPos.of(buffer.readLong()), BlockPos.of(buffer.readLong())));
        return new AvailableHouseSelectPacketS2C(available, rooms);
    }

    @Override
    public Type<AvailableHouseSelectPacketS2C> type() {
        return TYPE;
    }

    @Override
    public void work(Player player) {
        HouseSelectionScreen.handlePacket(available, rooms);
    }

    public static EntityType<?>[] getTypes() {
        if (TYPES == null) {
            TYPES = new EntityType[]{
                    EntityType.PLAYER,
                    NpcEntities.GUIDE.get(),
                    NpcEntities.MERCHANT.get(),
                    NpcEntities.NURSE.get(),
                    NpcEntities.DEMOLITIONIST.get(),
                    NpcEntities.DRYAD.get(),
                    NpcEntities.ARMS_DEALER.get(),
                    NpcEntities.CLOTHIER.get(),
                    NpcEntities.MECHANIC.get(),
                    NpcEntities.GOBLIN_TINKERER.get(),
                    NpcEntities.WIZARD.get(),
                    NpcEntities.DYE_TRADER.get(), // 染料商，头像取 npc_head 第二行第五个
                    NpcEntities.TRUFFLE.get(),
                    null,
                    NpcEntities.PARTY_GIRL.get(),
                    null,
                    NpcEntities.PAINTER.get(),
                    NpcEntities.WITCH_DOCTOR.get(),

                    null,
                    null,
                    NpcEntities.TRAVELING_MERCHANT.get(),
                    NpcEntities.ANGLER.get(),
                    null,
                    null,
                    NpcEntities.ZOOLOGIST.get()
            };
        }
        return TYPES;
    }

    public static CustomPacketPayload collectPacket(ServerPlayer player) {
        NPCSpawner.Region region = new NPCSpawner.Region(player.chunkPosition());
        boolean[] values = new boolean[size];
        for (int i = 0; i < size; i++) {
            EntityType<?> type = getTypes()[i];
            if (type == EntityType.PLAYER) {
                values[i] = true;
            } else if (type != null) {
                values[i] = NPCSpawner.INSTANCE.hasNPCAlive(region, type);
            }
        }
        List<RoomMarker> rooms = new ArrayList<>();
        HouseHandler.INSTANCE.getOrCreateHouses(player.level().dimension(), region).forEach((uuid, house) -> {
            if (!house.isValid()) return;
            EntityType<?> type = NPCSpawner.INSTANCE.getResidentType(uuid);
            if (type == null && player.serverLevel().getEntity(uuid) instanceof BaseNPC npc)
                type = npc.getType();
            if (type == null) return;
            for (int slot = 1; slot < size; slot++) {
                if (getTypes()[slot] != null && slot != traveling_merchant && matchesSelection(slot, type)) {
                    rooms.add(new RoomMarker(slot, house.center(), house.min(), house.max()));
                    break;
                }
            }
        });
        return new AvailableHouseSelectPacketS2C(values, rooms);
    }

    /// 判断实体类型是否属于指定住房槽位。
    public static boolean matchesSelection(int selected, EntityType<?> type) {
        return selected >= 0 && selected < getTypes().length
                && NpcEntities.isSameProfession(type, getTypes()[selected]);
    }
}
