package org.confluence.mod.common.entity.npc;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.Tags;
import org.confluence.mod.common.data.spawner.NPCSpawner;
import org.confluence.mod.common.init.entity.NpcEntities;
import org.confluence.mod.common.init.item.SwordItems;

/// 染料商。
public final class DyeTraderNPC extends MeleeNPC {
    public DyeTraderNPC(EntityType<? extends BaseNPC> type, Level level) {
        super(type, level);
    }

    public static boolean canMoveIn(ServerPlayer player, NPCSpawner.Region region) {
        return NPCSpawner.INSTANCE.hasNPCAlive(region, NpcEntities.MERCHANT.get())
                && player.getInventory().hasAnyMatching(stack -> stack.is(Tags.Items.DYES));
    }

    @Override
    protected Item defenseWeapon() {
        return SwordItems.EXOTIC_SCIMITAR.get();
    }
}
