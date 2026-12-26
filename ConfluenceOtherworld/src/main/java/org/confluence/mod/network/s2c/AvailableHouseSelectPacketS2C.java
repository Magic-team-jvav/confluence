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
import java.util.function.Supplier;

public record AvailableHouseSelectPacketS2C(boolean[] available,
                                            List<RoomMarker> rooms) implements IPacketS2C {
    /// 0 是房屋查询。其余按选房图集排列，末尾依次追加城镇史莱姆。
    private static final List<Supplier<? extends EntityType<?>>> RESIDENTS = List.of(
            NpcEntities.GUIDE, NpcEntities.MERCHANT, NpcEntities.NURSE, NpcEntities.DEMOLITIONIST,
            NpcEntities.DRYAD, NpcEntities.ARMS_DEALER, NpcEntities.CLOTHIER, NpcEntities.MECHANIC,
            NpcEntities.GOBLIN_TINKERER, NpcEntities.WIZARD, NpcEntities.DYE_TRADER, NpcEntities.TRUFFLE,
            NpcEntities.STEAMPUNKER, NpcEntities.PARTY_GIRL, NpcEntities.CYBORG, NpcEntities.PAINTER,
            NpcEntities.WITCH_DOCTOR, NpcEntities.PIRATE, NpcEntities.STYLIST, NpcEntities.SANTA_CLAUS,
            NpcEntities.ANGLER, NpcEntities.TAX_COLLECTOR, NpcEntities.LIAISON, NpcEntities.ZOOLOGIST,
            NpcEntities.GOLFER
    );
    public static final Type<AvailableHouseSelectPacketS2C> TYPE = Confluence.createType("available_house_select");
    public static final int PET_OFFSET = 1 + RESIDENTS.size();
    public static final int SIZE = PET_OFFSET + NpcEntities.TOWN_SLIMES.size();
    public static final StreamCodec<ByteBuf, AvailableHouseSelectPacketS2C> STREAM_CODEC = StreamCodec.ofMember(AvailableHouseSelectPacketS2C::write, AvailableHouseSelectPacketS2C::read);

    public record RoomMarker(int slot, BlockPos center, BlockPos min, BlockPos max) {
        public boolean contains(BlockPos pos) {
            return pos.getX() >= min.getX() && pos.getX() <= max.getX()
                    && pos.getY() >= min.getY() && pos.getY() <= max.getY()
                    && pos.getZ() >= min.getZ() && pos.getZ() <= max.getZ();
        }
    }

    private void write(ByteBuf buffer) {
        LibStreamCodecUtils.booleanArray(SIZE).encode(buffer, available);
        buffer.writeInt(rooms.size());
        for (RoomMarker marker : rooms) {
            buffer.writeByte(marker.slot());
            buffer.writeLong(marker.center().asLong());
            buffer.writeLong(marker.min().asLong());
            buffer.writeLong(marker.max().asLong());
        }
    }

    private static AvailableHouseSelectPacketS2C read(ByteBuf buffer) {
        boolean[] available = LibStreamCodecUtils.booleanArray(SIZE).decode(buffer);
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

    public static EntityType<?> getType(int slot) {
        if (slot == 0) return EntityType.PLAYER;
        if (slot < PET_OFFSET) return RESIDENTS.get(slot - 1).get();
        return NpcEntities.TOWN_SLIMES.get(slot - PET_OFFSET).get();
    }

    public static CustomPacketPayload collectPacket(ServerPlayer player) {
        NPCSpawner.Region region = new NPCSpawner.Region(player.chunkPosition());
        var candidates = NPCSpawner.INSTANCE.getHousingCandidates(player);
        boolean[] values = new boolean[SIZE];
        values[0] = true;
        for (int i = 1; i < SIZE; i++) {
            values[i] = candidates.containsKey(getType(i));
        }
        List<RoomMarker> rooms = new ArrayList<>();
        HouseHandler.INSTANCE.getOrCreateHouses(player.level().dimension(), region).forEach((uuid, house) -> {
            if (!house.isValid()) return;
            EntityType<?> type = NPCSpawner.INSTANCE.getResidentType(uuid);
            if (type == null && player.serverLevel().getEntity(uuid) instanceof BaseNPC npc)
                type = npc.getType();
            if (type == null) return;
            for (int slot = 1; slot < SIZE; slot++) {
                if (values[slot] && matchesSelection(slot, type)) {
                    rooms.add(new RoomMarker(slot, house.center(), house.min(), house.max()));
                    break;
                }
            }
        });
        return new AvailableHouseSelectPacketS2C(values, rooms);
    }

    /// 判断实体类型是否属于指定住房槽位。
    public static boolean matchesSelection(int selected, EntityType<?> type) {
        return selected >= 0 && selected < SIZE
                && NpcEntities.isSameProfession(type, getType(selected));
    }
}
