package org.confluence.mod.common.entity.mount;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForgeMod;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public final class RideableBeeMountEntity extends AbstractMountEntity implements GeoEntity {
    /// flightTicks 是满体力能飞的刻数，restTicks 是落地后完全恢复需要的刻数。
    /// 蜜蜂移动时骑手坐低，停下后坐高。lowerTicks 和 raiseTicks 控制这两个动作要多久。
    public record Balance(Motion motion, double flightSpeed, double verticalSpeed, double lift,
                          int flightTicks, int restTicks,
                          double movingRiderOffset, double stoppedRiderOffset, int lowerTicks,
                          int raiseTicks) {}

    private final Balance balance;
    private static final EntityDataAccessor<Integer> FLIGHT_ENERGY = SynchedEntityData.defineId(RideableBeeMountEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> ASCENDING = SynchedEntityData.defineId(RideableBeeMountEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> FATIGUE = SynchedEntityData.defineId(RideableBeeMountEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> MAX_ENERGY = SynchedEntityData.defineId(RideableBeeMountEntity.class, EntityDataSerializers.INT);
    private static final RawAnimation WING = RawAnimation.begin().thenLoop("wing");
    private static final RawAnimation FLY = RawAnimation.begin().thenLoop("move.fly");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("move.walk");
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("misc.idle");

    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
    private int movingTicks;
    private int stoppedTicks;
    private boolean moving;

    public RideableBeeMountEntity(EntityType<? extends RideableBeeMountEntity> type, Level level, Balance balance) {
        super(type, level, balance.motion());
        this.balance = balance;
    }

    @Override
    protected void defineMountSynchedData(SynchedEntityData.Builder builder) {
        builder.define(FLIGHT_ENERGY, 0);
        builder.define(ASCENDING, false);
        builder.define(FATIGUE, 0.0F);
        builder.define(MAX_ENERGY, 0);
    }

    @Override
    public boolean canSummon(Player player) {
        if (!player.isInFluidType()) return true;
        var fluid = level().getFluidState(player.blockPosition());
        return player.getEyeInFluidType() == NeoForgeMod.EMPTY_TYPE.value() && player.canStandOnFluid(fluid)
                && level().getFluidState(player.blockPosition().above()).isEmpty()
                && player.getY() >= player.blockPosition().getY() + fluid.getHeight(level(), player.blockPosition()) - 0.4;
    }

    @Override
    protected void onInitialized(Player player) {
        int duration = (int) Math.ceil(balance.flightTicks() * jumpMultiplier(player));
        for (int index = 0; index < 5; index++) {
            var jump = accessoryJump(player, index);
            duration += jump.getB() + (int) Math.ceil(jump.getA() / 0.08F);
        }
        entityData.set(MAX_ENERGY, duration);
        entityData.set(FLIGHT_ENERGY, player.onGround() ? duration : duration / 2);
    }

    @Override
    protected void tickRidden(Player player) {
        boolean fluidGround = standOnFluid(player, false);
        if (isInFluidType() && !fluidGround) {
            if (!level().isClientSide) {
                player.stopRiding();
                discard();
            }
            return;
        }

        boolean grounded = onGround() || fluidGround;
        float fatigue = entityData.get(FATIGUE);
        int energy = flightEnergy();
        int maximum = maximumFlightEnergy();
        int reserve = Math.min(maximum, balance.flightTicks() / 2);
        if (grounded) {
            int remainingRest = Math.round(fatigue * balance.restTicks());
            fatigue = remainingRest > 0 ? (remainingRest - 1) / (float) balance.restTicks() : 0;
            // 一落地就能再飞一段，剩下的体力要在地面休息才能恢复。
            energy = maximum - Math.round(fatigue * reserve);
        } else {
            if (energy > 0) energy--;
            if (energy < reserve) {
                float exhausted = 1.0F - energy / (float) reserve;
                if (exhausted > fatigue) fatigue = exhausted;
            }
        }
        entityData.set(FLIGHT_ENERGY, energy);
        entityData.set(FATIGUE, fatigue);
        double speed = grounded ? motion.speed() : balance.flightSpeed() * (1.0 - fatigue * 0.5);
        Vec3 velocity = accelerateHorizontal(player, speed);

        double vertical = velocity.y;
        if (isDescendInputDown() && !grounded) {
            vertical = Math.max(-balance.verticalSpeed() * 2, vertical - motion.gravity() * 2);
        } else if (energy == 0) {
            // 体力耗尽后，即使按住跳跃也只能滑降。
            vertical = Math.max(-balance.verticalSpeed(), Math.min(0, vertical) - motion.gravity());
        } else if (isJumpInputDown()) {
            vertical = Math.min(balance.verticalSpeed() * (1 - fatigue) - fatigue * 0.06, vertical + balance.lift());
        } else {
            vertical = grounded ? -motion.gravity() : -fatigue * balance.verticalSpeed();
        }

        moveWithVelocity(new Vec3(velocity.x, vertical, velocity.z), player, false);
        if (!level().isClientSide) entityData.set(ASCENDING, !onGround() && energy > 0);
        if (!level().isClientSide && isAscending() && (tickCount & 1) == 0) {
            playSound(SoundEvents.BEEHIVE_WORK, 0.5F, 2.0F);
        }
    }

    @Override
    protected void updateRiderPose(Player player) {
        moving = getDeltaMovement().horizontalDistanceSqr() > 0.001;
        if (moving && !isJumpInputDown()) {
            movingTicks++;
            stoppedTicks = 0;
        } else {
            movingTicks = 0;
            stoppedTicks++;
        }
    }

    public int flightEnergy() {
        return entityData.get(FLIGHT_ENERGY);
    }

    public int maximumFlightEnergy() {
        return entityData.get(MAX_ENERGY);
    }

    public boolean isAscending() {
        return entityData.get(ASCENDING);
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity entity, EntityDimensions dimensions, float partialTick) {
        double offset = moving && !isJumpInputDown()
                ? Mth.lerp(Math.min(movingTicks / (double) balance.lowerTicks(), 1.0), balance.stoppedRiderOffset(), balance.movingRiderOffset())
                : Mth.lerp(Math.min(stoppedTicks / (double) balance.raiseTicks(), 1.0), balance.movingRiderOffset(), balance.stoppedRiderOffset());
        return super.getPassengerAttachmentPoint(entity, dimensions, partialTick).add(0.0, offset, 0.0);
    }

    @Override
    protected void playEnterSound() {
        playSound(SoundEvents.BEEHIVE_EXIT, 1.0F, 1.0F);
    }

    @Override
    protected void playExitSound() {
        playSound(SoundEvents.BEEHIVE_ENTER, 1.0F, 1.0F);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "wings", 2,
                        state -> isAscending() ? state.setAndContinue(WING) : PlayState.STOP),
                new AnimationController<>(this, "movement", 10, state -> {
                    if (moving) {
                        return state.setAndContinue(onGround() ? WALK : FLY);
                    }
                    return state.setAndContinue(IDLE);
                }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animationCache;
    }
}
