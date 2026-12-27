package org.confluence.mod.common.entity.mount;

import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.WalkAnimationState;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.PoweredRailBlock;
import net.minecraft.world.level.block.RailState;
import net.minecraft.world.level.block.TorchBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.confluence.mod.common.attachment.EverBeneficial;
import org.confluence.mod.common.item.hook.BaseHookItem;
import org.confluence.terra_curio.api.AccessoryJumpState;
import org.confluence.terra_curio.api.AccessoryMovementModifiers;
import org.confluence.terra_curio.api.AccessoryMovementModifiers.WingState;
import org.confluence.terra_curio.common.init.TCItems;
import org.confluence.terra_curio.util.TCUtils;

/// 四款轮滑鞋共用移动规则。速度加成在玩家自身移速之后结算，松开方向键后保持滑行。
public final class RollerSkatesMount extends AbstractMountEntity implements AccessoryMovementModifiers.MovementMount {
    private static final WingState[] WING_STATES = WingState.values();
    private static final EntityDataAccessor<Boolean> STRIDING = SynchedEntityData.defineId(RollerSkatesMount.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Byte> WING_STATE = SynchedEntityData.defineId(RollerSkatesMount.class, EntityDataSerializers.BYTE);

    private final WalkAnimationState stride = new WalkAnimationState();
    private boolean jumpQueued;

    public RollerSkatesMount(EntityType<? extends RollerSkatesMount> type, Level level, Motion motion) {
        super(type, level, motion);
    }

    @Override
    public boolean wingsOnly() {
        return true;
    }

    @Override
    public WingState wingState() {
        return WING_STATES[entityData.get(WING_STATE)];
    }

    public WalkAnimationState stride() {
        return stride;
    }

    @Override
    public boolean shouldRiderSit() {
        return false;
    }

    @Override
    public void dash(double x, double z, double speed) {
        // 冲刺给定的是水平速度，斜向输入和原有滑速都不能叠加到它上面。
        Vec3 direction = new Vec3(x, 0, z).normalize();
        setDeltaMovement(direction.x * speed, getDeltaMovement().y, direction.z * speed);
    }

    @Override
    protected void defineMountSynchedData(SynchedEntityData.Builder builder) {
        builder.define(STRIDING, false);
        builder.define(WING_STATE, (byte) WingState.IDLE.ordinal());
    }

    @Override
    protected void updateRiderPose(Player player) {
        if (!level().isClientSide) return;
        // 按键蹬地时约 17 刻一个步态周期。滑行、腾空时收腿，旁观者也按同步的蹬地状态播放。
        stride.update(entityData.get(STRIDING) ? 0.55F : 0, 0.5F);
    }

    @Override
    protected void onJumpInputChanged(Player player, boolean jumping) {
        this.jumpQueued = jumping;
    }

    @Override
    protected void tickRidden(Player player) {
        standOnFluid(player, false);
        AccessoryJumpState state = AccessoryJumpState.of(player);
        boolean pressed = jumpQueued;
        this.jumpQueued = false;
        Vec3 velocity = getDeltaMovement();

        // 挂钩时由锚点控制位移，滑行和贴轨都暂停。
        if (moveWithHook(player, velocity, pressed)) {
            state.reset(true);
            entityData.set(STRIDING, false);
            entityData.set(WING_STATE, (byte) WingState.IDLE.ordinal());
            return;
        }

        boolean jump = pressed && onGround();
        double vertical = verticalMovement(player, state, jump);
        // 原版步行每刻约 0.216 格，默认移动属性为 0.1。
        double baseSpeed = player.getAttributeValue(Attributes.MOVEMENT_SPEED) * 2.16;
        double maxSpeed = (baseSpeed + motion.speed()) * Math.max(1, super.getBlockSpeedFactor());
        boolean pushing = player.xxa != 0 || player.zza != 0;
        Vec3 horizontal = pushing ? accelerateHorizontal(player, maxSpeed) : coast(player, velocity, maxSpeed);
        // 冲刺和离开加速地面后，只衰减超出当前滑速上限的部分，空中阻力减半。
        double speed = horizontal.horizontalDistance();
        if (speed > maxSpeed) {
            double drag = (speed - maxSpeed) * (onGround() ? 0.3 : 0.15);
            horizontal = horizontal.scale((speed - drag) / speed);
        }
        if (jump || !onGround() || !grindRail(horizontal, maxSpeed)) {
            moveWithVelocity(new Vec3(horizontal.x, vertical, horizontal.z), player, false);
        }
        entityData.set(STRIDING, pushing && onGround() && getDeltaMovement().horizontalDistanceSqr() > 1.0E-4);
        entityData.set(WING_STATE, (byte) (onGround() ? WingState.IDLE : state.wingState()).ordinal());
    }

    /// 加速地面只提高速度上限。让原版再乘到每刻保留的惯性上会导致指数加速。
    @Override
    protected float getBlockSpeedFactor() {
        return Math.min(1, super.getBlockSpeedFactor());
    }

    private boolean moveWithHook(Player player, Vec3 velocity, boolean pressed) {
        Vec3 pull;
        if (pressed && BaseHookItem.releaseHooks(player)) {
            pull = new Vec3(velocity.x, AccessoryJumpState.jumpPower(player, 1) * 1.25, velocity.z);
        } else {
            pull = BaseHookItem.pull(player, velocity, player.xxa, player.zza);
            if (pull == null) return false;
        }
        resetFallDistance();
        player.resetFallDistance();
        moveWithVelocity(pull);
        return true;
    }

    private double verticalMovement(Player player, AccessoryJumpState state, boolean jump) {
        if (onGround()) {
            state.reset(isJumpInputDown());
            return jump ? 0.42 * jumpMultiplier(player) + 0.1 : -motion.gravity();
        }
        if (state.advance(player, isJumpInputDown(), isDescendInputDown(), 1)) {
            resetFallDistance();
            player.resetFallDistance();
            return state.vertical();
        }
        return getDeltaMovement().y - motion.gravity();
    }

    /// 按水平路程依次走过轨道的连接点。冲刺一刻可能跨过整段弯轨或斜轨。
    private boolean grindRail(Vec3 velocity, double maxSpeed) {
        BlockPos pos = blockPosition();
        Vec3 direction = velocity;
        double speed = velocity.horizontalDistance();
        double remaining = speed;
        boolean grinding = false;
        while (remaining > 1.0E-6) {
            if (!BaseRailBlock.isRail(level(), pos)) pos = pos.below();
            BlockState state = level().getBlockState(pos);
            if (!(state.getBlock() instanceof BaseRailBlock rail)) break;
            if (getY() - pos.getY() >= 1 && !rail.getRailDirection(state, level(), pos, null).isAscending()) {
                break;
            }

            var ends = new RailState(level(), pos, state).getConnections();
            BlockPos entry = ends.getFirst();
            BlockPos exit = ends.getLast();
            Vec3 axis = Vec3.atLowerCornerOf(exit.subtract(entry)).multiply(1, 0, 1).normalize();
            double along = direction.dot(axis);
            // 横穿轨道时不改变玩家的运动方向。
            if (Math.abs(along) < 1.0E-6) break;
            if (along < 0) {
                BlockPos swap = entry;
                entry = exit;
                exit = swap;
                axis = axis.reverse();
            }

            // 动力轨每刻只结算一次推力或制动。
            if (!grinding && rail instanceof PoweredRailBlock power && !power.isActivatorRail()) {
                if (state.getValue(PoweredRailBlock.POWERED)) {
                    if (speed < maxSpeed) speed = Math.min(speed + 0.06, maxSpeed);
                } else {
                    speed = speed < 0.03 ? 0 : speed * 0.5;
                }
                remaining = speed;
            }

            // 轨面比支撑方块高 1 像素，斜轨的高端比低端高一整格。
            Vec3 center = Vec3.atBottomCenterOf(pos).add(0, 1.0 / 16, 0);
            Vec3 from = center.add(Vec3.atLowerCornerOf(entry.subtract(pos)).multiply(0.5, 1, 0.5));
            Vec3 to = center.add(Vec3.atLowerCornerOf(exit.subtract(pos)).multiply(0.5, 1, 0.5));
            double length = to.subtract(from).horizontalDistance();
            double progress = Mth.clamp(position().subtract(from).dot(axis), 0, length);
            double distance = Math.min(remaining, length - progress);
            Vec3 destination = from.lerp(to, (progress + distance) / length);
            grinding = true;
            if (!moveAlongRail(destination.subtract(position()))) {
                speed = remaining = 0;
                break;
            }
            remaining -= distance;
            direction = progress + distance < length ? axis : Vec3.atLowerCornerOf(exit.subtract(pos)).multiply(1, 0, 1);
            pos = exit;
        }
        if (!grinding) return false;
        // 出轨后沿最后一段的出口方向走完本刻剩余路程。
        if (remaining > 1.0E-6 && !moveAlongRail(direction.scale(remaining))) speed = 0;
        setDeltaMovement(direction.scale(speed));
        setOnGround(true);
        this.fallDistance = 0;
        return true;
    }

    private boolean moveAlongRail(Vec3 delta) {
        // 下坡先移出上一格的支撑面，再向下贴轨。
        moveWithVelocity(delta.y < 0 ? delta.multiply(1, 0, 1) : delta);
        if (horizontalCollision) return false;
        if (delta.y < 0) moveWithVelocity(new Vec3(0, delta.y, 0));
        return true;
    }

    private Vec3 coast(Player player, Vec3 velocity, double maxSpeed) {
        double speed = velocity.horizontalDistance();
        if (speed < 0.005) return Vec3.ZERO;
        if (speed < 0.14) return velocity.scale(0.7);
        if (!onGround() || speed >= maxSpeed) return velocity;
        // 放置方块的基础间隔为 4 刻，手持非火把方块时才计算建筑饰品。
        int delay = 4;
        if (player.getMainHandItem().getItem() instanceof BlockItem block && !(block.getBlock() instanceof TorchBlock)) {
            delay -= TCUtils.getValue(player, TCItems.RIGHT$CLICK$DELAY$SUBSTRACTOR);
        }
        if (EverBeneficial.of(player).isAmbrosiaUsed()) delay--;
        double cruisingSpeed = Math.min(maxSpeed, 1.0 / Math.max(1, delay));
        // 松键只让慢滑接近放置速度。
        if (speed >= cruisingSpeed) return velocity;
        return velocity.scale(Mth.lerp(0.3, speed, cruisingSpeed) / speed);
    }
}
