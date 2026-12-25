package org.confluence.mod.common.entity.npc;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import org.confluence.mod.common.data.spawner.NPCSpawner;
import org.confluence.mod.common.entity.npc.ai.NPCCombatTarget;
import org.confluence.mod.common.entity.npc.ai.NPCCombatValues;
import org.confluence.mod.common.entity.projectile.NPCProjectileEffects;
import org.confluence.mod.common.init.ModTags;
import org.confluence.mod.common.init.entity.NpcEntities;
import org.confluence.mod.common.init.item.ConsumableItems;

/// 爆破专家。
public final class DemolitionistNPC extends BaseNPC {
    public DemolitionistNPC(EntityType<? extends BaseNPC> type, Level level) {
        super(type, level);
    }

    public static boolean canMoveIn(ServerPlayer player, NPCSpawner.Region region) {
        return NPCSpawner.INSTANCE.hasNPCAlive(region, NpcEntities.MERCHANT.get())
                && player.getInventory().hasAnyMatching(stack -> stack.is(ModTags.Items.EXPLOSIVE));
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
