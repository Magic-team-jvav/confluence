package org.confluence.mod.common.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.confluence.mod.common.init.entity.ModEntities;
import org.confluence.mod.common.item.gun.GravityGunItem;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/// 被重力枪吸取的下落方块实体；吸取期间会被逐渐拉向视线前方，不会自然下落或还原为方块。
public class GravityGunFallingBlockEntity extends FallingBlockEntity {
    private static final EntityDataAccessor<Optional<UUID>> DATA_HOLDER = SynchedEntityData.defineId(GravityGunFallingBlockEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Boolean> DATA_CAPTURED = SynchedEntityData.defineId(GravityGunFallingBlockEntity.class, EntityDataSerializers.BOOLEAN);
    private static final double HOLD_DISTANCE = 2.0D;
    private static final double HOLD_EYE_OFFSET = -0.1D;
    private static final double PULL_STRENGTH = 8.0D;
    private static final double MAX_PULL_SPEED = 0.35D;
    private static final double CAPTURE_DISTANCE = 0.1D;
    private static final int MAX_LAUNCH_TICKS = 100;
    private final Set<UUID> launchHitEntities = new HashSet<>();
    private @Nullable UUID launchOwner;
    private float launchDamage;
    private boolean launchImpactActive;
    private int launchTicks;

    public GravityGunFallingBlockEntity(EntityType<GravityGunFallingBlockEntity> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_HOLDER, Optional.empty());
        builder.define(DATA_CAPTURED, false);
    }

    @Override
    public void tick() {
        UUID holderId = getHolderUUID();
        if (holderId != null) {
            if (!level().isClientSide) {
                Player holder = level().getPlayerByUUID(holderId);
                if (holder != null && holder.isUsingItem() && holder.getUseItem().getItem() instanceof GravityGunItem) {
                    holdBy(holder);
                } else {
                    setHolder(null);
                    super.tick();
                }
            }
            return;
        }
        AABB launchSweep = launchImpactActive ? getBoundingBox() : null;
        super.tick();
        if (launchSweep != null) tickLaunchImpact(launchSweep);
    }

    /// 每刻按剩余距离逐渐收束到视线前方的吸附点；未吸住时拉近速度按与玩家视点的距离平方反比衰减。
    private void holdBy(Player holder) {
        Vec3 vector = holder.getViewVector(1.0F);
        Vec3 eye = holder.getEyePosition();
        Vec3 holdPoint = eye.add(vector.scale(HOLD_DISTANCE)).add(0.0D, HOLD_EYE_OFFSET, 0.0D);
        Vec3 offset = holdPoint.subtract(position());
        double distance = offset.length();
        boolean captured = isCaptured();
        if (distance > 1.0E-4D) {
            double step;
            if (captured) {
                step = distance;
            } else {
                double forceDistance = position().distanceTo(eye);
                double speed = Math.min(MAX_PULL_SPEED, PULL_STRENGTH / Math.max(1.0D, forceDistance * forceDistance));
                step = Math.min(distance, speed);
            }
            noPhysics = false;
            setDeltaMovement(Vec3.ZERO);
            move(MoverType.SELF, offset.scale(step / distance));
        }
        if (!captured && position().distanceTo(holdPoint) <= CAPTURE_DISTANCE) {
            setCaptured(true);
        }
        setDeltaMovement(Vec3.ZERO);
        setOnGround(false);
        hasImpulse = true;
    }

    public void setHolder(@Nullable Player player) {
        clearLaunchImpact();
        setCaptured(false);
        entityData.set(DATA_HOLDER, Optional.ofNullable(player == null ? null : player.getUUID()));
        if (player != null) this.time = 0;
    }

    public @Nullable UUID getHolderUUID() {
        return entityData.get(DATA_HOLDER).orElse(null);
    }

    private boolean isCaptured() {
        return entityData.get(DATA_CAPTURED);
    }

    private void setCaptured(boolean captured) {
        if (entityData.get(DATA_CAPTURED) != captured) entityData.set(DATA_CAPTURED, captured);
    }

    public void onLaunched(Player player, float damage) {
        clearLaunchImpact();
        launchOwner = player.getUUID();
        launchDamage = damage;
        launchImpactActive = true;
        launchTicks = 0;
        launchHitEntities.clear();
    }

    private void clearLaunchImpact() {
        launchOwner = null;
        launchDamage = 0.0F;
        launchImpactActive = false;
        launchTicks = 0;
        launchHitEntities.clear();
    }

    /// 发射后的实体沿飞行路径检测命中的生物并造成伤害。
    private void tickLaunchImpact(AABB previousBox) {
        if (!launchImpactActive || level().isClientSide) return;
        if (++launchTicks > MAX_LAUNCH_TICKS) {
            clearLaunchImpact();
            return;
        }
        Player owner = launchOwner == null ? null : level().getPlayerByUUID(launchOwner);
        AABB sweep = previousBox.minmax(getBoundingBox()).inflate(0.1D);
        for (LivingEntity living : level().getEntitiesOfClass(LivingEntity.class, sweep, this::canHitLaunchTarget)) {
            launchHitEntities.add(living.getUUID());
            if (owner != null && owner.canAttack(living)) {
                living.hurt(owner.damageSources().playerAttack(owner), launchDamage);
            }
        }
        if (isRemoved() || onGround() || horizontalCollision || verticalCollision) {
            clearLaunchImpact();
        }
    }

    private boolean canHitLaunchTarget(LivingEntity living) {
        if (!living.isAlive() || launchHitEntities.contains(living.getUUID())) return false;
        return launchOwner == null || !launchOwner.equals(living.getUUID());
    }

    public static GravityGunFallingBlockEntity create(Level level, BlockPos pos, BlockState state, @Nullable CompoundTag blockData) {
        BlockState entityState = state.hasProperty(BlockStateProperties.WATERLOGGED)
                ? state.setValue(BlockStateProperties.WATERLOGGED, false)
                : state;
        CompoundTag data = new CompoundTag();
        data.put("BlockState", NbtUtils.writeBlockState(entityState));
        data.putInt("Time", 0);
        GravityGunFallingBlockEntity falling = new GravityGunFallingBlockEntity(ModEntities.GRAVITY_GUN_FALLING_BLOCK.get(), level);
        falling.readAdditionalSaveData(data);
        falling.blockData = blockData;
        falling.blocksBuilding = true;
        falling.setPos(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
        falling.xo = falling.getX();
        falling.yo = falling.getY();
        falling.zo = falling.getZ();
        falling.setStartPos(pos);
        return falling;
    }

    public static GravityGunFallingBlockEntity convert(FallingBlockEntity falling) {
        if (falling instanceof GravityGunFallingBlockEntity held) return held;
        Level level = falling.level();
        CompoundTag data = falling.saveWithoutId(new CompoundTag());
        data.remove("UUID");
        GravityGunFallingBlockEntity held = new GravityGunFallingBlockEntity(ModEntities.GRAVITY_GUN_FALLING_BLOCK.get(), level);
        falling.discard();
        held.load(data);
        held.blocksBuilding = true;
        level.addFreshEntity(held);
        return held;
    }
}
