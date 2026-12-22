package org.confluence.mod.common.entity.monster;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/// 与方块或其他反弹飞行怪相撞时主动调整速度。
///
/// 本类只负责碰撞计算和移动后的速度写回。不同生物如何反弹由
/// {@link #reboundVelocity(Vec3, Vec3)} 决定：恶魔眼按受阻轴使用固定速度，
/// 鸟妖及恶魔则在水平反向的同时获得少量向上速度。
///
/// 碰撞后立即使用反弹向量完成本刻位移，避免先贴到墙面、下一刻才离开；移动收尾还可能清零受阻速度轴，因此移动后再次写回同一向量以保留下一刻速度。
public abstract class ReboundingFlyingMonster extends BaseFlyingMonster {
    protected ReboundingFlyingMonster(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    /// 同类飞行体参与原版位移裁剪，玩家仍可接触受伤，穿墙和骑乘不受影响。
    @Override
    public boolean canCollideWith(Entity other) {
        return super.canCollideWith(other) || (other instanceof ReboundingFlyingMonster flying
                && !noPhysics && !flying.noPhysics && isAlive() && flying.isAlive() && !isPassengerOfSameVehicle(other));
    }

    @Override
    protected boolean hasPushableBody() {
        return true;
    }

    /// 位移裁剪无法分开生成或传送时已经相交的碰撞箱。沿较短的水平穿透轴分摊排斥速度。
    @Override
    protected void doPush(Entity other) {
        if (!(other instanceof ReboundingFlyingMonster flying) || !canCollideWith(flying)) {
            super.doPush(other);
            return;
        }
        double dx = getX() - flying.getX();
        double dz = getZ() - flying.getZ();
        double width = (getBbWidth() + flying.getBbWidth()) * 0.5;
        double overlap = width - Math.max(Math.abs(dx), Math.abs(dz));
        if (overlap <= 0) return;
        double speed = Math.min(overlap * 0.5, width * 0.125);
        if (Math.abs(dx) >= Math.abs(dz)) {
            push(Math.copySign(speed, dx == 0 ? getId() - flying.getId() : dx), 0, 0);
        } else {
            push(0, 0, Math.copySign(speed, dz));
        }
    }

    @Override
    public final void move(MoverType type, Vec3 movement) {
        if (dead) {
            super.move(type, movement);
            return;
        }

        Vec3 allowed = collide(movement);
        Vec3 rebound = reboundVelocity(movement, allowed);
        setDeltaMovement(rebound);
        super.move(type, rebound);
        setDeltaMovement(rebound);
    }

    /// 根据请求位移与碰撞后允许位移计算下一刻速度。
    protected abstract Vec3 reboundVelocity(Vec3 requested, Vec3 allowed);
}
