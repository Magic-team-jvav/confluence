package org.confluence.mod.common.entity.npc;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.confluence.mod.common.data.saved.KillBoard;
import org.confluence.mod.common.entity.monster.CreatureAttributeBuilder;
import org.confluence.mod.common.entity.npc.ai.NPCCombatTarget;
import org.confluence.mod.common.entity.npc.ai.NPCCombatValues;
import org.confluence.mod.common.entity.projectile.CyborgExplosiveProjectile;
import org.confluence.mod.common.init.entity.BossEntities;

/// 机器侠。
public final class CyborgNPC extends BaseNPC {
    public CyborgNPC(EntityType<? extends BaseNPC> type, Level level) {
        super(type, level);
    }

    public static boolean canMoveIn() {
        return KillBoard.INSTANCE.isDefeated(BossEntities.PLANTERA.get());
    }

    @Override
    public void performAttack(NPCCombatTarget target, NPCCombatValues values) {
        Balance balance = npcBalance(Balance.class);
        int mode = this.getRandom().nextInt(3);
        CyborgExplosiveProjectile projectile = new CyborgExplosiveProjectile(this, values.damage(), mode);
        if (mode == 0) {
            Vec3 direction = target.aim(this).subtract(projectile.position());
            projectile.shoot(direction.x, direction.y, direction.z, (float) values.projectileSpeed(), 0);
            this.level().addFreshEntity(projectile);
        } else {
            target.shoot(this, projectile, values.projectileSpeed() * balance.lobSpeedScale(), 0);
        }
        this.playSound(SoundEvents.FIREWORK_ROCKET_LAUNCH, 0.8F, 1);
    }

    /// @param lobSpeedScale 抛射速度倍率
    public record Balance(double lobSpeedScale) implements CreatureAttributeBuilder.NpcBalance {}
}
