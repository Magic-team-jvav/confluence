package org.confluence.mod.common.entity.npc;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import org.confluence.mod.common.entity.npc.ai.NPCCombatTarget;
import org.confluence.mod.common.entity.npc.ai.NPCCombatValues;
import org.confluence.mod.common.entity.projectile.NPCProjectileEffects;
import org.confluence.mod.common.init.item.ConsumableItems;

/// 派对女孩。
public final class PartyGirlNPC extends BaseNPC {

    public PartyGirlNPC(EntityType<? extends BaseNPC> type, Level level) {
        super(type, level);
    }

    @Override
    protected Item defenseWeapon() {
        return ConsumableItems.GRENADE.get();
    }

    @Override
    public void performAttack(NPCCombatTarget target, NPCCombatValues values) {
        throwWeapon(target, values, ConsumableItems.GRENADE.toStack(), NPCProjectileEffects.EXPLOSIVE);
    }
}
