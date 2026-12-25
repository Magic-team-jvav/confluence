package org.confluence.mod.common.entity.npc;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import org.confluence.mod.common.data.saved.KillBoard;
import org.confluence.mod.common.entity.monster.CreatureAttributeBuilder;
import org.confluence.mod.common.entity.npc.ai.NPCCombatTarget;
import org.confluence.mod.common.entity.npc.ai.NPCCombatValues;
import org.confluence.mod.common.entity.projectile.SpikyBallProjectile;
import org.confluence.mod.common.gameevent.GoblinArmyGameEvent;
import org.confluence.mod.common.init.item.ConsumableItems;
import org.confluence.mod.util.OverworldUtils;

/// 哥布林工匠。
public final class GoblinTinkererNPC extends BaseNPC {
    public GoblinTinkererNPC(EntityType<? extends BaseNPC> type, Level level) {
        super(type, level);
    }

    @Override
    public void performAttack(NPCCombatTarget target, NPCCombatValues values) {
        Balance balance = npcBalance(Balance.class);
        SpikyBallProjectile projectile = new SpikyBallProjectile(this, balance.lifetime());
        projectile.setDamage(values.damage());
        target.shoot(this, projectile, values.projectileSpeed(), balance.spread());
    }

    @Override
    protected Item defenseWeapon() {
        return ConsumableItems.SPIKY_BALL.get();
    }

    static boolean canBeRescued(ServerPlayer player) {
        return OverworldUtils.inCave(player.blockPosition().getY()) && KillBoard.INSTANCE.isDefeated(GoblinArmyGameEvent.KEY);
    }

    /// @param lifetime 弹体寿命（刻）
    /// @param spread   投射散布系数
    public record Balance(int lifetime,
                          float spread) implements CreatureAttributeBuilder.NpcBalance {}
}
