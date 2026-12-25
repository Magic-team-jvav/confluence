package org.confluence.mod.common.entity.projectile;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.confluence.lib.util.LibEntityUtils;
import org.confluence.lib.util.LibEntityUtils.TargetPolicy;
import org.confluence.lib.util.LibEntityUtils.WeaponTargeting;
import org.confluence.mod.common.init.armor.ModArmorBonus;
import org.confluence.mod.common.init.entity.ModEntities;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/// 叶绿套装的叶状水晶：悬浮在玩家头顶的自动炮台。
///
/// 只在服务端跟随玩家，客户端坐标由位置同步包驱动；渲染器补偿宿主与水晶的插值位置差，
/// 避免客户端每刻传送与同步包互相拉扯造成的抖动。
/// 第一发每 40 刻按 `LibEntityUtils` 的敌对索敌寻找 29 格内最近且视线通畅的目标；
/// 第二发由 90 格内的敌怪（或 PvP 中的玩家）受伤触发，冷却 50 刻，弹道忽略方块。
public class CrystalLeafEntity extends Projectile implements GeoEntity {
    private static final EntityDataAccessor<Optional<UUID>> DATA_OWNER_UUID =
            SynchedEntityData.defineId(CrystalLeafEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    /// 玩家 UUID 的同步间隔（刻）。
    private static final int OWNER_SYNC_INTERVAL = 20;
    /// 客户端等待主人 UUID 同步的最长刻数。
    private static final int OWNER_SYNC_WAIT_TICKS = 20;
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final WeaponTargeting TARGETING = new WeaponTargeting(TargetPolicy.ENEMY_FACTION);
    /// 第一发索敌半径（格）。
    private static final double PRIMARY_RANGE = 29.0;
    /// 第一发冷却（刻，0.67 秒）。
    private static final int PRIMARY_COOLDOWN_TICKS = 40;
    /// 第二发索敌半径（格）。
    private static final double SECONDARY_RANGE = 90.0;
    /// 第二发冷却（刻，0.83 秒）。
    private static final int SECONDARY_COOLDOWN_TICKS = 50;
    /// 水晶中心相对玩家脚底的高度（玩家身高 + 1 格）。
    private static final double CENTER_ABOVE_HEAD = 1.0;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int primaryCooldown;
    private int secondaryCooldown;

    public CrystalLeafEntity(EntityType<? extends CrystalLeafEntity> type, Level level) {
        super(type, level);
        setNoGravity(true);
        setInvulnerable(true);
        this.noPhysics = true;
    }

    public CrystalLeafEntity(Player owner) {
        this(ModEntities.CRYSTAL_LEAF.get(), owner.level());
        setOwner(owner);
        entityData.set(DATA_OWNER_UUID, Optional.of(owner.getUUID()));
        setPos(owner.position());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_OWNER_UUID, Optional.empty());
    }

    /// 是否属于指定玩家（服务端与客户端都能判定，不依赖 `Projectile` 的 owner 缓存）。
    public boolean isOwnedBy(Player player) {
        return entityData.get(DATA_OWNER_UUID).map(uuid -> uuid.equals(player.getUUID())).orElse(false);
    }

    /// 当前水晶跟随的玩家；玩家不在本世界时返回 `null`。
    public @Nullable Player getFollowingPlayer() {
        UUID uuid = entityData.get(DATA_OWNER_UUID).orElse(null);
        if (uuid == null) return null;
        for (Player candidate : level().players()) {
            if (candidate.getUUID().equals(uuid)) return candidate;
        }
        return null;
    }

    /// 水晶的视觉中心；索敌与发射弹幕都以它为准。
    public Vec3 getCrystalCenter() {
        Player owner = getFollowingPlayer();
        return owner == null ? position() : getCrystalCenter(owner);
    }

    private static Vec3 getCrystalCenter(Player owner) {
        return owner.position().add(0, owner.getBbHeight() + CENTER_ABOVE_HEAD, 0);
    }

    @Override
    public void baseTick() {
        Player owner = getFollowingPlayer();
        if (owner == null) {
            // 客户端首 tick 可能还没收到主人 UUID 的同步数据：先等等，别把自己销毁掉。
            if (level().isClientSide && tickCount < OWNER_SYNC_WAIT_TICKS) return;
            discard();
            return;
        }
        if (owner.isRemoved() || owner.isDeadOrDying()) {
            discard();
            return;
        }
        if (!level().isClientSide && !ModArmorBonus.hasType(owner, ModArmorBonus.CHLOROPHYTE$CRYSTAL_LEAF)) {
            discard();
            return;
        }
        if (!level().isClientSide && tickCount % OWNER_SYNC_INTERVAL == 0) {
            entityData.set(DATA_OWNER_UUID, Optional.of(owner.getUUID()));
        }

        setDeltaMovement(Vec3.ZERO);
        if (!level().isClientSide) {
            // 只让服务端跟随宿主；客户端坐标由位置同步包驱动，渲染器再对齐到宿主。
            setPos(owner.position());
            setYRot(owner.yBodyRot);
            if (primaryCooldown > 0) --this.primaryCooldown;
            if (secondaryCooldown > 0) --this.secondaryCooldown;
            if (primaryCooldown <= 0 && owner instanceof ServerPlayer player && tryPrimaryShot(player)) {
                this.primaryCooldown = PRIMARY_COOLDOWN_TICKS;
            }
        }
    }

    /// 第一发：使用 `LibEntityUtils` 的敌对阵营索敌，寻找 29 格内最近且视线通畅的目标。
    private boolean tryPrimaryShot(ServerPlayer owner) {
        Vec3 center = getCrystalCenter(owner);
        AABB search = AABB.ofSize(center, PRIMARY_RANGE * 2, PRIMARY_RANGE * 2, PRIMARY_RANGE * 2);
        List<Entity> candidates = TARGETING.hitTargets(level(), this, owner, search, candidate -> {
            double distanceSqr = candidate.getBoundingBox().getCenter().distanceToSqr(center);
            return distanceSqr <= PRIMARY_RANGE * PRIMARY_RANGE && hasClearLineOfSight(center, candidate);
        });
        Entity target = LibEntityUtils.nearest(candidates, candidate -> true,
                Comparator.comparingDouble((Entity candidate) -> center.distanceToSqr(candidate.getBoundingBox().getCenter()))
                        .thenComparingInt(Entity::getId));
        return target != null && fireShot(owner, target, center);
    }

    /// 第二发：由受伤事件调用；目标需在 90 格内，弹道可穿方块，不做追踪。
    public void trySecondaryShot(LivingEntity target) {
        if (level().isClientSide || secondaryCooldown > 0 || !target.isAlive()) return;
        Player owner = getFollowingPlayer();
        if (!(owner instanceof ServerPlayer player) || target == player) return;
        if (!ModArmorBonus.hasType(player, ModArmorBonus.CHLOROPHYTE$CRYSTAL_LEAF)) return;
        if (target instanceof Player other) {
            if (other.isCreative() || other.isSpectator() || !LibEntityUtils.canHit(player, target)) return;
        } else if (!TARGETING.canAcquire(player, target)) {
            return;
        }
        Vec3 center = getCrystalCenter(player);
        if (target.getBoundingBox().getCenter().distanceToSqr(center) > SECONDARY_RANGE * SECONDARY_RANGE) return;
        if (fireShot(player, target, center)) {
            this.secondaryCooldown = SECONDARY_COOLDOWN_TICKS;
        }
    }

    private boolean fireShot(ServerPlayer owner, Entity target, Vec3 center) {
        Vec3 aim = target.getBoundingBox().getCenter().subtract(center);
        if (aim.lengthSqr() < 1.0E-6) return false;
        level().addFreshEntity(new CrystalLeafShot(owner, center, aim));
        return true;
    }

    private boolean hasClearLineOfSight(Vec3 from, Entity target) {
        Vec3 to = target.getBoundingBox().getCenter();
        return level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(3.0, 4.5, 3.0);
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "idle", 0, state -> state.setAndContinue(IDLE)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
