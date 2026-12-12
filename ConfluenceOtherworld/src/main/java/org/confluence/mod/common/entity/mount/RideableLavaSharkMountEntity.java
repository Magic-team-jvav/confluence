package org.confluence.mod.common.entity.mount;

import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.confluence.mod.common.init.ModFluids;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public class RideableLavaSharkMountEntity extends AbstractMountEntity implements GeoEntity {
    /// swimBlend 越大，岩浆鲨在水里转向和加速就越快。
    public record Balance(Motion motion, double swimSpeed, double swimBlend, double jumpVelocity,
                          double riderOffset) {}

    private final Balance balance;
    private static final RawAnimation SWIM = RawAnimation.begin().thenLoop("move.swim");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public RideableLavaSharkMountEntity(EntityType<? extends RideableLavaSharkMountEntity> type, Level level, Balance balance) {
        super(type, level, balance.motion());
        this.balance = balance;
    }

    @Override
    protected void tickRidden(Player player) {
        player.clearFire();
        Vec3 velocity;
        if (isInWater() || isInLava() || getFluidTypeHeight(ModFluids.HONEY.type().get()) > 0) {
            double yaw = Math.toRadians(player.getYRot());
            Vec3 side = new Vec3(Math.cos(yaw), 0, Math.sin(yaw));
            Vec3 direction = player.getLookAngle().scale(player.zza).add(side.scale(player.xxa));
            if (isJumpInputDown()) direction = direction.add(0, 1, 0);
            if (isDescendInputDown()) direction = direction.add(0, -1, 0);
            Vec3 desired = direction.lengthSqr() > 1 ? direction.normalize().scale(balance.swimSpeed()) : direction.scale(balance.swimSpeed());
            velocity = getDeltaMovement().lerp(desired, balance.swimBlend());
        } else {
            velocity = accelerateHorizontal(player, motion.speed());
            velocity = new Vec3(velocity.x, onGround() && isJumpInputDown() ? balance.jumpVelocity() : velocity.y - motion.gravity(), velocity.z);
        }
        moveWithVelocity(velocity);
        setXRot(Mth.rotLerp(0.2F, getXRot(), (float) -Math.toDegrees(Math.atan2(velocity.y, velocity.horizontalDistance()))));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "movement", 0, state -> state.setAndContinue(SWIM)));
    }

    @Override
    public float modifyRiderDamage(DamageSource source, float amount) {
        return source.is(DamageTypeTags.IS_FIRE) ? 0 : super.modifyRiderDamage(source, amount);
    }

    @Override
    public double getPassengersRidingOffset() {
        return super.getPassengersRidingOffset() + balance.riderOffset();
    }

    @Override
    public boolean tiltsWithMovement() {
        return true;
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
