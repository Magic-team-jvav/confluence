package org.confluence.mod.common.entity.projectile;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/// 所有回旋镖共用的速度计算。距离用格，时间用刻，碰撞和目标选择由射弹负责。
final class BoomerangMotion {
    /// 去程最后四刻线性制动，随后用同样的时间建立回程速度。
    private static final int BRAKE_TICKS = 4;
    /// 转弯时去程和回程的最大横向间距，单位为格。
    private static final double ARC_WIDTH = 2.4;
    /// 返程追随移动接手点时，每轴每刻可改变的速度，单位为格/刻²。
    private static final double RETURN_ACCELERATION = 0.22;
    /// 触地后每刻向下的加速度，单位为格/刻²。
    private static final double GRAVITY = 0.09;

    private Vec3 entry = Vec3.ZERO;
    private Vec3 side = Vec3.ZERO;
    private int returnTicks;
    private int centerTicks = 1;
    private boolean bouncing;

    /// 旧参数的第 forwardTicks 刻已经在回程。提前半段制动时间，使平抛的最远点基本不变。
    static int straightTicks(int forwardTicks) {
        return Math.max(1, forwardTicks - 1 - BRAKE_TICKS / 2);
    }

    /// 按剩余飞行刻数估算可抵消的横向偏差，避免近距离掠过时横向吸向目标。
    static boolean canReach(Vec3 velocity, Vec3 offset, double radius) {
        double along = velocity.dot(offset);
        if (along <= 0) return false;
        double speed = velocity.length();
        double ticks = Math.ceil(offset.length() / speed);
        double reach = radius + (speed / 8) * ticks * (ticks + 1) * 0.5;
        double lateralSqr = offset.lengthSqr() - Mth.square(along / speed);
        return lateralSqr <= reach * reach;
    }

    static Vec3 guide(Vec3 velocity, Vec3 offset, double speed) {
        // 原版每秒 120 次更新，每次修正 0.25/12。换算到 20 刻后每轴每刻修正标称速度的 1/8。
        return steer(velocity, offset.normalize().scale(speed), speed / 8);
    }

    Vec3 returning(Vec3 velocity, Vec3 toHand, LivingEntity owner, double backSpeed) {
        if (returnTicks == 0) {
            this.entry = velocity;
            // 碰撞已使飞行方向朝向持有者时，直接开始接手，无需再绕一次远端。
            if (velocity.dot(toHand) >= 0) {
                this.returnTicks = 2 * BRAKE_TICKS;
            } else {
                Vec3 right = velocity.horizontalDistanceSqr() < 1.0E-6
                        ? Vec3.directionFromRotation(0, owner.getYRot() + 90)
                        : new Vec3(-velocity.z, 0, velocity.x).normalize();
                double width = Math.min(ARC_WIDTH, toHand.length() * 0.25);
                this.side = right.scale(owner.getMainArm() == HumanoidArm.RIGHT ? width : -width);
                if (bouncing) this.entry = velocity.multiply(1, 0, 1);
            }
        }
        if (returnTicks == 2 * BRAKE_TICKS - 1) {
            // 以过弯后的实际距离估算剩余刻数，让短程或高速武器也能在到手前收完侧偏。
            this.centerTicks = Math.max(1, (int) Math.round(toHand.add(side).length() / backSpeed));
        }
        double previous = offset(returnTicks);
        ++this.returnTicks;
        Vec3 drift = side.scale(offset(returnTicks) - previous);
        Vec3 desired = toHand.add(side.scale(previous)).normalize().scale(backSpeed);
        if (returnTicks <= 2 * BRAKE_TICKS) {
            // 以刻中点积分。横向只加本刻侧偏的增量，玩家移动时持续更新接手方向。
            double progress = (returnTicks - 0.5) / (2 * BRAKE_TICKS);
            return entry.lerp(desired, progress).add(drift);
        }
        // 侧偏来自预定弧线。先扣除上刻的侧移，只对追随接手点的速度施加加速度限制。
        Vec3 previousDrift = side.scale(previous - offset(returnTicks - 2));
        return steer(velocity.subtract(previousDrift), desired, RETURN_ACCELERATION).add(drift);
    }

    boolean isBouncing() {
        return bouncing;
    }

    Vec3 fall(Vec3 velocity) {
        return velocity.multiply(0.98, 1, 0.98).add(0, -GRAVITY, 0);
    }

    Vec3 reflect(Vec3 velocity, Vec3 normal) {
        Vec3 perpendicular = normal.scale(velocity.dot(normal));
        if (normal.y <= 0) return velocity.subtract(perpendicular.scale(2));
        // 首次落地后独立衰减切向、法向速度，后续不再用索敌推力补回能量。
        this.bouncing = true;
        return velocity.subtract(perpendicular).scale(0.86).subtract(perpendicular.scale(0.48));
    }

    boolean settled(Vec3 velocity) {
        return bouncing && velocity.y <= GRAVITY;
    }

    void save(CompoundTag tag) {
        if (bouncing) tag.putBoolean("Bouncing", true);
        if (returnTicks == 0) return;
        tag.putInt("ReturnTicks", returnTicks);
        tag.putInt("CenterTicks", centerTicks);
        tag.putDouble("EntryX", entry.x);
        tag.putDouble("EntryY", entry.y);
        tag.putDouble("EntryZ", entry.z);
        tag.putDouble("SideX", side.x);
        tag.putDouble("SideZ", side.z);
    }

    void load(CompoundTag tag) {
        this.bouncing = tag.getBoolean("Bouncing");
        this.returnTicks = tag.getInt("ReturnTicks");
        this.centerTicks = Math.max(1, tag.getInt("CenterTicks"));
        this.entry = new Vec3(tag.getDouble("EntryX"), tag.getDouble("EntryY"), tag.getDouble("EntryZ"));
        this.side = new Vec3(tag.getDouble("SideX"), 0, tag.getDouble("SideZ"));
    }

    private double offset(int tick) {
        // 侧移从最远点前三刻开始，到最远点后三刻完成。
        int end = 2 * BRAKE_TICKS - 1;
        return Mth.smoothstep(Mth.clamp((double) (tick - 1) / (end - 1), 0, 1))
                - Mth.smoothstep(Mth.clamp((double) (tick - end) / centerTicks, 0, 1));
    }

    private static Vec3 steer(Vec3 velocity, Vec3 desired, double step) {
        Vec3 next = velocity.add(
                Mth.clamp(desired.x - velocity.x, -step, step),
                Mth.clamp(desired.y - velocity.y, -step, step),
                Mth.clamp(desired.z - velocity.z, -step, step));
        double limit = Math.max(velocity.lengthSqr(), desired.lengthSqr());
        return next.lengthSqr() > limit ? next.normalize().scale(Math.sqrt(limit)) : next;
    }
}
