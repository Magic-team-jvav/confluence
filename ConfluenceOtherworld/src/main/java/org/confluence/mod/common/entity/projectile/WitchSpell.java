package org.confluence.mod.common.entity.projectile;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.confluence.mod.common.entity.monster.CovenMonster;
import org.confluence.mod.common.init.ModEffects;
import org.confluence.mod.common.init.entity.ModEntities;

public final class WitchSpell extends StraightMonsterProjectile {
    public WitchSpell(EntityType<? extends WitchSpell> type, Level level) {
        super(type, level);
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        if (getType() == ModEntities.DEMON_RAY.get()) explode(hit.getLocation());
        else super.onHitBlock(hit);
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        if (getType() == ModEntities.DEMON_RAY.get()) explode(hit.getLocation());
        else super.onHitEntity(hit);
    }

    private void explode(Vec3 point) {
        setPos(point);
        if (!level().isClientSide)
            level().explode(this, point.x, point.y, point.z, 1.6F, Level.ExplosionInteraction.NONE);
        discard();
    }

    @Override
    protected void onSuccessfulHit(Mob owner, LivingEntity target) {
        if (getType() == ModEntities.WITCH_CURSE.get())
            target.addEffect(CovenMonster.randomCurse(random), owner);
        else if (target instanceof Player)
            target.addEffect(new MobEffectInstance(ModEffects.SILVERFISH_FORM.get(), 100, 0, false, false, false), owner);
    }

    @Override
    public void tick() {
        Vec3 start = position();
        super.tick();
        if (!level().isClientSide) return;
        var particle = getType() == ModEntities.DEMON_RAY.get() ? ParticleTypes.FLAME : ParticleTypes.WITCH;
        int steps = Math.max(1, (int) Math.ceil(start.distanceTo(position()) * 5));
        for (int i = 0; i < steps; i++) {
            Vec3 point = start.lerp(position(), (double) i / steps);
            level().addParticle(particle, point.x, point.y, point.z, 0, 0, 0);
        }
    }
}
