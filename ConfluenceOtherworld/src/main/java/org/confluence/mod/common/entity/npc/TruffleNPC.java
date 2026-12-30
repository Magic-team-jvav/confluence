package org.confluence.mod.common.entity.npc;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.confluence.mod.common.entity.monster.CreatureAttributeBuilder;
import org.confluence.mod.common.entity.npc.ai.NPCCombatTarget;
import org.confluence.mod.common.entity.npc.ai.NPCCombatValues;
import org.confluence.mod.common.entity.projectile.NPCProjectileEffects;
import org.confluence.mod.common.entity.projectile.NPCWeaponProjectile;
import org.confluence.mod.common.init.ModDynamicBiomes;
import org.confluence.mod.common.init.item.MaterialItems;
import org.confluence.mod.util.ModUtils;
import org.confluence.mod.util.OverworldUtils;

/// 松露人。
public final class TruffleNPC extends BaseNPC {
    public TruffleNPC(EntityType<? extends BaseNPC> type, Level level) {
        super(type, level);
    }

    public static boolean canMoveIn() {
        return ModUtils.isHardmode();
    }

    @Override
    public void performAttack(NPCCombatTarget target, NPCCombatValues values) {
        Balance balance = npcBalance(Balance.class);
        for (int index = 0; index < balance.count(); index++) {
            double angle = Math.PI * 2 * index / balance.count();
            NPCWeaponProjectile projectile = new NPCWeaponProjectile(this, MaterialItems.GLOWING_MUSHROOM.toStack(),
                    values.damage(), NPCProjectileEffects.NONE);
            projectile.setPos(this.getX() + balance.radius() * Math.cos(angle), this.getEyeY(), this.getZ() + balance.radius() * Math.sin(angle));
            target.shoot(this, projectile, values.projectileSpeed(), 1);
        }
    }

    @Override
    protected boolean acceptsHabitat(BlockPos pos) {
        return level().dimension() == OverworldUtils.dimension()
                && OverworldUtils.inSurface(pos.getY()) && ModDynamicBiomes.GLOWING_MUSHROOM.matches(level(), pos);
    }

    /// @param count  每轮孢子数量
    /// @param radius 孢子生成半径（格）
    public record Balance(int count,
                          double radius) implements CreatureAttributeBuilder.NpcBalance {}
}
