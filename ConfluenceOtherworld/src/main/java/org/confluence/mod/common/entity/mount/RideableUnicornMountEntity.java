package org.confluence.mod.common.entity.mount;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.confluence.lib.common.LibAttributes;
import org.confluence.lib.common.LibDamageTypes;
import org.confluence.lib.util.LibEntityUtils;
import org.confluence.mod.util.PrefixUtils;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public class RideableUnicornMountEntity extends AbstractMountEntity implements GeoEntity {
    /// 跑得比 chargeSpeed 快时才能撞伤敌人。转向和侧倾参数只影响模型。
    public record Balance(Motion motion, double jumpVelocity, double extraJumpVelocity,
                          double chargeSpeed, float damage,
                          float bodyTurnBlend, float maxBodyTurn, float maxHeadTurn,
                          float bankBlend, float bankPerTurn) {}

    private final Balance balance;
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("mount.idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation RUN = RawAnimation.begin().thenLoop("running");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private boolean jumpQueued;
    private boolean extraJump = true;
    /// 仅客户端模型姿态使用，不参与移动、碰撞和骑手朝向计算。
    private boolean renderPoseInitialized;
    private float renderBodyYaw;
    private float previousRenderBodyYaw;
    private float renderBank;
    private float previousRenderBank;

    public RideableUnicornMountEntity(EntityType<? extends RideableUnicornMountEntity> type, Level level, Balance balance) {
        super(type, level, balance.motion());
        this.balance = balance;
    }

    @Override
    protected void onJumpInputChanged(Player player, boolean jumping) {
        if (jumping) jumpQueued = true;
    }

    @Override
    protected void tickRidden(Player player) {
        standOnFluid(player, false);
        if (onGround()) extraJump = true;
        Vec3 velocity = accelerateHorizontal(player, motion.speed());
        double vertical = onGround() ? -motion.gravity() : velocity.y - motion.gravity();
        boolean nativeJump = false;
        if (jumpQueued) {
            if (onGround()) {
                vertical = balance.jumpVelocity() * jumpMultiplier(player);
                nativeJump = true;
            }
            else if (extraJump) {
                vertical = balance.extraJumpVelocity() * jumpMultiplier(player);
                extraJump = false;
                nativeJump = true;
            }
            jumpQueued = false;
        }
        vertical = accessoryJumpVelocity(player, vertical, nativeJump);
        var previousBox = getBoundingBox();
        moveWithVelocity(new Vec3(velocity.x, vertical, velocity.z), player, false);
        if (player instanceof ServerPlayer owner && velocity.horizontalDistanceSqr() > balance.chargeSpeed() * balance.chargeSpeed()) {
            owner.serverLevel().sendParticles(ParticleTypes.END_ROD, getX(), getY() + 0.3, getZ(), 1, 0.25, 0.15, 0.25, 0.01);
            float damage = (float) (balance.damage() * PrefixUtils.attributeWithoutHeldItem(owner, LibAttributes.getSummonDamage(), owner.getMainHandItem()));
            DamageSource source = LibDamageTypes.of(level(), LibDamageTypes.SUMMONER, owner);
            for (LivingEntity target : level().getEntitiesOfClass(LivingEntity.class, previousBox.minmax(getBoundingBox()).inflate(0.2),
                    target -> LibEntityUtils.canHit(player, target))) {
                if (target.hurt(source, damage)) {
                    protectRider();
                    target.knockback(0.6, -velocity.x, -velocity.z);
                }
            }
        }
    }

    /// 身体沿最短角度跟随骑手，奔跑转向时轻微侧倾；实际操控仍即时响应。
    @Override
    protected void updateRiderPose(Player player) {
        if (!level().isClientSide) return;
        if (!renderPoseInitialized) {
            renderPoseInitialized = true;
            renderBodyYaw = player.getYRot();
        }
        previousRenderBodyYaw = renderBodyYaw;
        previousRenderBank = renderBank;
        float turn = Mth.clamp(Mth.wrapDegrees(player.getYRot() - renderBodyYaw) * balance.bodyTurnBlend(), -balance.maxBodyTurn(), balance.maxBodyTurn());
        renderBodyYaw = Mth.wrapDegrees(renderBodyYaw + turn);
        float speed = (float) Mth.clamp(getDeltaMovement().horizontalDistanceSqr() / (motion.speed() * motion.speed()), 0.0, 1.0);
        float targetBank = -turn * balance.bankPerTurn() * speed;
        renderBank = Mth.lerp(balance.bankBlend(), renderBank, targetBank);
    }

    public float getRenderBodyYaw(float partialTick) {
        return renderPoseInitialized ? Mth.rotLerp(partialTick, previousRenderBodyYaw, renderBodyYaw) : getYRot();
    }

    public float getRenderBank(float partialTick) {
        return Mth.lerp(partialTick, previousRenderBank, renderBank);
    }

    /// 头先看向骑手视角，身体随后跟上；限制偏转以免头部扭到背后。
    public float getRenderHeadYaw(float partialTick) {
        return getFirstPassenger() instanceof Player player
                ? Mth.clamp(Mth.wrapDegrees(player.getViewYRot(partialTick) - getRenderBodyYaw(partialTick)), -balance.maxHeadTurn(), balance.maxHeadTurn())
                : 0;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "movement", 5, state -> {
            double speed = getDeltaMovement().horizontalDistanceSqr();
            if (speed < 0.0001) return state.setAndContinue(IDLE);
            return state.setAndContinue(speed > 0.16 ? RUN : WALK);
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
