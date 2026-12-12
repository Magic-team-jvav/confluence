package org.confluence.mod.api.event.item;

import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.Event;
import org.confluence.mod.common.component.prefix.ModPrefix;
import org.confluence.mod.common.component.prefix.PrefixType;

import java.util.List;

/**
 * 抽取词条、显示重铸选项和校验指令时都会查询。候选列表仅对本次查询有效，应在两端使用相同的筛选规则。
 */
public final class PrefixPoolEvent extends Event {
    private final ItemStack stack;
    private final PrefixType type;
    private final List<ModPrefix> prefixes;

    public PrefixPoolEvent(ItemStack stack, PrefixType type, List<ModPrefix> prefixes) {
        this.stack = stack;
        this.type = type;
        this.prefixes = prefixes;
    }

    public ItemStack getStack() {
        return stack;
    }

    public PrefixType getType() {
        return type;
    }

    public List<ModPrefix> getPrefixes() {
        return prefixes;
    }
}
