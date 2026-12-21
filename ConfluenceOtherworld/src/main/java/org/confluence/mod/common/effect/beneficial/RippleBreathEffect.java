package org.confluence.mod.common.effect.beneficial;

import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.NeoForgeMod;
import org.confluence.lib.common.effect.PublicMobEffect;
import org.confluence.mod.Confluence;

public final class RippleBreathEffect extends PublicMobEffect {
    private static final AttributeModifier SWIM_SPEED = new AttributeModifier(Confluence.asResource("ripple_breath"), 2.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);

    public RippleBreathEffect() {
        super(MobEffectCategory.BENEFICIAL, 0x17C6BE);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }

    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        if (!(entity instanceof Player player) || player.level().isClientSide) return true;

        // 游泳速度由服务端同步，只在泳姿切换时更改属性。
        AttributeInstance speed = player.getAttribute(NeoForgeMod.SWIM_SPEED);
        if (speed == null) return true;
        boolean swimming = player.isSwimming() && player.isInWater();
        if (swimming == speed.hasModifier(SWIM_SPEED.id())) return true;
        if (swimming) {
            speed.addTransientModifier(SWIM_SPEED);
        } else {
            speed.removeModifier(SWIM_SPEED.id());
        }
        return true;
    }

    @Override
    public void removeAttributeModifiers(AttributeMap attributes) {
        super.removeAttributeModifiers(attributes);
        AttributeInstance speed = attributes.getInstance(NeoForgeMod.SWIM_SPEED);
        if (speed != null) speed.removeModifier(SWIM_SPEED.id());
    }
}
