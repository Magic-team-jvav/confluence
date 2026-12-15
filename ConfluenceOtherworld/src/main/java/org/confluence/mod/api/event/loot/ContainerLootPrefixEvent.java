package org.confluence.mod.api.event.loot;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraftforge.eventbus.api.Event;

/// 战利品表向容器写入可生成词条的物品前触发。仅控制本次词条生成，不改变战利品表的抽取结果。
public final class ContainerLootPrefixEvent extends Event {
    private final LootParams params;
    private final ItemStack stack;
    private Mode mode;

    public ContainerLootPrefixEvent(LootParams params, ItemStack stack, Mode mode) {
        this.params = params;
        this.stack = stack;
        this.mode = mode;
    }

    public LootParams getParams() {
        return params;
    }

    public ItemStack getStack() {
        return stack;
    }

    public Mode getMode() {
        return mode;
    }

    /// 选择本次写入容器时使用的词条生成方式。
    public void setMode(Mode mode) {
        this.mode = mode;
    }

    /// DEFAULT 按普通概率生成，BEST 选择价值最高的词条，SKIP 保留物品当前状态，CELEBRATION 使用十周年宝箱词缀池。
    public enum Mode {
        DEFAULT,
        BEST,
        SKIP,
        CELEBRATION
    }
}
