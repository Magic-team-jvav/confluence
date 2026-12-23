package org.confluence.mod.common.entity.boss;

import net.minecraft.world.phys.Vec3;

/// 女皇战镜头与招式使用的方向基底，不限制玩家纵深。
public final class BattlePlane {
    /// 镜头绕世界 Y 轴的水平偏航角（度）。0° 朝 +Z，正角向 −X 旋转。
    public static final float YAW = 45;
    /// 镜头相对水平面的俯角（度）。0° 为平视，90° 为垂直俯视。
    public static final float PITCH = 35;
    /// 镜头朝向在水平面上的单位向量，沿此方向远离镜头。
    public static final Vec3 NORMAL = Vec3.directionFromRotation(0, YAW).normalize();
    /// 屏幕向右对应的水平单位向量，用于横向移动、瞄准和弹幕排列。
    public static final Vec3 RIGHT = new Vec3(-NORMAL.z, 0, NORMAL.x);
    /// 世界竖直向上的单位向量，招式沿此方向改变高度。
    public static final Vec3 UP = new Vec3(0, 1, 0);

    /// 将世界坐标投到经过 anchor 的竖直面，保留屏幕横向坐标和世界高度。
    public static Vec3 atDepth(Vec3 point, Vec3 anchor) {
        return point.add(NORMAL.scale(anchor.subtract(point).dot(NORMAL)));
    }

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
