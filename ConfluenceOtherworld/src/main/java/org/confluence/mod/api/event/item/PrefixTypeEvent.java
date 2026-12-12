package org.confluence.mod.api.event.item;

import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.Event;
import org.confluence.mod.common.component.prefix.PrefixType;

/**
 * 根据物品标签确定词条类型后触发。空物品和禁止附加词条的物品不会触发。
 * 客户端和服务端都可能多次查询，应使用相同规则。监听时请直接读取 {@link #getType()}，避免递归查询。
 */
public final class PrefixTypeEvent extends Event {
    private final ItemStack stack;
    private PrefixType type;

    public PrefixTypeEvent(ItemStack stack, PrefixType type) {
        this.stack = stack;
        this.type = type;
    }

    /**
     * 返回正在查询的物品，仅供读取。
     */
    public ItemStack getStack() {
        return stack;
    }

    /**
     * 返回当前类型。未匹配任何标签时初值为 {@link PrefixType#UNKNOWN}。
     */
    public PrefixType getType() {
        return type;
    }

    /**
     * @param type 用于选择词条池的类型。设为 {@link PrefixType#UNKNOWN} 可禁止重铸。
     */
    public void setType(PrefixType type) {
        this.type = type;
    }
}
