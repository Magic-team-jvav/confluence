package org.confluence.mod.common.entity.npc;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import org.confluence.mod.common.data.spawner.NPCSpawner;
import org.confluence.mod.common.entity.npc.ai.NPCCombatTarget;
import org.confluence.mod.common.entity.npc.ai.NPCCombatValues;
import org.confluence.mod.common.entity.projectile.NPCProjectileEffects;
import org.confluence.mod.common.init.item.PaintItems;

/// 油漆工。
public final class PainterNPC extends BaseNPC {
    public PainterNPC(EntityType<? extends BaseNPC> type, Level level) {
        super(type, level);
    }

    public static boolean canMoveIn(NPCSpawner.Region region) {
        return NPCSpawner.INSTANCE.getAliveNpcCount(region, type -> true) >= 8;
    }

    @Override
    public void performAttack(NPCCombatTarget target, NPCCombatValues values) {
        throwWeapon(target, values, PaintItems.PAINT.toStack(), NPCProjectileEffects.NONE);
    }

    @Override
    protected Item defenseWeapon() {
        return PaintItems.PAINTBRUSH.get();
    }
}
