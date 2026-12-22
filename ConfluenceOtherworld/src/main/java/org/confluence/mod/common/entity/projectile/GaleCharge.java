package org.confluence.mod.common.entity.projectile;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.confluence.lib.util.LibEntityUtils;
import org.confluence.mod.common.entity.monster.Gale;
import org.confluence.mod.common.init.ModEffects;

public final class GaleCharge extends ThrowableProjectile {
    private static final double RADIUS = 3.5;

    public GaleCharge(EntityType<? extends GaleCharge> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    public void launch(Gale owner, LivingEntity target) {
        setOwner(owner);
        setPos(owner.getEyePosition());
        Vec3 direction = target.getBoundingBox().getCenter().subtract(position());
        shoot(direction.x, direction.y, direction.z, 1.25F, 0.6F);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            level().addParticle(ParticleTypes.CLOUD, getX(), getY(), getZ(), 0, 0, 0);
            double phase = tickCount * 1.7;
            for (int i = 0; i < 6; i++) {
                double a = phase + i * 0.46;
                level().addParticle(ParticleTypes.ELECTRIC_SPARK, getX() + Math.cos(a) * 0.33,
                        getY() + random.nextDouble() * 0.14, getZ() + Math.sin(a) * 0.33, 0, 0, 0);
            }
        } else if (tickCount > 100) discard();
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        return super.canHitEntity(target) && LibEntityUtils.canMobHit(getOwner(), target);
    }

    @Override
    protected void onHit(HitResult result) {
        explode(result.getLocation());
        discard();
    }

    @Override
    protected void defineSynchedData() {}

    private void explode(Vec3 pos) {
        if (!(level() instanceof ServerLevel server) || !(getOwner() instanceof LivingEntity owner))
            return;
        server.sendParticles(ParticleTypes.CLOUD, pos.x, pos.y, pos.z, 7, 1, 0.5, 1, 0);
        server.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.x, pos.y, pos.z, 40, 1, 1, 1, 0.3);
        playSound(SoundEvents.FIREWORK_ROCKET_BLAST, 1.4F, 0.8F);
        for (LivingEntity target : server.getEntitiesOfClass(LivingEntity.class, new AABB(pos, pos).inflate(RADIUS))) {
            if (!LibEntityUtils.canMobHit(owner, target) || target.getBoundingBox().distanceToSqr(pos) > RADIUS * RADIUS)
                continue;
            if (target.hurt(damageSources().mobProjectile(this, owner), (float) owner.getAttributeValue(Attributes.ATTACK_DAMAGE))) {
                target.addEffect(new MobEffectInstance(random.nextBoolean() ? ModEffects.LINGERING_WIND.get() : ModEffects.LINGERING_LIGHTNING.get(), 80), owner);
                target.knockback(0.7, pos.x - target.getX(), pos.z - target.getZ());
            }
        }
    }
}
