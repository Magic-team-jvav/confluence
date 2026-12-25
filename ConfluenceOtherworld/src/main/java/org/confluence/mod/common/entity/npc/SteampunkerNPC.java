package org.confluence.mod.common.entity.npc;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.confluence.mod.common.data.saved.KillBoard;
import org.confluence.mod.common.entity.npc.ai.NPCCombatTarget;
import org.confluence.mod.common.entity.npc.ai.NPCCombatValues;

/// 蒸汽朋克人。
public final class SteampunkerNPC extends BaseNPC {
    public SteampunkerNPC(EntityType<? extends BaseNPC> type, Level level) {
        super(type, level);
    }

    public static boolean canMoveIn() {
        return KillBoard.INSTANCE.isAnyMechBossDefeated();
    }

    @Override
    public void performAttack(NPCCombatTarget target, NPCCombatValues values) {
        shootBullet(target, values);
    }
}
