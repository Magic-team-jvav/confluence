package org.confluence.mod.network.c2s;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.confluence.lib.util.LibUtils;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.data.saved.HouseHandler;
import org.confluence.mod.common.data.spawner.NPCSpawner;
import org.confluence.mod.common.entity.npc.BaseNPC;
import org.confluence.mod.common.entity.npc.house.House;
import org.confluence.mod.common.entity.npc.house.HouseValidater;
import org.confluence.mod.network.s2c.AvailableHouseSelectPacketS2C;
import org.confluence.mod.network.s2c.HouseSelectionFeedbackPacketS2C;
import org.mesdag.portlib.network.IPortPacket;
import org.mesdag.portlib.network.PortPacketDistributor;
import org.mesdag.portlib.network.codec.PortByteBufCodecs;
import org.mesdag.portlib.network.codec.PortStreamCodec;

import java.util.Comparator;
import java.util.function.Consumer;

/// 选房只调整已有居民的住所，不创建新居民。
public record HouseSelectPacketC2S(int selected, BlockPos pos) implements IPortPacket.C2S {
    public static final ResourceLocation ID = Confluence.asResource("house_select");
    public static final PortStreamCodec<FriendlyByteBuf, HouseSelectPacketC2S> STREAM_CODEC = PortStreamCodec.composite(
            PortByteBufCodecs.VAR_INT, HouseSelectPacketC2S::selected,
            PortByteBufCodecs.BLOCK_POS, HouseSelectPacketC2S::pos,
            HouseSelectPacketC2S::new
    );

    @Override
    public ResourceLocation identifier() {
        return ID;
    }

    @Override
    public void work(ServerPlayer player) {
        if (selected < 0 || selected >= AvailableHouseSelectPacketS2C.getTypes().length) return;
        if (!LibUtils.hasChunkAt(player.serverLevel(), pos)) return;
        // 房屋工具只允许操作玩家附近的已加载区域，不能借坐标包跨区修改远处存档。
        double maxDistance = Math.max(64.0, player.blockInteractionRange());
        if (player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > maxDistance * maxDistance)
            return;

        ResourceKey<Level> dimension = player.level().dimension();
        House house = HouseHandler.INSTANCE.findHouseAt(dimension, pos);
        boolean isEmptyHouse = house == null || house.uuid().isEmpty();
        HouseValidater.Result result = HouseValidater.scan(player.level(), pos);
        NPCSpawner.Region region = new NPCSpawner.Region(pos); // 房屋所处区域

        EntityType<?> owner = null;
        if (!isEmptyHouse) {
            var uuid = house.uuid().get();
            // 房主所在区块可能已卸载，先查存档中的居民记录。
            owner = NPCSpawner.INSTANCE.getResidentType(uuid);
            if (owner == null && player.serverLevel().getEntity(uuid) instanceof BaseNPC npc)
                owner = npc.getType();
            if (owner == null) {
                HouseHandler.INSTANCE.removeHouse(dimension, uuid);
                isEmptyHouse = true;
            }
        }
        if (selected == 0 || owner != null && !AvailableHouseSelectPacketS2C.matchesSelection(selected, owner)) {
            Component message = owner == null ? result.message() : Component.translatable(
                    "message.confluence.house_select.feedback.occupied", owner.getDescription()
            );
            HouseSelectionFeedbackPacketS2C.sendToClient(player, message);
        } else if (!result.isValid()) {
            HouseSelectionFeedbackPacketS2C.sendToClient(player, result.message());
        } else {
            if (isEmptyHouse) {
                getNpc(player, selected, region, npc -> {
                    House candidate = result.make(npc.getUUID());
                    if (!npc.canLiveAt(candidate.center())) {
                        HouseSelectionFeedbackPacketS2C.sendToClient(player, Component.translatable("message.confluence.house_select.feedback.truffle_requires_surface_mushroom"));
                        return;
                    }
                    npc.setHouse(candidate);
                    if (!npc.getHouse().equals(candidate)) {
                        HouseSelectionFeedbackPacketS2C.sendToClient(player, Component.translatable("message.confluence.house_select.feedback.npc_not_found"));
                        return;
                    }
                    PortPacketDistributor.sendToPlayer(player, AvailableHouseSelectPacketS2C.collectPacket(player));
                    HouseSelectionFeedbackPacketS2C.sendToClient(player, Component.translatable("message.confluence.house_select.feedback.assigned"));
                });
            } else if (player.serverLevel().getEntity(house.uuid().get()) instanceof BaseNPC npc) {
                npc.setHouse(House.EMPTY);
                PortPacketDistributor.sendToPlayer(player, AvailableHouseSelectPacketS2C.collectPacket(player));
                HouseSelectionFeedbackPacketS2C.sendToClient(player, Component.translatable("message.confluence.house_select.feedback.removed"));
            } else {
                HouseSelectionFeedbackPacketS2C.sendToClient(player, Component.translatable("message.confluence.house_select.feedback.npc_not_found"));
            }
        }
    }

    /// 旧存档可能有多名同职业居民，优先安置尚未入住的居民。
    private void getNpc(ServerPlayer player, int selected, NPCSpawner.Region region, Consumer<BaseNPC> ifSuccess) {
        player.serverLevel().getEntitiesOfClass(BaseNPC.class, new AABB(pos).inflate(player.requestedViewDistance() * 16)).stream()
                .filter(npc -> npc.isAlive() && !npc.requiresRescue())
                .filter(npc -> AvailableHouseSelectPacketS2C.matchesSelection(selected, npc.getType()))
                .filter(npc -> region.equals(npc.getRegion()))
                .min(Comparator.comparing((BaseNPC npc) -> npc.getHouse().isValid()).thenComparingDouble(npc -> npc.distanceToSqr(player)))
                .ifPresentOrElse(ifSuccess, () -> HouseSelectionFeedbackPacketS2C.sendToClient(player, Component.translatable("message.confluence.house_select.feedback.npc_not_found")));
    }

    public static void sendToServer(int selected, BlockPos pos) {
        PortPacketDistributor.sendToServer(new HouseSelectPacketC2S(selected, pos));
    }
}
