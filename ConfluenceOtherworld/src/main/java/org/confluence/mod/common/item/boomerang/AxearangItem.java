package org.confluence.mod.common.item.boomerang;

import net.minecraft.world.item.Item;
import org.confluence.lib.ConfluenceMagicLib;
import org.confluence.lib.common.component.ModRarity;

/// 斧头回旋镖：可通过潜行右键切换投掷后是否破坏原木。
public final class AxearangItem extends LogBreakingBoomerangItem {
    public AxearangItem(ModRarity rarity) {
        super(new Settings(8.0F, 1.63F, 1.63F, 16, 10, 1, 1, false,
                new Item.Properties().component(ConfluenceMagicLib.MOD_RARITY, rarity)));
    }
}
