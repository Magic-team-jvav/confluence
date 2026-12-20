package org.confluence.mod.common.entity.npc;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import org.confluence.mod.common.init.item.SwordItems;

/// 染料商。
public final class DyeTraderNPC extends MeleeNPC {

    public DyeTraderNPC(EntityType<? extends BaseNPC> type, Level level) {
        super(type, level);
    }

    @Override
    protected Item defenseWeapon() {
        return SwordItems.EXOTIC_SCIMITAR.get();
    }
}
