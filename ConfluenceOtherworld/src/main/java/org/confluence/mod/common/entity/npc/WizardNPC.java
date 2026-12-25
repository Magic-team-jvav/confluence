package org.confluence.mod.common.entity.npc;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import org.confluence.mod.common.entity.npc.ai.NPCCombatTarget;
import org.confluence.mod.common.entity.npc.ai.NPCCombatValues;
import org.confluence.mod.common.entity.projectile.mana.BallOfFireProjectile;
import org.confluence.mod.common.init.item.ManaWeaponItems;
import org.confluence.mod.util.ModUtils;
import org.confluence.mod.util.OverworldUtils;

/// 巫师。
public final class WizardNPC extends BaseNPC {
    public WizardNPC(EntityType<? extends BaseNPC> type, Level level) {
        super(type, level);
    }

    @Override
    public void performAttack(NPCCombatTarget target, NPCCombatValues values) {
        BallOfFireProjectile projectile = new BallOfFireProjectile(this);
        projectile.setOwner(this);
        projectile.setPos(this.getX(), this.getEyeY() - 0.1, this.getZ());
        projectile.setDamage(values.damage());
        target.shoot(this, projectile, values.projectileSpeed(), 1);
    }

    @Override
    protected Item defenseWeapon() {
        return ManaWeaponItems.FLOWER_OF_FIRE.get();
    }

    static boolean canBeRescued(ServerPlayer player) {
        return OverworldUtils.inCave(player.blockPosition().getY()) && ModUtils.isHardmode();
    }
}
