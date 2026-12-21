package org.confluence.mod.common.entity.ai;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.control.MoveControl;

/// 原版移动控制器处理寻路和跳跃。持械瞄准时将路径方向换算为面朝目标的前进、侧移分量。
public final class CombatMoveControl extends MoveControl {
    private boolean strafing;
    private boolean walking;

    public CombatMoveControl(Mob mob) {
        super(mob);
    }

    @Override
    public void tick() {
        if (strafing) mob.setXxa(0);
        strafing = false;
        walking = operation == Operation.MOVE_TO;
        super.tick();
    }

    /// 观察控制器已完成本刻转向，保持原定的世界坐标移动方向。
    void faceAim() {
        if (operation == Operation.JUMPING || mob.isPassenger()) return;
        float yaw = mob.getYHeadRot();
        if (walking && mob.zza != 0) {
            double dx = wantedX - mob.getX();
            double dz = wantedZ - mob.getZ();
            float angle = (float) Mth.atan2(dx, dz) + yaw * Mth.DEG_TO_RAD;
            float speed = mob.zza;
            mob.setXxa(Mth.sin(angle) * speed);
            mob.setZza(Mth.cos(angle) * speed);
            strafing = true;
        }
        mob.setYRot(yaw);
        mob.setYBodyRot(yaw);
    }
}
