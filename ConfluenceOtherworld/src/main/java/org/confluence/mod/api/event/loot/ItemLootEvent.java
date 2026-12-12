package org.confluence.mod.api.event.loot;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerEvent;

import java.util.List;

/**
 * 服务端打开宝匣或宝藏袋时，在发放前触发。批量开启时每份物品分别抽取，清空奖励列表仍会按原规则消耗物品。
 */
public final class ItemLootEvent extends PlayerEvent {
    private final ItemStack source;
    private final ResourceLocation table;
    private final List<ItemStack> rewards;

    public ItemLootEvent(Player player, ItemStack source, ResourceLocation table, List<ItemStack> rewards) {
        super(player);
        this.source = source;
        this.table = table;
        this.rewards = rewards;
    }

    public ItemStack getSource() {
        return source;
    }

    public ResourceLocation getTable() {
        return table;
    }

    public List<ItemStack> getRewards() {
        return rewards;
    }
}
