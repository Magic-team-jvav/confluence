package org.confluence.mod.api.event.npc;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import org.confluence.mod.common.entity.npc.BaseNPC;
import org.confluence.mod.common.entity.npc.trade.NPCTradeOffer;

import java.util.ArrayList;
import java.util.List;

/**
 * 服务端在 NPC 选出商品后、检查交易条件前触发。
 * 打开对话和进入商店都会查询商品，查询时不应扣款或发放物品。
 */
public final class NPCTradeOffersEvent extends PlayerEvent {
    private final BaseNPC npc;
    private final List<NPCTradeOffer> offers;

    public NPCTradeOffersEvent(ServerPlayer player, BaseNPC npc, List<NPCTradeOffer> offers) {
        super(player);
        this.npc = npc;
        this.offers = new ArrayList<>(offers);
    }

    public BaseNPC getNpc() {
        return npc;
    }

    /**
     * @return 本次查询的可修改商品列表，新增商品同样需要通过交易条件检查
     */
    public List<NPCTradeOffer> getOffers() {
        return offers;
    }
}
