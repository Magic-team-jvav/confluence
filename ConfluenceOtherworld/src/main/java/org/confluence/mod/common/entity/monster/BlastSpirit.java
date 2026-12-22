package org.confluence.mod.common.entity.monster;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.confluence.mod.common.entity.projectile.CreatureShot;
import org.confluence.mod.common.init.entity.ModEntities;

/// 根据难度决定一次连射的弹数，失去目标时取消余弹。
public final class BlastSpirit extends CombatMonster {
    private int remaining;

    public BlastSpirit(EntityType<? extends BlastSpirit> type, Level level) {
        super(type, level, Movement.NONE);
        cooldown = 20;
    }

    @Override
    protected void stopCombat() {
        super.stopCombat();
        remaining = 0;
        cooldown = Math.max(cooldown, 20);
    }

    @Override
    protected void fight(LivingEntity target) {
        keepDistance(target, 5, 16);
        if (cooldown > 0 || !hasLineOfSight(target) || !isAimingAt(target)) return;
        if (remaining == 0) remaining = switch (level().getDifficulty()) {
            case HARD -> 9;
            case NORMAL -> 7;
            default -> 5;
        };
        CreatureShot.shoot(ModEntities.BLAST_BOLT.get(), this, target, 1.7);
        cooldown = --remaining == 0 ? 60 : 4;
    }
}
