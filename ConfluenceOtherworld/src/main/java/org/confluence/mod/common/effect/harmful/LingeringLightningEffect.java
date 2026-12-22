package org.confluence.mod.common.effect.harmful;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

public final class LingeringLightningEffect extends MobEffect {
    public LingeringLightningEffect() {
        super(MobEffectCategory.HARMFUL, 0xA8DCFF);
    }

    @Override
    public boolean applyEffectTick(LivingEntity living, int amplifier) {
        if (living.level() instanceof ServerLevel level && (living.isInWater() || level.isRainingAt(living.blockPosition()))) {
            living.hurt(living.damageSources().lightningBolt(), 4.0F);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, living.getX(), living.getY(0.5), living.getZ(), 16, 0.35, 0.6, 0.35, 0.2);
        }
        return true;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % 12 == 0;
    }
}
