package org.confluence.mod.network.c2s;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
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

        if (selected == 0) { // 检测模式
            if (isEmptyHouse) { // 如果是空房子，输出消息
                HouseSelectionFeedbackPacketS2C.sendToClient(player, result.message());
            } else if (player.serverLevel().getEntity(house.uuid().get()) instanceof BaseNPC npc) { // 如果不是空房子，获取所有者并告知已被占领
                HouseSelectionFeedbackPacketS2C.sendToClient(player, Component.translatable("message.confluence.house_select.feedback.occupied", npc.getType().getDescription()));
            } else {
                HouseHandler.INSTANCE.removeHouse(dimension, house.uuid().get());
                HouseSelectionFeedbackPacketS2C.sendToClient(player, result.message());
            }
        } else if (!result.isValid()) { // 添加、删除房屋模式，但房屋检测失败
            HouseSelectionFeedbackPacketS2C.sendToClient(player, result.message());
        } else { // 添加、删除房屋模式
            if (isEmptyHouse) { // 如果是空房子就为该类型的npc添加房屋
                getNpc(player, selected, region, npc -> {
                    House candidate = result.make(npc.getUUID());
                    if (!npc.canLiveAt(candidate.center())) {
                        HouseSelectionFeedbackPacketS2C.sendToClient(player, Component.translatable("message.confluence.house_select.feedback.truffle_requires_surface_mushroom"));
                        return;
                    }
                    npc.setHouse(candidate);
                    if (!npc.getHouse().isValid()) return;
                    HouseHandler.INSTANCE.setHouse(npc, npc.getHouse());
                    PortPacketDistributor.sendToPlayer(player, AvailableHouseSelectPacketS2C.collectPacket(player));
                    HouseSelectionFeedbackPacketS2C.sendToClient(player, Component.translatable("message.confluence.house_select.feedback.assigned"));
                });
            } else if (player.serverLevel().getEntity(house.uuid().get()) instanceof BaseNPC npc) { // 不是空房子，可以通过uuid获取到所有者
                if (AvailableHouseSelectPacketS2C.matchesSelection(selected, npc.getType())) { // 是该NPC的房屋时删除房屋
                    HouseHandler.INSTANCE.removeHouse(dimension, npc.getUUID());
                    npc.setHouse(House.EMPTY);
                    PortPacketDistributor.sendToPlayer(player, AvailableHouseSelectPacketS2C.collectPacket(player));
                    HouseSelectionFeedbackPacketS2C.sendToClient(player, Component.translatable("message.confluence.house_select.feedback.removed"));
                } else { // 告知已被占领
                    HouseSelectionFeedbackPacketS2C.sendToClient(player, Component.translatable("message.confluence.house_select.feedback.occupied", npc.getType().getDescription()));
                }
            } else { // 获取不到房屋所有者
                HouseSelectionFeedbackPacketS2C.sendToClient(player, Component.translatable("message.confluence.house_select.feedback.npc_not_found"));
            }
        }
    }

    /// 获取在region内的特定type的npc
    private void getNpc(ServerPlayer player, int selected, NPCSpawner.Region region, Consumer<BaseNPC> ifSuccess) {
        int viewDistance = player.requestedViewDistance();
        player.serverLevel().getEntitiesOfClass(BaseNPC.class, new AABB(pos).inflate(viewDistance * 16)).stream()
                /// 待救实体尚未入住，不能让选房工具留下只存在于全局表中的房屋占用。
                .filter(npc -> npc.isAlive() && !npc.requiresRescue())
                .filter(npc -> AvailableHouseSelectPacketS2C.matchesSelection(selected, npc.getType()))
                .filter(npc -> region.equals(npc.getRegion()))
                .min(Comparator.comparingDouble(npc -> npc.distanceToSqr(player)))
                .ifPresentOrElse(ifSuccess, () -> HouseSelectionFeedbackPacketS2C.sendToClient(player, Component.translatable("message.confluence.house_select.feedback.npc_not_found")));
    }

    public static void sendToServer(int selected, BlockPos pos) {
        PortPacketDistributor.sendToServer(new HouseSelectPacketC2S(selected, pos));
    }
}
