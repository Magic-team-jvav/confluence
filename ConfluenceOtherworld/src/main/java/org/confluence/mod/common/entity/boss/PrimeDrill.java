package org.confluence.mod.common.entity.boss;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/// 肩轴、臂杆和手共用同一个旋转，客户端插值和服务端碰撞按同一时刻重建。
public record PrimeDrill(Quaternionf rotation) {
    static final int DURATION = 44;
    static final int LAUNCH = 16;
    static final int BRAKE = 32;
    /// 圆锯居中，另外三只手的中心距突进轴的距离，单位为模型格。
    private static final double TIP_RADIUS = 1.18;

    static PrimeDrill sample(SkeletronPrime boss, float yaw, float partialTick) {
        float age = boss.drillAge(partialTick);
        float blend = Mth.clamp(Math.min(age / 12, (DURATION - age) / 12), 0, 1);
        Vec3 forward = Vec3.directionFromRotation(0, yaw);
        Quaternionf tilt = new Quaternionf().rotationTo(forward.toVector3f(), boss.drillAxis().toVector3f());
        float fold = blend * blend * (3 - 2 * blend);
        Quaternionf rotation = new Quaternionf().slerp(tilt, fold).rotateAxis(roll(age), forward.toVector3f());
        return new PrimeDrill(rotation);
    }

    /// 每次突进转四整圈，收臂和展开时角速度平滑归零。
    public static float roll(float age) {
        float t = Mth.clamp(age / DURATION, 0, 1);
        return Mth.TWO_PI * 4 * t * t * (3 - 2 * t);
    }

    Vec3 rotate(Vec3 offset) {
        return new Vec3(rotation.transform(offset.toVector3f()));
    }

    PrimeArmRotation rotate(PrimeArmRotation pose) {
        return new PrimeArmRotation(new Quaternionf(rotation).mul(pose.upper()),
                new Quaternionf(rotation).mul(pose.lower()), new Quaternionf(rotation).mul(pose.hand()));
    }

    /// 只在服务端折叠关节并同步姿态。绕钻轴的整体旋转在重建骨架时单独计算。
    static PrimeArmRotation fold(PrimeArmRotation rest, Vec3 shoulder, Vec3 forward, int role, float fold) {
        Vec3 radial = shoulder.normalize();
        Vec3 up = SkeletronPrimeArmPose.FORMATION_UP;
        Vec3 right = up.cross(forward);
        // 三只手在圆锯后方相隔 120 度，向内倾斜，让末端继续收尖。
        Vec3 rim = switch (role) {
            case SkeletronPrimeArm.LASER -> up;
            case SkeletronPrimeArm.VICE -> right.scale(Math.sqrt(0.75)).add(0, -0.5, 0);
            case SkeletronPrimeArm.CANNON -> right.scale(-Math.sqrt(0.75)).add(0, -0.5, 0);
            default -> Vec3.ZERO;
        };
        Vec3 tip = forward.subtract(rim.scale(0.45)).normalize();
        Vec3 upper = forward;
        Vec3 lower;
        double arm = SkeletronPrimeArmPose.UPPER_LENGTH;
        double forearm = SkeletronPrimeArmPose.LOWER_LENGTH;
        if (role == SkeletronPrimeArm.SAW) {
            double reach = Math.sqrt(forearm * forearm - shoulder.lengthSqr());
            lower = forward.scale(reach).subtract(shoulder).normalize();
        } else {
            // 三个肩轴到目标的距离不同，分别解算肘角，让三个手端落在同一截面。
            Vec3 center = forward.scale(11.9).add(rim.scale(TIP_RADIUS));
            Vec3 delta = center.subtract(tip.scale(SkeletronPrimeArmPose.WEAPON_FORWARD_OFFSET)).subtract(shoulder);
            Vec3 direction = delta.normalize();
            Vec3 bend = radial.subtract(direction.scale(radial.dot(direction))).normalize();
            double along = (arm * arm + delta.lengthSqr() - forearm * forearm) / (2 * delta.length());
            Vec3 elbow = direction.scale(along).add(bend.scale(Math.sqrt(arm * arm - along * along)));
            upper = elbow.normalize();
            lower = delta.subtract(elbow).normalize();
        }
        PrimeArmRotation closed = new PrimeArmRotation(
                SkeletronPrimeArmPose.segmentRotation(upper.scale(-1), Vec3.ZERO, radial),
                SkeletronPrimeArmPose.segmentRotation(lower.scale(-1), Vec3.ZERO, radial),
                SkeletronPrimeArmPose.weaponFacing(tip)
        );
        return rest.interpolate(closed, fold);
    }
}
