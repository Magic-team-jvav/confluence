package org.confluence.mod.common.entity.npc;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.confluence.mod.common.data.saved.KillBoard;
import org.confluence.mod.common.entity.npc.ai.NPCCombatTarget;
import org.confluence.mod.common.entity.npc.ai.NPCCombatValues;
import org.confluence.mod.common.entity.projectile.NPCProjectileEffects;
import org.confluence.mod.common.init.entity.BossEntities;
import org.confluence.mod.common.init.item.GunItems;

/// 巫医。
public final class WitchDoctorNPC extends BaseNPC {
    public WitchDoctorNPC(EntityType<? extends BaseNPC> type, Level level) {
        super(type, level);
    }

    public static boolean canMoveIn() {
        return KillBoard.INSTANCE.isDefeated(BossEntities.QUEEN_BEE.get());
    }

    @Override
    public void performAttack(NPCCombatTarget target, NPCCombatValues values) {
        throwWeapon(target, values, new ItemStack(Items.ARROW), NPCProjectileEffects.POISON);
    }

    @Override
    protected Item defenseWeapon() {
        return GunItems.BLOWGUN.get();
    }
}
