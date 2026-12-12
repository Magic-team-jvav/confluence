package org.confluence.mod.api.event.fishing;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import java.util.List;

/**
 * 服务端接受任务鱼后、发奖前触发。奖励列表可修改，清空列表仍计入完成次数。
 */
public final class AnglerQuestRewardEvent extends PlayerEvent {
    private final Item questFish;
    private final int completedCount;
    private final List<ItemStack> rewards;

    public AnglerQuestRewardEvent(ServerPlayer player, Item questFish, int completedCount, List<ItemStack> rewards) {
        super(player);
        this.questFish = questFish;
        this.completedCount = completedCount;
        this.rewards = rewards;
    }

    public Item getQuestFish() {
        return questFish;
    }

    public int getCompletedCount() {
        return completedCount;
    }

    public List<ItemStack> getRewards() {
        return rewards;
    }
}
