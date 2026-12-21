package org.confluence.mod.common.effect.beneficial;

import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.ForgeMod;
import org.confluence.lib.common.effect.PublicMobEffect;
import org.confluence.mod.Confluence;
import org.mesdag.portlib.wrapper.world.entity.ai.attributes.PortAttributeModifier;

public final class RippleBreathEffect extends PublicMobEffect {
    private static final AttributeModifier SWIM_SPEED = new PortAttributeModifier(Confluence.asResource("ripple_breath"), 2.0, PortAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL).unwrap();

    public RippleBreathEffect() {
        super(MobEffectCategory.BENEFICIAL, 0x17C6BE);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }

    @Override
    public boolean applyEffectTick1211(LivingEntity entity, int amplifier) {
        if (!(entity instanceof Player player) || player.level().isClientSide) return true;

        // 游泳速度由服务端同步，只在泳姿切换时更改属性。
        AttributeInstance speed = player.getAttribute(ForgeMod.SWIM_SPEED.get());
        if (speed == null) return true;
        boolean swimming = player.isSwimming() && player.isInWater();
        if (swimming == speed.hasModifier(SWIM_SPEED)) return true;
        if (swimming) {
            speed.addTransientModifier(SWIM_SPEED);
        } else {
            speed.removeModifier(SWIM_SPEED);
        }
        return true;
    }

    @Override
    public void removeAttributeModifiers(LivingEntity entity, AttributeMap attributes, int amplifier) {
        super.removeAttributeModifiers(entity, attributes, amplifier);
        AttributeInstance speed = attributes.getInstance(ForgeMod.SWIM_SPEED.get());
        if (speed != null) speed.removeModifier(SWIM_SPEED);
    }
}
