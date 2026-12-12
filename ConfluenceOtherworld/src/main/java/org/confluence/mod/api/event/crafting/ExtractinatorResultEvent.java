package org.confluence.mod.api.event.crafting;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import java.util.List;

/**
 * 服务端完成提炼抽取后、生成掉落物前触发。可修改产物列表，清空列表仍会消耗一份原料。
 */
public final class ExtractinatorResultEvent extends PlayerEvent {
    private final BlockPos pos;
    private final ItemStack input;
    private final List<ItemStack> results;

    public ExtractinatorResultEvent(Player player, BlockPos pos, ItemStack input, List<ItemStack> results) {
        super(player);
        this.pos = pos;
        this.input = input;
        this.results = results;
    }

    public BlockPos getPos() {
        return pos;
    }

    public ItemStack getInput() {
        return input;
    }

    public List<ItemStack> getResults() {
        return results;
    }
}
