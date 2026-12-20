package org.confluence.mod.common.entity.monster;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.Animation;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;

public final class ArchIllager extends CombatMonster {
    private static final RawAnimation INTRO = RawAnimation.begin().then("fly2", Animation.LoopType.PLAY_ONCE).thenLoop("move.fly");

    public ArchIllager(EntityType<? extends ArchIllager> type, Level level) {
        super(type, level, Movement.FLY);
        setNoGravity(true);
    }

    @Override
    protected void fight(LivingEntity target) {
        flyTo(target.position().add(0, 8, 0), 0.25);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, state -> state.setAndContinue(INTRO)));
    }
}
