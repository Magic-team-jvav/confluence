package org.confluence.mod.common.entity.npc;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import org.confluence.mod.common.data.saved.KillBoard;
import org.confluence.mod.common.entity.npc.ai.NPCCombatTarget;
import org.confluence.mod.common.entity.npc.ai.NPCCombatValues;
import org.confluence.mod.common.entity.projectile.NPCProjectileEffects;
import org.confluence.mod.common.gameevent.FrostLegionGameEvent;
import org.confluence.mod.common.init.item.ConsumableItems;
import org.confluence.mod.util.DateUtils;

public final class SantaClausNPC extends BaseNPC {
    public SantaClausNPC(EntityType<? extends BaseNPC> type, Level level) {
        super(type, level);
    }

    /// 首次入住和死亡后回归都要求本世界击败过雪人军团。
    public static boolean canMoveIn() {
        return KillBoard.INSTANCE.isDefeated(FrostLegionGameEvent.KEY) && isChristmas();
    }

    private static boolean isChristmas() {
        // TODO 霜月开放后，计入到达第 15 波后额外的一天圣诞节。
        return DateUtils.isChristmas(DateUtils.getCalendar());
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && isAlive() && tickCount % 20 == 0 && !isChristmas()) kill();
    }

    @Override
    protected Item defenseWeapon() {
        return ConsumableItems.CHRISTMAS_GIFT.get();
    }

    @Override
    public void performAttack(NPCCombatTarget target, NPCCombatValues values) {
        throwWeapon(target, values, ConsumableItems.CHRISTMAS_GIFT.toStack(), NPCProjectileEffects.EXPLOSIVE);
    }
}
