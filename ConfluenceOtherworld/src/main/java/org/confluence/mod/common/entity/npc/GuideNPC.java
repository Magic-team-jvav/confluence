package org.confluence.mod.common.entity.npc;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.confluence.mod.common.entity.npc.ai.NPCCombatTarget;
import org.confluence.mod.common.entity.npc.ai.NPCCombatValues;
import org.confluence.mod.common.item.accessory.GuideVooDooDollItem;
import org.confluence.mod.util.ModUtils;
import org.confluence.mod.util.OverworldUtils;

public class GuideNPC extends BaseNPC {

    public GuideNPC(EntityType<? extends BaseNPC> type, Level level) {
        super(type, level);
    }

    @Override
    protected void onResidentDeath(ServerLevel level, DamageSource source) {
        super.onResidentDeath(level, source);
        if (source.is(DamageTypes.LAVA) && OverworldUtils.inUnderworld(level.dimension(), getY())) {
            GuideVooDooDollItem.summon(this, level, getRandom().nextBoolean(), () -> null);
        }
    }

    @Override
    protected Item defenseWeapon() {
        return Items.BOW;
    }

    @Override
    public void performAttack(NPCCombatTarget target, NPCCombatValues values) {
        this.shootArrow(target, values, ModUtils.isHardmode());
    }
}
