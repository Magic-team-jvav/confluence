package org.confluence.mod.common.entity.npc;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import org.confluence.mod.common.data.spawner.NPCSpawner;
import org.confluence.mod.common.entity.npc.ai.NPCCombatTarget;
import org.confluence.mod.common.entity.npc.ai.NPCCombatValues;
import org.confluence.mod.common.entity.projectile.NPCProjectileEffects;
import org.confluence.mod.common.init.entity.NpcEntities;
import org.confluence.mod.common.init.item.ConsumableItems;

/// 派对女孩。
public final class PartyGirlNPC extends BaseNPC {
    public PartyGirlNPC(EntityType<? extends BaseNPC> type, Level level) {
        super(type, level);
    }

    /// 主世界总人口达到 20 后，每轮有 1/40 的概率成为首次到访候选。醉酒世界由开局流程安排。
    public static boolean canMoveIn(ServerPlayer player) {
        return GuideNPC.initialResident(player.serverLevel()) == NpcEntities.GUIDE.get()
                && player.getRandom().nextInt(40) == 0 && NPCSpawner.INSTANCE.getTownPopulation() >= 20;
    }

    @Override
    public void performAttack(NPCCombatTarget target, NPCCombatValues values) {
        throwWeapon(target, values, ConsumableItems.GRENADE.toStack(), NPCProjectileEffects.EXPLOSIVE);
    }

    @Override
    protected Item defenseWeapon() {
        return ConsumableItems.GRENADE.get();
    }
}
