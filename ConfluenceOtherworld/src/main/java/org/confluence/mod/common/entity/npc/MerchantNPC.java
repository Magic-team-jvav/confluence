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
import org.confluence.mod.common.item.common.CoinItem;
import org.confluence.mod.util.PlayerUtils;

/// 商人。
public final class MerchantNPC extends BaseNPC {
    public MerchantNPC(EntityType<? extends BaseNPC> type, Level level) {
        super(type, level);
    }

    public static boolean canMoveIn(ServerPlayer player, NPCSpawner.Region region) {
        if (NPCSpawner.INSTANCE.hasNPCAlive(region, NpcEntities.MERCHANT.get())) return false;
        long coins = player.server.getPlayerList().getPlayers().stream()
                .mapToLong(online -> PlayerUtils.getMoney(online, true)).sum();
        return coins >= 50L * CoinItem.UPGRADES_COUNT;
    }

    @Override
    public void performAttack(NPCCombatTarget target, NPCCombatValues values) {
        throwWeapon(target, values, ConsumableItems.THROWING_KNIVE.toStack(), NPCProjectileEffects.NONE);
    }

    @Override
    protected Item defenseWeapon() {
        return ConsumableItems.THROWING_KNIVE.get();
    }
}
