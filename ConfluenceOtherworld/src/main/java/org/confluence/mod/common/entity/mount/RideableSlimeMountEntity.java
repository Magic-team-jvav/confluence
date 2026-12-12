package org.confluence.mod.common.entity.mount;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.confluence.lib.common.LibAttributes;
import org.confluence.lib.common.LibDamageTypes;
import org.confluence.lib.util.LibEntityUtils;
import org.confluence.mod.util.PrefixUtils;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public final class RideableSlimeMountEntity extends AbstractMountEntity implements GeoEntity {
    /// 跳起和踩中敌人后弹起用同一个速度。extraSafeFall 是骑手能多摔多少格而不受伤。
    public record Balance(Motion motion, double jumpVelocity, float stompDamage,
                          float extraSafeFall, double groundedRiderOffset,
                          double airborneRiderOffset) {}

    private final Balance balance;
    private static final EntityDataAccessor<Boolean> JUMPING = SynchedEntityData.defineId(RideableSlimeMountEntity.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation JUMP = RawAnimation.begin().thenPlay("jump");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("move.walk");

    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
    private boolean groundStateInitialized;
    private boolean wasOnGround;
    private int movingTicks;
    private int airborneTicks;

    public RideableSlimeMountEntity(EntityType<? extends RideableSlimeMountEntity> type, Level level, Balance balance) {
        super(type, level, balance.motion());
        this.balance = balance;
    }

    @Override
    protected void defineMountSynchedData(SynchedEntityData.Builder builder) {
        builder.define(JUMPING, false);
    }

    @Override
    protected void tickRidden(Player player) {
        standOnFluid(player, true);
        boolean groundedBeforeMove = onGround();
        Vec3 velocity = accelerateHorizontal(player, motion.speed());
        double vertical = groundedBeforeMove ? isJumpInputDown() ? balance.jumpVelocity() * jumpMultiplier(player) : -motion.gravity() : velocity.y - motion.gravity();
        if (isJumpInputDown() && groundedBeforeMove) {
            entityData.set(JUMPING, true);
        }
        if (isInFluidType() && !groundedBeforeMove) {
            vertical = Math.min(0.3, vertical + 0.2);
        }
        vertical = accessoryJumpVelocity(player, vertical, groundedBeforeMove && isJumpInputDown());
        AABB previousBox = getBoundingBox();
        moveWithVelocity(new Vec3(velocity.x, vertical, velocity.z), player, true);
        if (!level().isClientSide && vertical < 0 && !groundedBeforeMove)
            stomp(player, previousBox);
        updateGroundState();
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        // 先从摔落距离扣除安全高度，再由基类处理骑手的摔伤倍率。
        return super.causeFallDamage(Math.max(0, distance - balance.extraSafeFall()), multiplier, source);
    }

    private void updateGroundState() {
        boolean grounded = onGround();
        if (!groundStateInitialized) {
            groundStateInitialized = true;
            wasOnGround = grounded;
            return;
        }
        if (!wasOnGround && grounded) {
            entityData.set(JUMPING, false);
            if (!level().isClientSide) {
                playSound(SoundEvents.SLIME_SQUISH_SMALL, 0.7F, 1.0F);
            }
        } else if (wasOnGround && !grounded) {
            if (!level().isClientSide) {
                playSound(SoundEvents.SLIME_BLOCK_HIT, 0.5F, 1.0F);
            }
        }
        wasOnGround = grounded;
    }

    @Override
    protected void updateRiderPose(Player player) {
        if (getDeltaMovement().horizontalDistanceSqr() > 0.001 && !isJumpInputDown()) {
            movingTicks++;
        } else {
            movingTicks = 0;
        }
        if (entityData.get(JUMPING) && !onGround()) {
            airborneTicks++;
        } else {
            airborneTicks = 0;
        }
    }

    private void stomp(Player player, AABB previousBox) {
        float damage = balance.stompDamage() * (float) PrefixUtils.attributeWithoutHeldItem(player, LibAttributes.getSummonDamage(), player.getMainHandItem());
        DamageSource source = LibDamageTypes.of(level(), LibDamageTypes.SUMMONER, player);
        boolean hit = false;
        for (LivingEntity target : level().getEntitiesOfClass(LivingEntity.class, previousBox.minmax(getBoundingBox()).inflate(0.1),
                target -> LibEntityUtils.canHit(player, target))) {
            double top = target.getBoundingBox().maxY;
            if (previousBox.minY >= top - 0.1 && getY() <= top + 0.1 && target.hurt(source, damage)) {
                hit = true;
                target.knockback(0.5, getX() - target.getX(), getZ() - target.getZ());
            }
        }
        if (hit) {
            Vec3 velocity = getDeltaMovement();
            setDeltaMovement(velocity.x, balance.jumpVelocity(), velocity.z);
            entityData.set(JUMPING, true);
            protectRider();
            player.fallDistance = 0;
            playSound(SoundEvents.SLIME_BLOCK_PLACE, 0.5F, 2.0F);
        }
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity entity, EntityDimensions dimensions, float partialTick) {
        double base = super.getPassengerAttachmentPoint(entity, dimensions, partialTick).y;
        if (!entityData.get(JUMPING)) {
            double phase = (Math.cos(movingTicks * 0.6) - 1.0) * 0.3;
            return new Vec3(0.0, base + balance.groundedRiderOffset() + Math.sin(phase) * 0.6, 0.0);
        }
        double phase = Math.min(airborneTicks * 0.5, Math.PI);
        return new Vec3(0.0, base + balance.airborneRiderOffset() + Math.sin(phase) * 0.5, 0.0);
    }

    @Override
    protected void playEnterSound() {
        playSound(SoundEvents.SLIME_BLOCK_FALL, 0.5F, 1.0F);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "movement", 0, state -> {
            if (entityData.get(JUMPING) && airborneTicks < 20) {
                return state.setAndContinue(JUMP);
            }
            if (getDeltaMovement().horizontalDistanceSqr() > 0.001) {
                return state.setAndContinue(WALK);
            }
            return PlayState.STOP;
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animationCache;
    }
}
