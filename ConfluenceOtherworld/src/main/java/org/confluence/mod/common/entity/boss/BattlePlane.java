package org.confluence.mod.common.entity.boss;

import net.minecraft.world.phys.Vec3;

/// 女皇战镜头与招式使用的方向基底，不限制玩家纵深。
public final class BattlePlane {
    public static final float YAW = 45;
    public static final float PITCH = 56;
    public static final Vec3 NORMAL = Vec3.directionFromRotation(0, YAW).normalize();
    public static final Vec3 RIGHT = new Vec3(-NORMAL.z, 0, NORMAL.x);
    public static final Vec3 UP = new Vec3(0, 1, 0);

    /// 将战斗平面内的位移换算为世界位移。
    ///
    /// @param x 向右的距离，单位为格
    /// @param y 向上的距离，单位为格
    public static Vec3 offset(double x, double y) {
        return RIGHT.scale(x).add(UP.scale(y));
    }

    /// 返回战斗平面内的单位方向。
    ///
    /// @param angle 从屏幕右方向逆时针旋转的弧度
    public static Vec3 direction(double angle) {
        return offset(Math.cos(angle), Math.sin(angle));
    }

    private BattlePlane() {}
}
