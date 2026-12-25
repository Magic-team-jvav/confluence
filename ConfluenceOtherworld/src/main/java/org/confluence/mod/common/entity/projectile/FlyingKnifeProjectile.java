package org.confluence.mod.common.entity.projectile;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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
import org.confluence.mod.common.init.entity.ModEntities;
import org.confluence.mod.common.item.common.FlyingKnifeItem;
import org.confluence.mod.mixed.Immunity;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

/// 按住使用键时飞向准星指向的目标点，抵达后悬停，松手收回。
public final class FlyingKnifeProjectile extends Projectile implements GeoEntity, Immunity {
    private static final EntityDataAccessor<Boolean> SPINNING = SynchedEntityData.defineId(FlyingKnifeProjectile.class, EntityDataSerializers.BOOLEAN);
    private static final WeaponTargeting TARGETING = new WeaponTargeting(TargetPolicy.ENEMY_FACTION);
    private static final double REACH = 32;
    private static final double MAX_DISTANCE = 48;
    private static final double SPEED = 2.5;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private ItemStack weapon = ItemStack.EMPTY;
    private float damage;
    private boolean returning;
    private int spinTicks;
    private @Nullable Vec3 clientDestination;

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
        knife.setPos(player.getEyePosition().add(0, -0.15, 0));
        knife.setDeltaMovement(player.getLookAngle().scale(SPEED * 0.85));
        knife.updateRotation();
        if (!level.addFreshEntity(knife)) return false;
        level.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_THROW.value(), SoundSource.PLAYERS, 0.6F, 1.35F);
        return true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(SPINNING, false);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (clientDestination != null) {
                setPos(clientDestination);
                this.clientDestination = null;
            }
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
        if (motion.lengthSqr() > 1.0E-8) updateRotation();
        entityData.set(SPINNING, returning || spinTicks > 0);
        hitAlongPath(owner, start, position());
    }

    private Vec3 fly(Player owner, Vec3 start, Vec3 motion) {
        if (spinTicks > 0) this.spinTicks--;
        Vec3 end;
        boolean arriving = false;
        if (returning) {
            end = start.add(motion);
        } else {
            Vec3 target = targetPoint(owner);
            Vec3 offset = target.subtract(start);
            // 最后一刻只走到目标点，避免越过准星后反复掉头。
            arriving = offset.lengthSqr() <= SPEED * SPEED;
            end = arriving ? target : start.add(motion.lerp(offset.normalize().scale(SPEED), 0.48));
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
        if (!arriving) return end.subtract(start);
        this.spinTicks = 0;
        return Vec3.ZERO;
    }

    private Vec3 targetPoint(Player player) {
        EntityHitResult entityHit = TARGETING.viewTarget(player, REACH);
        if (entityHit != null) return entityHit.getLocation();
        HitResult hit = player.pick(REACH, 1.0F, false);
        if (hit instanceof BlockHitResult block && block.getType() == HitResult.Type.BLOCK) {
            // 瞄准方块时刀身停在表面外侧，避免把目标面当成反弹障碍。
            Vec3 normal = Vec3.atLowerCornerOf(block.getDirection().getNormal());
            return block.getLocation().add(normal.scale(getBbWidth() * 0.5));
        }
        return hit.getLocation();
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

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps) {
        this.clientDestination = new Vec3(x, y, z);
        setRot(yaw, pitch);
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
}
