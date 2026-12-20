package org.confluence.mod.common.entity.mount;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;

public class RideableBasiliskMountEntity extends ChargingMountEntity {
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("move.walk");
    private static final RawAnimation RUN = RawAnimation.begin().thenLoop("move.run");

    public RideableBasiliskMountEntity(EntityType<? extends RideableBasiliskMountEntity> type, Level level, Balance balance) {
        super(type, level, balance);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "movement", 5, state -> {
            double speed = getDeltaMovement().horizontalDistanceSqr();
            if (speed < 0.0001) return PlayState.STOP;
            return state.setAndContinue(speed > motion.speed() * motion.speed() * 0.25 ? RUN : WALK);
        }));
    }
}
