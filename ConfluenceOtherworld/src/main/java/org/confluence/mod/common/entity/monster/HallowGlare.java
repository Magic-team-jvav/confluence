package org.confluence.mod.common.entity.monster;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.confluence.mod.common.entity.projectile.CreatureShot;
import org.confluence.mod.common.init.entity.ModEntities;

/// 神圣怒目怪悬停于目标正上方，周期性释放追踪水晶。
public final class HallowGlare extends CombatMonster {
    public HallowGlare(EntityType<? extends HallowGlare> type, Level level) {
        super(type, level, Movement.FLY);
        cooldown = 60;
    }

    @Override
    public boolean isNoGravity() {
        return true;
    }

    @Override
    public void tick() {
        super.tick();
        if (isAlive() && !level().isClientSide && tickCount % 10 == 0)
            Glare.refreshAura(this, true);
    }

    @Override
    protected void fight(LivingEntity target) {
        flyTo(target.position().add(0, 6, 0), 0.42);
        aimAt(target, 30, 30);
        if (cooldown > 0 || !hasLineOfSight(target) || !isAimingAt(target)) return;
        for (int i = 0; i < 3; i++)
            CreatureShot.launch(ModEntities.GLARE_CRYSTAL.get(), this, target, getEyePosition(), new Vec3(0.4, -0.1, 0).yRot(2 * Mth.PI * i / 3));
        cooldown = 100;
    }
}
