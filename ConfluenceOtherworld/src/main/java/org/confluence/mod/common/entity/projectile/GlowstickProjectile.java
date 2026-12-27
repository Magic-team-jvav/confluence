package org.confluence.mod.common.entity.projectile;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.confluence.lib.util.LibMathUtils;
import org.confluence.mod.common.init.entity.ModEntities;
import org.confluence.mod.common.init.item.ConsumableItems;
import org.confluence.mod.common.item.common.GlowstickItem;
import org.confluence.mod.common.item.common.GlowstickItem.Kind;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public final class GlowstickProjectile extends ThrowableItemProjectile {
    /// 棒心与碰撞面的间距，单位为格，避免反弹后立即再次撞上同一面。
    private static final double SURFACE_OFFSET = 0.07;
    private static final float GRAVITY = 0.1125F;
    private static final int TRAIL_LENGTH = 8;
    private static final int LIFETIME = 300 * 20;
    private static final int SPELUNKER_LIFETIME = 120 * 20;

    private final List<Vec3> trail = new ArrayList<>();
    /// 碰撞前已用掉的时间所对应的反弹速度分量，仅在本次 super.tick() 内暂存。
    private @Nullable Vec3 deferredVelocity;

    public GlowstickProjectile(EntityType<? extends GlowstickProjectile> type, Level level) {
        super(type, level);
    }

    public GlowstickProjectile(LivingEntity owner) {
        super(ModEntities.GLOWSTICK.get(), owner, owner.level());
    }

    public Kind kind() {
        return getItem().getItem() instanceof GlowstickItem stick ? stick.kind : Kind.NORMAL;
    }

    public List<Vec3> getTrail() {
        return trail;
    }

    @Override
    public void tick() {
        Kind kind = kind();
        if (!level().isClientSide && expired(kind)) {
            discard();
            return;
        }

        if (level().isClientSide && kind == Kind.RAINBOW) {
            if (trail.size() >= TRAIL_LENGTH) trail.removeFirst();
            if (!isNoGravity()) trail.add(position());
            else if (!trail.isEmpty()) trail.removeFirst();
        }

        // 静止时跳过飞行检测，避免在水下持续生成气泡。
        if (isResting()) {
            baseTick();
            if (!level().isClientSide && kind != Kind.FAIRY && !hasSupport(kind)) {
                setNoGravity(false);
                this.hasImpulse = true;
            }
            return;
        }

        super.tick();
        if (deferredVelocity != null) {
            // 原版已对本刻位移施加阻力和重力。补回速度时只计相同的阻力，避免重复施加重力。
            float drag = isInWater() ? 0.8F : 0.99F;
            setDeltaMovement(getDeltaMovement().add(deferredVelocity.scale(drag)));
            this.deferredVelocity = null;
        }
        if (kind == Kind.FAIRY && isNoGravity()) {
            Vec3 drift = getDeltaMovement().scale(0.82);
            setDeltaMovement(drift.lengthSqr() < 0.0001 ? Vec3.ZERO : drift);
        } else if (kind == Kind.BOUNCY) {
            FluidState fluid = level().getFluidState(blockPosition());
            if (!fluid.is(FluidTags.WATER)) return;
            double rise = floatSpeed(fluid);
            Vec3 velocity = getDeltaMovement();
            if (Math.abs(rise) < 0.001 && velocity.horizontalDistanceSqr() < 0.0004) {
                rest(Direction.UP);
            } else {
                setDeltaMovement(velocity.x, rise, velocity.z);
            }
        }
    }

    @Override
    public boolean isPickable() {
        return isAlive() && isResting() && !expired(kind());
    }

    @Override
    public float getPickRadius() {
        return 0.15F;
    }

    @Override
    public boolean canBeHitByProjectile() {
        return false;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    /// 停稳后仅投掷者可右键取回，服务端与准星选取使用同一判定。
    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (!isPickable() || !ownedBy(player)) return InteractionResult.PASS;
        if (!level().isClientSide) {
            ItemEntity drop = spawnAtLocation(getItem().copyWithCount(1));
            if (drop != null) drop.setTarget(player.getUUID());
            discard();
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public boolean isPushedByFluid() {
        return !isNoGravity();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("ProjectileAge", tickCount);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.tickCount = Math.max(0, tag.getInt("ProjectileAge"));
    }

    @Override
    protected Item getDefaultItem() {
        return ConsumableItems.GLOWSTICK.get();
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        return false;
    }

    @Override
    protected double getDefaultGravity() {
        // 原作的重力为 0.2 像素/帧²。按每格 16 像素换算到每秒 20 个游戏刻，重力为 0.2 × (60 / 20)² / 16。
        return tickCount < 2 ? 0 : GRAVITY;
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        Direction face = hit.getDirection();
        Vec3 normal = Vec3.atLowerCornerOf(face.getNormal());
        Vec3 contact = hit.getLocation().add(normal.scale(SURFACE_OFFSET));
        Vec3 start = position();
        Vec3 incoming = getDeltaMovement();
        setPos(contact);
        this.hasImpulse = true;

        Kind kind = kind();
        if (kind == Kind.STICKY) {
            rest(face);
            return;
        }
        if (kind == Kind.FAIRY) {
            // 首次碰撞后离开表面并减速悬停，再次碰撞时直接停下。
            Vec3 lift = face == Direction.DOWN ? new Vec3(0, -0.22, 0) : normal.scale(0.15).add(0, 0.24, 0);
            setDeltaMovement(isNoGravity() ? Vec3.ZERO : lift);
            setNoGravity(true);
            return;
        }
        double bounce = switch (kind) {
            case BOUNCY -> 0.8;
            case RAINBOW -> 0.99;
            default -> 0.2;
        };
        Vec3 velocity = LibMathUtils.relativeScale(incoming, face.getAxis(), -bounce);
        if (face == Direction.UP) {
            double fall = start.y - contact.y;
            double down = Math.max(0, -incoming.y - GRAVITY * 0.5);
            double rebound = Math.sqrt(Math.max(0, down * down + 2 * GRAVITY * fall)) * bounce - GRAVITY * 0.5;
            if (rebound > 0.065) {
                velocity = new Vec3(velocity.x, rebound, velocity.z);
            } else {
                velocity = velocity.multiply(0.82, 0, 0.82);
                if (
                        velocity.horizontalDistanceSqr() < 0.0016
                                && !(kind == Kind.BOUNCY && isInWater())
                ) {
                    rest(face);
                    return;
                }
            }
        }

        // 碰撞检测沿本刻速度做直线投射。用实际命中点算耗时，模型离墙的偏移不计入飞行距离。
        double speedSqr = incoming.lengthSqr();
        double elapsed = speedSqr > 1.0E-12 ? Mth.clamp(hit.getLocation().subtract(start).dot(incoming) / speedSqr, 0.0, 1.0) : 1.0;
        this.deferredVelocity = velocity.scale(elapsed);
        setDeltaMovement(velocity.scale(1.0 - elapsed));
    }

    @Override
    protected void updateRotation() {
        if (!isNoGravity()) super.updateRotation();
    }

    /// 落地、粘附、漂浮或仙灵悬停后才静止。反弹顶点速度很小，仍属于飞行阶段。
    private boolean isResting() {
        return isNoGravity() && getDeltaMovement().lengthSqr() < 1.0E-6;
    }

    private boolean expired(Kind kind) {
        return tickCount >= (kind == Kind.SPELUNKER ? SPELUNKER_LIFETIME : LIFETIME);
    }

    private void rest(Direction face) {
        if (face.getAxis().isHorizontal()) setYRot(-face.toYRot());
        setDeltaMovement(Vec3.ZERO);
        setNoGravity(true);
    }

    private double floatSpeed(FluidState fluid) {
        float height = fluid.getHeight(level(), blockPosition());
        if (height >= 1) return 0.16;
        return Math.min(0.16, blockPosition().getY() + height - SURFACE_OFFSET - getY());
    }

    private boolean hasSupport(Kind kind) {
        if (kind == Kind.BOUNCY) {
            FluidState fluid = level().getFluidState(blockPosition());
            if (fluid.is(FluidTags.WATER)) return Math.abs(floatSpeed(fluid)) < 0.001;
        }
        AABB contact = new AABB(position(), position()).inflate(SURFACE_OFFSET + 0.01);
        return level().getBlockCollisions(this, contact).iterator().hasNext();
    }
}
