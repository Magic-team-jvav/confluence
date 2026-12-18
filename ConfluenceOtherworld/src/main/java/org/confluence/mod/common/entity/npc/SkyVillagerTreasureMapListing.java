package org.confluence.mod.common.entity.npc;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.VillagerDataHolder;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.saveddata.maps.MapDecoration;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import org.confluence.mod.common.init.ModVillagers;
import org.confluence.mod.common.item.common.SparklingExplorerMap;
import org.jetbrains.annotations.Nullable;

/// 空岛村制图师出售的闪耀探险家地图。找结构与生成地图的流程同原版 [VillagerTrades.TreasureMapForEmeralds]，
/// 但只在村民类型为天域村民时返回报价，避免普通村庄的制图师也出售这张地图。
public class SkyVillagerTreasureMapListing implements VillagerTrades.ItemListing {
    private static final int SEARCH_RADIUS = 100;

    private final int emeraldCost;
    private final TagKey<Structure> destination;
    private final String displayName;
    private final MapDecoration.Type destinationType;
    private final int maxUses;
    private final int villagerXp;

    public SkyVillagerTreasureMapListing(
            int emeraldCost,
            TagKey<Structure> destination,
            String displayName,
            MapDecoration.Type destinationType,
            int maxUses,
            int villagerXp
    ) {
        this.emeraldCost = emeraldCost;
        this.destination = destination;
        this.displayName = displayName;
        this.destinationType = destinationType;
        this.maxUses = maxUses;
        this.villagerXp = villagerXp;
    }

    @Override
    public @Nullable MerchantOffer getOffer(Entity trader, RandomSource random) {
        if (!(trader instanceof VillagerDataHolder holder) || holder.getVillagerData().getType() != ModVillagers.SKY_TYPE.get()) {
            return null;
        }
        if (!(trader.level() instanceof ServerLevel serverLevel)) {
            return null;
        }
        BlockPos target = serverLevel.findNearestMapStructure(destination, trader.blockPosition(), SEARCH_RADIUS, true);
        if (target == null) {
            return null;
        }
        ItemStack map = MapItem.create(serverLevel, target.getX(), target.getZ(), (byte) 2, true, true);
        MapItem.renderBiomePreviewMap(serverLevel, map);
        MapItemSavedData.addTargetDecoration(map, target, "+", destinationType);
        SparklingExplorerMap.mark(map);
        map.setHoverName(Component.translatable(displayName));
        return new MerchantOffer(
                new ItemStack(Items.EMERALD, emeraldCost),
                new ItemStack(Items.COMPASS),
                map,
                maxUses,
                villagerXp,
                0.2F
        );
    }
}
