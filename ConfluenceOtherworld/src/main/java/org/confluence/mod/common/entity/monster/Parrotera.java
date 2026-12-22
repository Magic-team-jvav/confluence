package org.confluence.mod.common.entity.monster;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.confluence.mod.common.entity.projectile.CreatureShot;
import org.confluence.mod.common.init.entity.ModEntities;

/// 绕行丛林上空，将花苞抛到目标附近，落地后由花苞独立执行攻击。
public final class Parrotera extends CombatMonster {
    public Parrotera(EntityType<? extends Parrotera> type, Level level) {
        super(type, level, Movement.NONE);
        cooldown = 40;
    }

    @Override
    public boolean isNoGravity() {
        return true;
    }

    @Override
    protected void fight(LivingEntity target) {
        flyTo(target.position().add(new Vec3(6, 5, 0).yRot(tickCount * 0.035F)), 0.42);
        aimAt(target, 30, 30);
        if (cooldown > 0 || !hasLineOfSight(target) || !isAimingAt(target)) return;
        Vec3 delta = target.position().subtract(getEyePosition());
        CreatureShot.launch(ModEntities.PLANTERA_BUD.get(), this, target, getEyePosition(), delta.scale(0.05).add(0, 0.3675, 0));
        cooldown = 120;
    }
}
