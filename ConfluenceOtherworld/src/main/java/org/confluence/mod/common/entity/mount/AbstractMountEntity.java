package org.confluence.mod.common.entity.mount;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.Tuple;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.confluence.terra_curio.common.init.TCItems;
import org.confluence.terra_curio.util.TCUtils;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.UUID;


/// 每只坐骑只能由召唤它的玩家骑乘。
public abstract class AbstractMountEntity extends Entity implements OwnableEntity {
    private static final EntityDataAccessor<Optional<UUID>> OWNER = SynchedEntityData.defineId(AbstractMountEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Boolean> JUMP_INPUT = SynchedEntityData.defineId(AbstractMountEntity.class, EntityDataSerializers.BOOLEAN);

    protected final Motion motion;
    private boolean localJumpInput;
    private boolean descendInput;

    private boolean slotBound;
    private boolean exitSoundPlayed;
    private int riderProtectionTicks;
    private int accessoryJumpIndex;
    private int accessoryLiftTicks;
    private float accessoryLift;
    private boolean accessoryJumpHeld;

    protected AbstractMountEntity(EntityType<?> type, Level level, Motion motion) {
        super(type, level);
        this.motion = motion;
    }

    /// 在注册坐骑时填好参数，客户端和服务端创建坐骑时都会用到。
    public static <T extends AbstractMountEntity, B> EntityType.EntityFactory<T> factory(Factory<T, B> factory, B balance) {
        return (type, level) -> factory.create(type, level, balance);
    }

    @Override
    public float maxUpStep() {
        return 1.0F;
    }

    /// 创建实体后由坐骑物品或槽位管理器调用一次。
    public final void initialize(Player owner, boolean slotBound) {
        setOwnerUUID(owner.getUUID());
        this.slotBound = slotBound;
        setPos(owner.getX(), owner.getY(), owner.getZ());
        setOnGround(owner.onGround());
        setDeltaMovement(owner.getDeltaMovement());
        setRot(owner.getYRot(), owner.getXRot() * 0.5F);
        onInitialized(owner);
    }

    protected void onInitialized(Player player) {}

    public boolean canSummon(Player player) {return true;}

    public final boolean isSlotBound() {
        return slotBound;
    }

    public final boolean mountPlayer(Player player) {
        if (level().isClientSide || getOwnerUUID() == null || !getOwnerUUID().equals(player.getUUID())) {
            return false;
        }
        boolean mounted = player.startRiding(this, true);
        if (mounted) {
            playEnterSound();
        }
        return mounted;
    }

    @Override
    protected final void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(OWNER, Optional.empty());
        builder.define(JUMP_INPUT, false);
        defineMountSynchedData(builder);
    }

    protected void defineMountSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    public final @Nullable UUID getOwnerUUID() {
        return entityData.get(OWNER).orElse(null);
    }

    public final void setOwnerUUID(@Nullable UUID owner) {
        entityData.set(OWNER, Optional.ofNullable(owner));
    }

    @Override
    public final @Nullable LivingEntity getOwner() {
        UUID owner = getOwnerUUID();
        if (owner == null) {
            return null;
        }
        Entity passenger = getFirstPassenger();
        if (passenger instanceof LivingEntity living && owner.equals(living.getUUID())) {
            return living;
        }
        return level().getPlayerByUUID(owner);
    }

    @Override
    public @Nullable LivingEntity getControllingPassenger() {
        Entity passenger = getFirstPassenger();
        return passenger instanceof Player player
                && player.getUUID().equals(getOwnerUUID())
                ? player
                : null;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return getPassengers().isEmpty()
                && passenger instanceof Player
                && passenger.getUUID().equals(getOwnerUUID());
    }

    @Override
    public void tick() {
        super.tick();
        if (riderProtectionTicks > 0) riderProtectionTicks--;
        LivingEntity passenger = getControllingPassenger();
        if (!(passenger instanceof Player player)) {
            if (!level().isClientSide) {
                discard();
            }
            return;
        }
        if (!level().isClientSide && (getOwner() == null || !player.isAlive())) {
            discard();
            return;
        }
        // 其他玩家收不到骑手的按键。让他们也计算移动，会把坐骑的速度误清零。
        if (!level().isClientSide || player.isLocalPlayer()) {
            setRot(player.getYRot(), player.getXRot() * 0.5F);
            tickRidden(player);
        }
        updateRiderPose(player);
    }

    /// 更新骑手座高和模型姿势。旁观者也会调用这个方法，所以别在这里移动坐骑。
    protected void updateRiderPose(Player player) {}

    /// 只有服务端和骑手自己的客户端会计算坐骑怎么移动。
    protected abstract void tickRidden(Player player);

    public float modifyRiderDamage(DamageSource source, float amount) {
        if (riderProtectionTicks > 0 && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY))
            return 0;
        return source.is(DamageTypes.FALL) ? amount * motion.fallMultiplier() : amount;
    }

    protected final void protectRider() {riderProtectionTicks = 2;}

    protected final Tuple<Float, Integer> accessoryJump(Player player, int index) {
        return switch (index) {
            case 0 -> new Tuple<>(TCUtils.getValue(player, TCItems.FART), 0);
            case 1 -> TCUtils.getValue(player, TCItems.SAND$STORM);
            case 2 -> TCUtils.getValue(player, TCItems.BLIZZARD);
            case 3 -> new Tuple<>(TCUtils.getValue(player, TCItems.TSUNAMI), 0);
            case 4 -> new Tuple<>(TCUtils.getValue(player, TCItems.CLOUD), 0);
            default -> throw new IllegalArgumentException("Unknown accessory jump: " + index);
        };
    }

    protected final double jumpMultiplier(Player player) {
        return player.getAttributeValue(Attributes.JUMP_STRENGTH)
                / Attributes.JUMP_STRENGTH.value().getDefaultValue();
    }

    protected final double accessoryJumpVelocity(Player player, double vertical, boolean nativeJump) {
        boolean jumping = isJumpInputDown();
        if (onGround()) {
            accessoryJumpIndex = 0;
            accessoryLiftTicks = 0;
        } else if (!nativeJump && jumping && !accessoryJumpHeld) {
            while (accessoryJumpIndex < 5) {
                Tuple<Float, Integer> jump = accessoryJump(player, accessoryJumpIndex++);
                if (jump.getA() > 0) {
                    accessoryLift = jump.getA();
                    accessoryLiftTicks = jump.getB();
                    vertical = accessoryLift;
                    player.resetFallDistance();
                    break;
                }
            }
        }
        if (!jumping) accessoryLiftTicks = 0;
        if (jumping && accessoryLiftTicks > 0) {
            vertical = accessoryLift;
            accessoryLiftTicks--;
        }
        accessoryJumpHeld = jumping;
        return vertical;
    }

    protected final boolean standOnFluid(Player player, boolean floats) {
        BlockPos pos = blockPosition();
        if (level().getFluidState(pos).isEmpty()) pos = pos.below();
        var fluid = level().getFluidState(pos);
        if (fluid.isEmpty() || !level().getFluidState(pos.above()).isEmpty() || !floats && !player.canStandOnFluid(fluid))
            return false;
        double surface = pos.getY() + fluid.getHeight(level(), pos);
        if (getY() < surface - 1.0E-6 || getY() > surface + 0.1 || getDeltaMovement().y > 0)
            return false;
        setPos(getX(), surface, getZ());
        setOnGround(true);
        setDeltaMovement(getDeltaMovement().multiply(1, 0, 1));
        return true;
    }

    public boolean tiltsWithMovement() {
        return false;
    }

    /// 服务端只接受当前控制乘客的跳跃键状态。
    public final void setControllerJumpInput(Player player, boolean jumping) {
        if (!level().isClientSide && player == getControllingPassenger() && entityData.get(JUMP_INPUT) != jumping) {
            entityData.set(JUMP_INPUT, jumping);
            onJumpInputChanged(player, jumping);
        }
    }

    /// 本地预测只记录按键，不修改任何服务端能力数值。
    public final void setLocalJumpInput(Player player, boolean jumping) {
        if (level().isClientSide && player == getControllingPassenger() && localJumpInput != jumping) {
            localJumpInput = jumping;
            onJumpInputChanged(player, jumping);
        }
    }

    protected final boolean isJumpInputDown() {
        return level().isClientSide && getControllingPassenger() instanceof Player player && player.isLocalPlayer()
                ? localJumpInput
                : entityData.get(JUMP_INPUT);
    }

    protected void onJumpInputChanged(Player player, boolean jumping) {
    }

    public final void setDescendInput(Player player, boolean descending) {
        if (player == getControllingPassenger()) descendInput = descending;
    }

    protected final boolean isDescendInputDown() {return descendInput;}

    /// 把玩家局部横向输入转换为世界方向，并以固定加速度逼近目标速度。
    protected final Vec3 accelerateHorizontal(Player player, double maximumSpeed) {
        double localStrafe = Mth.clamp(player.xxa, -1.0F, 1.0F);
        double localForward = Mth.clamp(player.zza, -1.0F, 1.0F);
        double acceleration = motion.acceleration();
        Vec3 current = getDeltaMovement();
        // 松开方向键就停下，但不打断跳跃或下落。
        if (Math.abs(localStrafe) < 1.0E-6 && Math.abs(localForward) < 1.0E-6) {
            return new Vec3(0.0, current.y, 0.0);
        }

        double yaw = Math.toRadians(player.getYRot());
        double sin = Math.sin(yaw);
        double cos = Math.cos(yaw);
        double targetX = (localStrafe * cos - localForward * sin) * maximumSpeed;
        double targetZ = (localForward * cos + localStrafe * sin) * maximumSpeed;
        double length = Math.sqrt(targetX * targetX + targetZ * targetZ);
        if (length > maximumSpeed && length > 0.0) {
            targetX = targetX / length * maximumSpeed;
            targetZ = targetZ / length * maximumSpeed;
        }

        double dx = targetX - current.x;
        double dz = targetZ - current.z;
        double distance = Math.sqrt(dx * dx + dz * dz);
        if (distance > acceleration && distance > 0.0) {
            dx = dx / distance * acceleration;
            dz = dz / distance * acceleration;
        }
        return new Vec3(current.x + dx, current.y, current.z + dz);
    }

    protected final void moveWithVelocity(Vec3 velocity) {
        setDeltaMovement(velocity);
        move(MoverType.SELF, velocity);
    }

    /// 下落太快时，坐骑可能一刻就穿过水面。沿途检查水面，只拦住从上方落下的坐骑。
    protected final void moveWithVelocity(Vec3 velocity, Player player, boolean floats) {
        if (velocity.y >= 0) {
            moveWithVelocity(velocity);
            return;
        }
        AABB box = getBoundingBox();
        AABB swept = box.expandTowards(velocity);
        double surface = Double.NEGATIVE_INFINITY;
        for (BlockPos pos : BlockPos.betweenClosed(
                Mth.floor(swept.minX + 1.0E-6), Mth.floor(box.minY + velocity.y), Mth.floor(swept.minZ + 1.0E-6),
                Mth.floor(swept.maxX - 1.0E-6), Mth.floor(box.minY), Mth.floor(swept.maxZ - 1.0E-6))) {
            var fluid = level().getFluidState(pos);
            if (fluid.isEmpty() || !level().getFluidState(pos.above()).isEmpty()
                    || !floats && !player.canStandOnFluid(fluid)) continue;
            double top = pos.getY() + fluid.getHeight(level(), pos);
            if (top > box.minY + 1.0E-6 || top < box.minY + velocity.y || top <= surface) continue;
            double fraction = Mth.clamp((top - box.minY) / velocity.y, 0.0, 1.0);
            AABB crossing = box.move(velocity.x * fraction, 0, velocity.z * fraction);
            if (crossing.maxX > pos.getX() && crossing.minX < pos.getX() + 1
                    && crossing.maxZ > pos.getZ() && crossing.minZ < pos.getZ() + 1) {
                surface = top;
            }
        }
        boolean landsOnFluid = surface != Double.NEGATIVE_INFINITY;
        moveWithVelocity(landsOnFluid ? new Vec3(velocity.x, surface - box.minY, velocity.z) : velocity);
        if (landsOnFluid && Math.abs(getBoundingBox().minY - surface) < 1.0E-6) {
            setOnGround(true);
            setDeltaMovement(getDeltaMovement().multiply(1, 0, 1));
            fallDistance = 0;
            player.resetFallDistance();
        }
    }

    @Override
    protected void positionRider(Entity passenger, MoveFunction callback) {
        super.positionRider(passenger, callback);
        if (passenger instanceof LivingEntity living) {
            living.yBodyRot = getYRot();
        }
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity entity, EntityDimensions dimensions, float partialTick) {
        double riderOffset = Player.DEFAULT_VEHICLE_ATTACHMENT.y - 0.35;
        return new Vec3(0.0, getBbHeight() * 0.75 + 0.2 + riderOffset, 0.0);
    }

    @Override
    public void removePassenger(Entity passenger) {
        boolean controller = passenger == getControllingPassenger();
        super.removePassenger(passenger);
        if (!level().isClientSide && controller && !exitSoundPlayed) {
            exitSoundPlayed = true;
            playExitSound();
        }
    }

    protected void playEnterSound() {
        playSound(SoundEvents.AMBIENT_UNDERWATER_ENTER, 0.5F, 3.0F);
    }

    protected void playExitSound() {
        playSound(SoundEvents.AMBIENT_UNDERWATER_EXIT, 0.5F, 3.0F);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide && getOwner() instanceof Player owner) {
            owner.hurt(source, amount);
        }
        return source.is(DamageTypes.GENERIC_KILL)
                && super.hurt(source, amount);
    }

    @Override
    public final boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected final void readAdditionalSaveData(CompoundTag tag) {
        discard();
    }

    @Override
    protected final void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket(ServerEntity serverEntity) {
        return new ClientboundAddEntityPacket(this, serverEntity);
    }

    /// @param speed          水平速度上限，单位为格/刻。
    /// @param acceleration   每刻增加的水平速度。
    /// @param gravity        每刻增加的下落速度。
    /// @param fallMultiplier 骑手承受的摔落伤害倍率。
    public record Motion(double speed, double acceleration, double gravity, float fallMultiplier) {}

    @FunctionalInterface
    public interface Factory<T extends AbstractMountEntity, B> {
        T create(EntityType<T> type, Level level, B balance);
    }
}
