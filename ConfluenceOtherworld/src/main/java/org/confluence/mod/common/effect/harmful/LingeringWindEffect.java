package org.confluence.mod.common.effect.harmful;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

public final class LingeringWindEffect extends MobEffect {
    public LingeringWindEffect() {
        super(MobEffectCategory.HARMFUL, 0xA1EBD5);
    }

    public static void burst(LivingEntity living) {
        if (!(living.level() instanceof ServerLevel server) || !living.isAlive()) return;
        server.sendParticles(ParticleTypes.CLOUD, living.getX(), living.getY(0.5), living.getZ(), 5, 0.5, 0.5, 0.5, 0);
        living.playSound(SoundEvents.FIREWORK_ROCKET_BLAST, 1, 1);
        living.hurt(living.damageSources().magic(), 8);
        double angle = living.getRandom().nextDouble() * (Math.PI * 2);
        living.knockback(1.6, Math.cos(angle), Math.sin(angle));
        living.hurtMarked = true;
    }
}
