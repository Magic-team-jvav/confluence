package org.confluence.mod.common.entity.npc;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.confluence.mod.common.entity.npc.ai.NPCCombatProfile;
import org.confluence.mod.common.item.accessory.GuideVooDooDollItem;
import org.confluence.mod.util.OverworldUtils;

public class GuideNPC extends BaseNPC {

    public GuideNPC(EntityType<? extends BaseNPC> type, Level level, NPCCombatProfile combatProfile) {
        super(type, level, combatProfile);
    }

    @Override
    protected void onResidentDeath(ServerLevel level, DamageSource source) {
        super.onResidentDeath(level, source);
        if (source.is(DamageTypes.LAVA) && OverworldUtils.inUnderworld(level.dimension(), getY())) {
            GuideVooDooDollItem.summon(this, level, getRandom().nextBoolean(), () -> null);
        }
    }
}
