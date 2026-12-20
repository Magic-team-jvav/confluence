package org.confluence.mod.common.entity.mount;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;

public class RideableUnicornMountEntity extends ChargingMountEntity {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("mount.idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation RUN = RawAnimation.begin().thenLoop("running");

    public RideableUnicornMountEntity(EntityType<? extends RideableUnicornMountEntity> type, Level level, Balance balance) {
        super(type, level, balance);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "movement", 5, state -> {
            double speed = getDeltaMovement().horizontalDistanceSqr();
            if (speed < 0.0001) return state.setAndContinue(IDLE);
            return state.setAndContinue(speed > 0.16 ? RUN : WALK);
        }));
    }
}
