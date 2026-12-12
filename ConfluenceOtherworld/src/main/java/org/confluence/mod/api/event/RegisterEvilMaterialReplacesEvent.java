package org.confluence.mod.api.event;

import com.google.common.collect.BiMap;
import com.google.common.collect.HashBiMap;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 在模组事件总线上注册腐化材料与猩红材料之间的对应关系。
 */
public class RegisterEvilMaterialReplacesEvent extends Event implements IModBusEvent {
    private static final BiMap<Item, Item> corrupt2crimson = HashBiMap.create();

    /** 按腐化材料查找猩红材料，无对应项时返回 {@code null}。 */
    public static @Nullable Item fromCorrupt(Item corruptItem) {
        return corrupt2crimson.inverse().get(corruptItem);
    }

    /** 按猩红材料查找腐化材料，无对应项时返回 {@code null}。 */
    public static @Nullable Item fromCrimson(Item crimsonItem) {
        return corrupt2crimson.get(crimsonItem);
    }

    public static @Nullable Item getPossible(Item source, boolean corrupt, boolean crimson) {
        if (corrupt) return fromCorrupt(source);
        if (crimson) return fromCrimson(source);
        return null;
    }

    /** 配方同时包含两种邪恶材料时，应在微光分解配方中直接指定产物。 */
    public static List<ItemStack> replaceTargets(List<ItemStack> original, boolean corrupt, boolean crimson) {
        Set<Item> all = original.stream().map(ItemStack::getItem).collect(Collectors.toSet());
        List<ItemStack> targets = new ArrayList<>(original.size());
        for (ItemStack stack : original) {
            Item target = getPossible(stack.getItem(), corrupt, crimson);
            if (target != null && all.contains(target)) {
                targets.add(stack.transmuteCopy(target));
            } else {
                targets.add(stack);
            }
        }
        return targets;
    }

    /** 登记一对可互相替换的腐化材料和猩红材料。 */
    public void register(ItemLike corruptItem, ItemLike crimsonItem) {
        corrupt2crimson.put(corruptItem.asItem(), crimsonItem.asItem());
    }
}
