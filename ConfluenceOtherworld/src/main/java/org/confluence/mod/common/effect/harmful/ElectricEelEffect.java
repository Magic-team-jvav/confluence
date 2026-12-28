package org.confluence.mod.common.effect.harmful;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import org.confluence.mod.mixed.Immunity;

public final class ElectricEelEffect extends MobEffect implements Immunity {
    public ElectricEelEffect() {
        super(MobEffectCategory.HARMFUL, 0xFFE963);
    }

    @Override
    public boolean applyEffectTick(LivingEntity victim, int amplifier) {
        // 按目标存活刻计时，连续刷新状态也不会重置电击周期。
        if (!victim.level().isClientSide && victim.tickCount % 20 == 0) {
            Immunity.hurt(this, victim, victim.damageSources().magic(), 50);
        }
        return true;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }

    @Override
    public Type confluence$getImmunityType() {
        return Type.LOCAL;
    }

    @Override
    public int confluence$getImmunityDuration(DamageSource source) {
        return 0;
    }
}
