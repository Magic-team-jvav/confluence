package org.confluence.mod.common.item.common;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class SparklingExplorerMap {
    private static final String TAG = "confluence:sparkling_explorer_map";

    private SparklingExplorerMap() {}

    public static void mark(ItemStack stack) {
        stack.getOrCreateTag().putBoolean(TAG, true);
    }

    public static boolean isSparklingExplorerMap(ItemStack stack) {
        return stack.is(Items.FILLED_MAP) && stack.hasTag() && stack.getTag().getBoolean(TAG);
    }
}
