package org.confluence.mod.common.entity.ai;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.control.LookControl;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/// 普通观察沿用原版头部限制。持械瞄准在移动控制器之后执行，俯仰从上一刻的角度继续。
public class CombatLookControl extends LookControl {
    private boolean aiming;
    private @Nullable Runnable afterTurn;
    private int motionTick = -1;

    public CombatLookControl(Mob mob) {
        super(mob);
    }

    /// @param target     目标眼睛所在位置决定本刻的观察方向
    /// @param yawSpeed   每刻最大水平转角，单位为度
    /// @param pitchSpeed 每刻最大俯仰转角，单位为度
    public void aimAt(LivingEntity target, float yawSpeed, float pitchSpeed) {
        setLookAt(target, yawSpeed, pitchSpeed);
        aiming = true;
    }

    /// @param point     受击部位或治疗位置的世界坐标
    /// @param speed     每刻最大转角，单位为度
    /// @param afterTurn 仅在本刻移动与转向完成后执行一次，用实际视线检查能否出手
    public void aimAt(Vec3 point, float speed, Runnable afterTurn) {
        setLookAt(point.x, point.y, point.z, speed, speed);
        aiming = true;
        this.afterTurn = afterTurn;
    }

    /// 检查实际视线是否穿过受击箱，转向请求在移动控制结束后才生效。
    public static boolean faces(LivingEntity shooter, AABB box) {
        Vec3 eye = shooter.getEyePosition();
        Vec3 end = eye.add(shooter.getViewVector(1).scale(eye.distanceTo(box.getCenter()) + box.getSize()));
        return box.contains(eye) || box.clip(eye, end).isPresent();
    }

    /// 冲锋、翻滚等动作已经确定本刻的完整朝向，取消此前未完成的观察。
    public void followMotion() {
        motionTick = mob.tickCount;
        lookAtCooldown = 0;
        aiming = false;
    }

    @Override
    public void tick() {
        Runnable action = afterTurn;
        afterTurn = null;
        if (motionTick == mob.tickCount) {
            aiming = false;
            return;
        }
        super.tick();
        if (!aiming) return;
        if (mob.getMoveControl() instanceof CombatMoveControl movement) movement.faceAim();
        else if (!mob.isPassenger()) mob.setYRot(mob.getYHeadRot());
        aiming = false;
        lookAtCooldown = 0;
        if (action != null) action.run();
    }

    @Override
    protected boolean resetXRotOnTick() {
        return lookAtCooldown == 0;
    }

    @Override
    protected void clampHeadRotationToBody() {
        if (!aiming) super.clampHeadRotationToBody();
    }
}
