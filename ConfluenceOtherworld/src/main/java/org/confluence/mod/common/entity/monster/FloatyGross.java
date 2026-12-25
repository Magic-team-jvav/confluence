package org.confluence.mod.common.entity.monster;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.confluence.lib.util.LibUtils;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;

public final class FloatyGross extends CrimsonHoverMonster {
    public FloatyGross(EntityType<? extends FloatyGross> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    @Override
    protected boolean canSensePlayersThroughBlocks() {
        return true;
    }

    @Override
    protected int hoverHeight(LivingEntity target) {
        return 3;
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        if (!super.doHurtTarget(target)) return false;
        if (target instanceof LivingEntity living && random.nextInt(25) == 0) {
            living.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, LibUtils.switchByDifficulty(level(), 2400, 4800, 6000)));
        }
        return true;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        RawAnimation hover = RawAnimation.begin().thenLoop("move.walk");
        controllers.add(new AnimationController<>(this, state -> state.setAndContinue(hover)));
    }
}
