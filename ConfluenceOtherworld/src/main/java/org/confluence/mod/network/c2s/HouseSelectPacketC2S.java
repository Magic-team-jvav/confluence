package org.confluence.mod.network.c2s;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import org.confluence.lib.util.DelayTaskHolder;
import org.confluence.lib.util.LibUtils;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.data.saved.HouseHandler;
import org.confluence.mod.common.data.spawner.HouseArrival;
import org.confluence.mod.common.data.spawner.NPCSpawner;
import org.confluence.mod.common.entity.npc.BaseNPC;
import org.confluence.mod.common.entity.npc.house.House;
import org.confluence.mod.common.entity.npc.house.HouseValidater;
import org.confluence.mod.common.init.entity.NpcEntities;
import org.confluence.mod.network.s2c.AvailableHouseSelectPacketS2C;
import org.confluence.mod.network.s2c.HouseSelectionFeedbackPacketS2C;
import org.jetbrains.annotations.Nullable;
import org.mesdag.portlib.attachment.IPortAttachmentHolder;
import org.mesdag.portlib.network.IPortPacket;
import org.mesdag.portlib.network.PortPacketDistributor;
import org.mesdag.portlib.network.codec.PortByteBufCodecs;
import org.mesdag.portlib.network.codec.PortStreamCodec;

import java.util.UUID;

/// 选房只调整已有居民的住所，不创建新居民。
public record HouseSelectPacketC2S(int selected, BlockPos pos) implements IPortPacket.C2S {
    public static final ResourceLocation ID = Confluence.asResource("house_select");
    public static final PortStreamCodec<FriendlyByteBuf, HouseSelectPacketC2S> STREAM_CODEC = PortStreamCodec.composite(
            PortByteBufCodecs.VAR_INT, HouseSelectPacketC2S::selected,
            PortByteBufCodecs.BLOCK_POS, HouseSelectPacketC2S::pos,
            HouseSelectPacketC2S::new
    );
    private static final ResourceLocation PENDING_SELECTION = Confluence.asResource("pending_house_selection");
    private static final int LOAD_TIMEOUT = 100;
    private static final TicketType<UUID> RESIDENT_TICKET = TicketType.create("confluence:house_selection", UUID::compareTo, LOAD_TIMEOUT);

    @Override
    public ResourceLocation identifier() {
        return ID;
    }

    @Override
    public void work(ServerPlayer player) {
        select(player, null, false);
    }

    public static void sendToServer(int selected, BlockPos pos) {
        PortPacketDistributor.sendToServer(new HouseSelectPacketC2S(selected, pos));
    }

    /// 等待居民区块加载后重新核查距离、房主和居民身份，避免把分配变成取消或改动另一名居民。
    private void select(ServerPlayer player, @Nullable UUID pending, boolean removing) {
        if (selected < 0 || selected >= AvailableHouseSelectPacketS2C.SIZE) return;
        if (!LibUtils.hasChunkAt(player.serverLevel(), pos)) return;
        // 房屋工具只允许操作玩家附近的已加载区域，不能借坐标包跨区修改远处存档。
        double maxDistance = Math.max(64.0, player.blockInteractionRange());
        if (player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > maxDistance * maxDistance)
            return;

        ServerLevel level = player.serverLevel();
        HouseValidater.Result result = HouseValidater.scan(level, pos);
        if (selected == 0 || !result.isValid()) {
            HouseSelectionFeedbackPacketS2C.sendToClient(player, result.message());
            return;
        }
        NPCSpawner spawner = NPCSpawner.INSTANCE;
        UUID ownerId = occupant(level, selected >= AvailableHouseSelectPacketS2C.PET_OFFSET);
        EntityType<?> owner = ownerId == null ? null : spawner.getResidentType(ownerId);
        if (owner != null && !AvailableHouseSelectPacketS2C.matchesSelection(selected, owner)) {
            feedback(player, "occupied", owner.getDescription());
            return;
        }
        UUID id = ownerId == null ? spawner.getHousingCandidates(player).get(AvailableHouseSelectPacketS2C.getType(selected)) : ownerId;
        if (pending != null && (!pending.equals(id) || removing != (ownerId != null))) {
            refresh(player);
            return;
        }
        if (id == null) {
            refresh(player);
            feedback(player, "npc_not_found");
            return;
        }
        if (!(level.getEntity(id) instanceof BaseNPC npc)) {
            loadResident(player, id, ownerId != null);
            return;
        }
        if (
                !npc.isAlive()
                        || !npc.canHaveHouse()
                        || !npc.getRegion().isOnRegion(player.chunkPosition())
                        || !AvailableHouseSelectPacketS2C.matchesSelection(selected, npc.getType())
        ) {
            refresh(player);
            feedback(player, "npc_not_found");
            return;
        }
        if (ownerId != null) {
            npc.setHouse(House.EMPTY);
        } else {
            House candidate = result.make(id);
            if (!npc.canLiveAt(candidate.center())) {
                feedback(player, "truffle_requires_surface_mushroom");
                return;
            }
            boolean distant = !npc.isLeashed() && npc.blockPosition().distSqr(candidate.center()) > 32 * 32;
            BlockPos arrival = distant ? HouseArrival.findHouseSpawnLocation(level, candidate, npc).orElse(null) : null;
            if (distant && arrival == null) {
                HouseSelectionFeedbackPacketS2C.sendToClient(player, HouseValidater.ResultType.TOO_SMALL.getTranslatedName());
                return;
            }
            npc.setHouse(candidate);
            if (!candidate.equals(npc.getHouse())) {
                refresh(player);
                return;
            }
            if (arrival != null) npc.relocateTo(arrival);
        }
        refresh(player);
        feedback(player, ownerId == null ? "assigned" : "removed");
    }

    /// 每次只操作选中类别的住户，另一类住户的房屋记录不变。
    private @Nullable UUID occupant(ServerLevel level, boolean townPet) {
        House house = HouseHandler.INSTANCE.findHouseAt(level.dimension(), pos, townPet);
        if (house == null || house.uuid().isEmpty()) return null;
        UUID id = house.uuid().get();
        NPCSpawner spawner = NPCSpawner.INSTANCE;
        if (spawner.getResidentType(id) == null && level.getEntity(id) instanceof BaseNPC npc) {
            spawner.trackNPC(npc);
        }
        EntityType<?> type = spawner.getResidentType(id);
        if (type != null && !NpcEntities.isVisitor(type)) return id;
        HouseHandler.INSTANCE.removeHouse(level.dimension(), id);
        return null;
    }

    /// 只短暂加载服务端登记的原实体所在区块，客户端不能指定加载坐标或创建新 NPC。
    private void loadResident(ServerPlayer player, UUID id, boolean removing) {
        ServerLevel level = player.serverLevel();
        var location = NPCSpawner.INSTANCE.getResidentLocation(id);
        if (location == null || location.dimension() != level.dimension()) {
            refresh(player);
            feedback(player, "npc_not_found");
            return;
        }
        var tasks = DelayTaskHolder.of((IPortAttachmentHolder) player);
        if (tasks.containsTask(PENDING_SELECTION)) return;
        ChunkPos chunk = new ChunkPos(location.pos());
        level.getChunkSource().addRegionTicket(RESIDENT_TICKET, chunk, 2, id);
        tasks.addTask(PENDING_SELECTION, DelayTaskHolder.createTaskBilder().repeatCount(0).resultRun((tick, max, task) -> {
            boolean loaded = level.getEntity(id) != null;
            if (!loaded && tick < LOAD_TIMEOUT && player.serverLevel() == level) return tick;
            tasks.removeTask(PENDING_SELECTION);
            level.getChunkSource().removeRegionTicket(RESIDENT_TICKET, chunk, 2, id);
            if (player.serverLevel() == level) {
                if (loaded) select(player, id, removing);
                else refresh(player);
            }
            return tick;
        }).build());
    }

    private static void refresh(ServerPlayer player) {
        PortPacketDistributor.sendToPlayer(player, AvailableHouseSelectPacketS2C.collectPacket(player));
    }

    private static void feedback(ServerPlayer player, String key, Object... args) {
        HouseSelectionFeedbackPacketS2C.sendToClient(player, Component.translatable("message.confluence.house_select.feedback." + key, args));
    }
}
