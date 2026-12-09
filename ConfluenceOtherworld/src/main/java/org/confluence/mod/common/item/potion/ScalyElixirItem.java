package org.confluence.mod.common.item.potion;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import org.confluence.mod.common.effect.beneficial.ElixirEffects;
import org.confluence.mod.common.init.ModEffects;

public final class ScalyElixirItem extends EffectPotionItem {
    public ScalyElixirItem(int duration) {
        super(ModEffects.SCALY_SKIN, duration);
    }

    @Override
    protected MobEffectInstance createEffect(LivingEntity living) {
        // 已有任一形态时刷新当前效果，快速增益也能识别为同一瓶药水。
        if (living.hasEffect(ModEffects.DOWNY_SKIN.get())
                || (!living.hasEffect(ModEffects.SCALY_SKIN.get()) && ElixirEffects.hasFlightAccessory(living))) {
            return new MobEffectInstance(ModEffects.DOWNY_SKIN.get(), data.duration());
        }
        return super.createEffect(living);
    }
}
