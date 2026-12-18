package org.confluence.mod.common.item.common;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;

public final class SparklingExplorerMap {
    private static final String TAG = "sparkling_explorer_map";

    private SparklingExplorerMap() {}

    public static void mark(ItemStack stack) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putBoolean(TAG, true));
    }

    public static boolean isSparklingExplorerMap(ItemStack stack) {
        return stack.is(Items.FILLED_MAP) && stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).contains(TAG);
    }
}
