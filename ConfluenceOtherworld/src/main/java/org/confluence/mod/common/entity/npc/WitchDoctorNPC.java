package org.confluence.mod.common.entity.npc;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.confluence.mod.common.entity.npc.ai.NPCCombatTarget;
import org.confluence.mod.common.entity.npc.ai.NPCCombatValues;
import org.confluence.mod.common.entity.projectile.NPCProjectileEffects;
import org.confluence.mod.common.init.item.GunItems;

/// 巫医。
public final class WitchDoctorNPC extends BaseNPC {

    public WitchDoctorNPC(EntityType<? extends BaseNPC> type, Level level) {
        super(type, level);
    }

    @Override
    protected Item defenseWeapon() {
        return GunItems.BLOWGUN.get();
    }

    @Override
    public void performAttack(NPCCombatTarget target, NPCCombatValues values) {
        throwWeapon(target, values, new ItemStack(Items.ARROW), NPCProjectileEffects.POISON);
    }
}
