package org.confluence.mod.common.item.boomerang;

import net.minecraft.world.item.Item;
import org.confluence.lib.ConfluenceMagicLib;
import org.confluence.lib.common.component.ModRarity;

/// 中士联盾：出程碰到方块会反弹，可穿透 5 个目标后折返。
public final class SergeantUnitedShieldItem extends BoomerangItem {
    public SergeantUnitedShieldItem(ModRarity rarity) {
        super(new Settings(33.5F, 1.60F, 1.60F, 28, 10, 1, 5, false,
                new Item.Properties().component(ConfluenceMagicLib.MOD_RARITY, rarity)));
    }

    @Override
    public boolean bouncesOffBlocks() {
        return true;
    }
}
