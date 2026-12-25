package org.confluence.mod.common.entity.projectile;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import org.confluence.lib.common.LibAttributes;
import org.confluence.lib.common.LibDamageTypes;
import org.confluence.lib.util.LibEntityUtils;
import org.confluence.lib.util.LibEntityUtils.TargetPolicy;
import org.confluence.lib.util.LibEntityUtils.WeaponTargeting;
import org.confluence.lib.util.LibMathUtils;
import org.confluence.mod.common.init.entity.ModEntities;
import org.confluence.mod.common.item.common.FlyingKnifeItem;
import org.confluence.mod.mixed.Immunity;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.Comparator;

/// 按住使用键时飞向准星指向的目标点，抵达后悬停，松手收回。
public final class FlyingKnifeProjectile extends Projectile implements GeoEntity, Immunity {
    private static final EntityDataAccessor<Boolean> SPINNING = SynchedEntityData.defineId(FlyingKnifeProjectile.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> HOVERING = SynchedEntityData.defineId(FlyingKnifeProjectile.class, EntityDataSerializers.BOOLEAN);
    private static final WeaponTargeting TARGETING = new WeaponTargeting(TargetPolicy.ENEMY_FACTION);
    private static final double REACH = 32;
    private static final double MAX_DISTANCE = 48;
    private static final double SPEED = 2.5;
    /// 仅供悬停时调整刀尖朝向，按刀身到敌怪受击框的距离计算。
    private static final double FOCUS_RANGE = 2.0;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private ItemStack weapon = ItemStack.EMPTY;
    private float damage;
    private boolean returning;
    private int spinTicks;
    private @Nullable Entity focusTarget;
    private @Nullable Vec3 clientDestination;
    private float clientYaw;
    private float clientPitch;
    private float previousHover;
    private float hover;

    public FlyingKnifeProjectile(EntityType<? extends FlyingKnifeProjectile> type, Level level) {
        super(type, level);
    }

    /// 仅由服务端抛出，同一玩家的飞刀收回前不能再次投掷。
    public static boolean launch(Player player) {
        Level level = player.level();
        if (!level.getEntitiesOfClass(FlyingKnifeProjectile.class, player.getBoundingBox().inflate(MAX_DISTANCE),
                knife -> knife.getOwner() == player).isEmpty()) return false;
        FlyingKnifeProjectile knife = new FlyingKnifeProjectile(ModEntities.FLYING_KNIFE.get(), level);
        knife.setOwner(player);
        knife.weapon = player.getMainHandItem();
        knife.damage = FlyingKnifeItem.DAMAGE * (float) player.getAttributeValue(LibAttributes.getAttackDamage());
        knife.setPos(player.getEyePosition());
        knife.setDeltaMovement(player.getLookAngle().scale(SPEED));
        knife.setRot(player.getYRot(), player.getXRot());
        if (!level.addFreshEntity(knife)) return false;
        level.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_THROW.value(), SoundSource.PLAYERS, 0.6F, 1.35F);
        return true;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (clientDestination != null) {
                // 位置与朝向在同一刻更新，保留上一刻的角度用于帧间插值。
                setPos(clientDestination);
                setRot(clientYaw, clientPitch);
                this.clientDestination = null;
            }
            this.previousHover = hover;
            this.hover = Mth.approach(hover, entityData.get(HOVERING) ? 1.0F : 0.0F, 0.25F);
            return;
        }
        if (!(getOwner() instanceof Player owner) || !owner.isAlive() || owner.isSpectator() || owner.level() != level()
                || distanceToSqr(owner) > MAX_DISTANCE * MAX_DISTANCE || tickCount > FlyingKnifeItem.CHANNEL_TICKS + 60) {
            discard();
            return;
        }
        if (tickCount >= FlyingKnifeItem.CHANNEL_TICKS || !owner.isUsingItem() || owner.getUseItem() != weapon) {
            this.returning = true;
        }
        Vec3 start = position();
        Vec3 motion = getDeltaMovement();
        if (returning && tickCount > 5) {
            // 回收时允许穿墙。用整段轨迹检测投掷者，避免高速越过收回点。
            Vec3 home = owner.getBoundingBox().getCenter();
            motion = motion.lerp(home.subtract(start).normalize().scale(SPEED * 1.25), 0.42);
            if (owner.getBoundingBox().inflate(0.35).contains(start)
                    || owner.getBoundingBox().inflate(0.35).clip(start, start.add(motion)).isPresent()) {
                discard();
                return;
            }
            setPos(start.add(motion));
        } else {
            motion = fly(owner, start, motion);
        }
        setDeltaMovement(motion);
        boolean spinning = returning || spinTicks > 0;
        boolean moving = motion.lengthSqr() > 1.0E-8;
        if (moving) {
            this.focusTarget = null;
            face(motion, owner);
        }
        entityData.set(SPINNING, spinning);
        entityData.set(HOVERING, !spinning && !moving);
        hitAlongPath(owner, start, position());
    }

    @Override
    public void lerpMotion(double x, double y, double z) {
        // 原版射弹会用首个速度包反推角度，符号与飞刀使用的实体视线相反。
        setDeltaMovement(x, y, z);
    }

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps) {
        this.clientDestination = new Vec3(x, y, z);
        this.clientYaw = yaw;
        this.clientPitch = pitch;
    }

    public float getHoverAmount(float partialTick) {
        return Mth.lerp(partialTick, previousHover, hover);
    }

    public boolean isSpinning() {
        return entityData.get(SPINNING);
    }

    @Override
    public Type confluence$getImmunityType() {
        return Type.LOCAL;
    }

    @Override
    public int confluence$getImmunityDuration(DamageSource source) {
        return FlyingKnifeItem.HIT_INTERVAL;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {}

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(SPINNING, false);
        builder.define(HOVERING, false);
    }

    private Vec3 fly(Player owner, Vec3 start, Vec3 motion) {
        if (spinTicks > 0) this.spinTicks--;
        Vec3 end;
        HitResult arrival = null;
        if (returning) {
            end = start.add(motion);
        } else {
            EntityHitResult entityHit = TARGETING.viewTarget(owner, REACH);
            HitResult aim = entityHit != null ? entityHit : owner.pick(REACH, 1.0F, false);
            Vec3 target = aim.getLocation();
            if (aim instanceof BlockHitResult block && block.getType() == HitResult.Type.BLOCK) {
                Vec3 normal = Vec3.atLowerCornerOf(block.getDirection().getNormal());
                target = target.add(normal.scale(getBbWidth() * 0.5));
            }
            Vec3 offset = target.subtract(start);
            if (offset.lengthSqr() <= SPEED * SPEED) {
                end = target;
                arrival = aim;
            } else {
                // 正常飞行直达准星，只有撞墙反弹时才保留反射速度。
                Vec3 step = offset.normalize().scale(SPEED);
                end = start.add(spinTicks > 0 ? motion.lerp(step, 0.48) : step);
            }
        }

        // 到达目标前仍检查整段路径，拐弯时不能隔墙吸附。
        BlockHitResult hit = level().clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (hit.getType() == HitResult.Type.BLOCK) {
            Vec3 normal = Vec3.atLowerCornerOf(hit.getDirection().getNormal());
            setPos(hit.getLocation().add(normal.scale(0.01)));
            this.spinTicks = 4;
            Vec3 movement = end.subtract(start);
            return movement.subtract(normal.scale(2 * movement.dot(normal)));
        }
        setPos(end);
        if (arrival == null) return end.subtract(start);
        this.spinTicks = 0;
        this.focusTarget = arrival instanceof EntityHitResult hitEntity ? hitEntity.getEntity() : nearbyEnemy(owner);
        Vec3 focus = focusTarget == null ? arrival.getLocation() : focusTarget.getBoundingBox().getCenter();
        Vec3 direction = focus.subtract(end);
        if (direction.lengthSqr() < 1.0E-8) {
            // 空中没有目标时沿视线向前，不能沿用上一段横移的朝向。
            setRot(owner.getYRot(), owner.getXRot());
        } else {
            face(direction, owner);
        }
        return Vec3.ZERO;
    }

    private @Nullable Entity nearbyEnemy(Player owner) {
        if (focusTarget != null && TARGETING.canKeep(owner, focusTarget) && canFocus(focusTarget))
            return focusTarget;
        return LibEntityUtils.nearest(TARGETING.hitTargets(level(), this, owner, getBoundingBox().inflate(FOCUS_RANGE), this::canFocus),
                Entity::isPickable, Comparator.comparingDouble(target -> target.getBoundingBox().distanceToSqr(position())));
    }

    private boolean canFocus(Entity target) {
        return target.getBoundingBox().distanceToSqr(position()) <= FOCUS_RANGE * FOCUS_RANGE
                && LibEntityUtils.hasProjectileLineOfSight(this, target);
    }

    /// 刀尖与实体视线一致，悬停时也能独立于速度更新朝向。
    private void face(Vec3 direction, Player owner) {
        float[] rotation = LibMathUtils.dirToRot(direction, true);
        float yaw = rotation[0];
        if (direction.horizontalDistanceSqr() < 1.0E-8) {
            // 刀尖竖直时偏航只影响刀面，取较近的一面逐渐转向投掷者。
            float side = Mth.wrapDegrees(getYRot() - owner.getYRot()) >= 0 ? 90.0F : -90.0F;
            yaw = Mth.approachDegrees(getYRot(), owner.getYRot() + side, 22.5F);
        }
        setRot(yaw, rotation[1]);
    }

    private void hitAlongPath(Player owner, Vec3 start, Vec3 end) {
        double radius = getBbWidth() * 0.5;
        for (Entity raw : LibEntityUtils.queryHitCandidates(level(), this, new AABB(start, end).inflate(radius),
                candidate -> LibEntityUtils.canHit(owner, candidate))) {
            AABB box = raw.getBoundingBox().inflate(radius);
            if (!box.contains(start) && box.clip(start, end).isEmpty()) continue;
            LivingEntity target = LibEntityUtils.logicalLivingTarget(raw);
            if (target == null) continue;
            DamageSource source = LibDamageTypes.of(level(), LibDamageTypes.SWORD_PROJECTILE, this, owner);
            if (Immunity.hurt(this, raw, target, source, damage)) {
                target.knockback(0.75, start.x - target.getX(), start.z - target.getZ());
            }
        }
    }
}
