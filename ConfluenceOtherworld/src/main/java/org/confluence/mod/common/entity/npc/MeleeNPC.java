package org.confluence.mod.common.entity.npc;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.confluence.mod.common.entity.npc.ai.NPCCombatTarget;
import org.confluence.mod.common.entity.npc.ai.NPCCombatValues;

/// 近战职业在起手时保持站位，避免后撤离开攻击范围。
public class MeleeNPC extends BaseNPC {

    public MeleeNPC(EntityType<? extends BaseNPC> type, Level level) {
        super(type, level);
    }

    @Override
    public boolean holdsGround() {
        return true;
    }

    @Override
    public void performAttack(NPCCombatTarget target, NPCCombatValues values) {
        melee(target, values);
    }
}
