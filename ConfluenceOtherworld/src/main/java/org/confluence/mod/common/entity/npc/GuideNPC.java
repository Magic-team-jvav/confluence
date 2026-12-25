package org.confluence.mod.common.entity.npc;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.confluence.mod.common.entity.npc.ai.NPCCombatTarget;
import org.confluence.mod.common.entity.npc.ai.NPCCombatValues;
import org.confluence.mod.common.init.ModSecretSeeds;
import org.confluence.mod.common.init.entity.NpcEntities;
import org.confluence.mod.common.item.accessory.GuideVooDooDollItem;
import org.confluence.mod.util.ModUtils;
import org.confluence.mod.util.OverworldUtils;

public class GuideNPC extends BaseNPC {
    public GuideNPC(EntityType<? extends BaseNPC> type, Level level) {
        super(type, level);
    }

    /// 醉酒世界由派对女孩代替向导开局。
    public static EntityType<? extends BaseNPC> initialResident(ServerLevel level) {
        return ModSecretSeeds.DRUNK_WORLD.match(level) ? NpcEntities.PARTY_GIRL.get() : NpcEntities.GUIDE.get();
    }

    /// 普通开局已安排向导，只有派对女孩替代他开局时才需要补首次入住。
    public static boolean canMoveIn(ServerPlayer player) {
        return initialResident(player.serverLevel()) == NpcEntities.PARTY_GIRL.get();
    }

    @Override
    public void performAttack(NPCCombatTarget target, NPCCombatValues values) {
        this.shootArrow(target, values, ModUtils.isHardmode());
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
}
