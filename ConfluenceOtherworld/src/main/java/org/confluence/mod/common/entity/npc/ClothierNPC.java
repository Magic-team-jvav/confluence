package org.confluence.mod.common.entity.npc;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.confluence.lib.util.LibDateUtils;
import org.confluence.lib.util.LibEntityUtils;
import org.confluence.mod.common.entity.boss.BossSummons;
import org.confluence.mod.common.entity.boss.Skeletron;
import org.confluence.mod.common.entity.npc.ai.NPCCombatProfile;
import org.confluence.mod.common.init.entity.BossEntities;
import org.confluence.mod.common.init.item.AccessoryItems;
import org.confluence.mod.util.ModUtils;
import org.confluence.terra_curio.util.TCUtils;

public class ClothierNPC extends BaseNPC {

    public ClothierNPC(EntityType<? extends BaseNPC> type, Level level, NPCCombatProfile combatProfile) {
        super(type, level, combatProfile);
    }

    @Override
    protected void onResidentDeath(ServerLevel level, DamageSource source) {
        super.onResidentDeath(level, source);
        if (LibEntityUtils.getOwner(source) instanceof Player player && LibDateUtils.isNight(level)
                && TCUtils.hasType(player, AccessoryItems.CLOTHIER$KILLER)) {
            Skeletron skeletron = new Skeletron(BossEntities.SKELETRON.get(), level);
            skeletron.setPos(ModUtils.getBossSpawnPosition(level, player.blockPosition(), true));
            BossSummons.summon(level, skeletron, MobSpawnType.EVENT, player);
        }
    }
}
