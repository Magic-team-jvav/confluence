package org.confluence.mod.common.entity.npc;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import org.confluence.mod.common.entity.monster.CreatureAttributeBuilder;
import org.confluence.mod.common.entity.npc.ai.NPCCombatTarget;
import org.confluence.mod.common.entity.npc.ai.NPCCombatValues;
import org.confluence.mod.common.init.item.GunItems;
import org.confluence.mod.util.ModUtils;

/// 军火商。
public final class ArmsDealerNPC extends BaseNPC {

    public ArmsDealerNPC(EntityType<? extends BaseNPC> type, Level level) {
        super(type, level);
    }

    @Override
    protected Item defenseWeapon() {
        return ModUtils.isHardmode() ? GunItems.MINISHARK.get() : GunItems.FLINTLOCK_PISTOL.get();
    }

    /// @param hardmodeScale 困难模式伤害倍率
    public record Balance(float hardmodeScale) implements CreatureAttributeBuilder.NpcBalance {}

    @Override
    public void performAttack(NPCCombatTarget target, NPCCombatValues values) {
        Balance balance = npcBalance(Balance.class);
        float damage = ModUtils.isHardmode() ? values.damage() * balance.hardmodeScale() : values.damage();
        shootBullet(target, damage, values.projectileSpeed());
    }
}
