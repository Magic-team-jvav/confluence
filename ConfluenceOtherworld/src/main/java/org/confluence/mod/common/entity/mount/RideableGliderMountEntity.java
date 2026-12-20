package org.confluence.mod.common.entity.mount;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public class RideableGliderMountEntity extends AbstractMountEntity implements GeoEntity {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("misc.idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("move.walk");
    private static final RawAnimation RUN = RawAnimation.begin().thenLoop("move.run");

    public RideableGliderMountEntity(EntityType<? extends RideableGliderMountEntity> type, Level level, Motion motion) {
        super(type, level, motion);
    }

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    @Override
    protected void tickRidden(Player player) {
        Vec3 velocity = accelerateHorizontal(player, motion.speed());
        boolean jump = onGround() && isJumpInputDown();
        double vertical = jump ? 0.7 * jumpMultiplier(player) : velocity.y - motion.gravity();
        if (isJumpInputDown()) vertical = Math.max(vertical, -0.12);
        moveWithVelocity(new Vec3(velocity.x, accessoryJumpVelocity(player, vertical, jump), velocity.z), player, false);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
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
