package org.confluence.mod.common.item.common;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import org.confluence.mod.common.data.saved.ConfluenceData;

public final class SparklingExplorerMap {
    public static final String DISPLAY_NAME = "filled_map.shimmer_lake";
    private static final String TAG = "confluence:sparkling_explorer_map";

    private SparklingExplorerMap() {}

    public static void mark(ItemStack stack, ServerLevel level) {
        stack.getOrCreateTag().putBoolean(TAG, true);
        Integer mapId = MapItem.getMapId(stack);
        if (mapId != null) {
            ConfluenceData.get(level).markShimmerLakeMapId(mapId);
        }
    }

    public static boolean isSparklingExplorerMap(ItemStack stack) {
        return stack.is(Items.FILLED_MAP) && stack.hasTag() && stack.getTag().getBoolean(TAG);
    }
}
