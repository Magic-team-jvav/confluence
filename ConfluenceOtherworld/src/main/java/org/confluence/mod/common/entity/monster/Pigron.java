package org.confluence.mod.common.entity.monster;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

/// 猪龙连续受阻五秒后穿墙，完全脱离方块并看见目标后恢复碰撞。
public final class Pigron extends CombatMonster {
    private int blockedTicks;

    public Pigron(EntityType<? extends Pigron> type, Level level) {
        super(type, level, Movement.NONE);
    }

    @Override
    protected boolean canSensePlayersThroughBlocks() {
        return true;
    }

    @Override
    protected boolean mustSeePlayerTarget() {
        return false;
    }

    @Override
    public boolean isNoGravity() {
        return true;
    }

    @Override
    protected boolean hasEntityContactAttack() {
        return true;
    }

    @Override
    protected boolean canWander() {
        return !noPhysics;
    }

    @Override
    protected void fight(LivingEntity target) {
        if (hasLineOfSight(target)) {
            blockedTicks = 0;
            if (level().noCollision(this)) noPhysics = false;
        } else if (++blockedTicks >= 100) noPhysics = true;
        aimAt(target, 30, 30);
        flyTo(target.getBoundingBox().getCenter().add(0, -getBbHeight() / 2, 0), 0.38);
    }

    @Override
    protected void idle() {
        if (noPhysics && !level().noCollision(this)) setDeltaMovement(0, 0.2, 0);
        else {
            noPhysics = false;
            blockedTicks = 0;
        }
    }
}
