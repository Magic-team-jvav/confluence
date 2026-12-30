package org.confluence.mod.common.entity.npc;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import org.confluence.mod.common.entity.spawn.SpawnConditions;
import org.confluence.mod.common.init.ModDynamicBiomes;
import org.confluence.mod.common.init.ModStructures;
import org.confluence.mod.common.init.item.SwordItems;

/// 发型师。
public final class StylistNPC extends MeleeNPC {

    public StylistNPC(EntityType<? extends BaseNPC> type, Level level) {
        super(type, level);
    }

    static boolean canBeRescued(SpawnConditions context) {
        return context.structure(ModStructures.Keys.SPIDER_NEST)
                || context.environment(ModDynamicBiomes.SPIDER_NEST);
    }

    @Override
    protected Item defenseWeapon() {
        return SwordItems.STYLISH_SCISSORS.get();
    }
}
