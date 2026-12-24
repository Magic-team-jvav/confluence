package org.confluence.mod.common.entity.boss;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3f;

/// 渲染与受击箱共用的机械臂接点，长度以未缩放的模型尺寸计算。
public record SkeletronPrimeArmPose(Vec3 inner, Vec3 upperEnd, Vec3 outer, Vec3 lowerEnd, Vec3 up) {
    // 下臂武器端的烘焙坐标，单位为格。GeckoLib 烘焙时反转模型 X 轴。
    public static final Vec3 LOWER_HAND = new Vec3(-37.0 / 16, -2.37778 / 16, 0);
    // 上臂靠近头部一端的烘焙坐标，单位为格。
    public static final Vec3 UPPER_INNER = new Vec3(2.5 / 16, 0, 0);
    /// 武器沿自身炮口轴前移的距离，单位为格，受击箱同步移动。
    public static final float WEAPON_FORWARD_OFFSET = 0.65F;
    /// 武器模型后座相对实体中心的偏移，单位为模型格。
    public static final double WEAPON_MODEL_BACK_OFFSET = 1.4;
    // 头部俯仰只改变瞄准。肩轴和肘的参考平面使用独立的水平队形。
    static final Vec3 FORMATION_UP = new Vec3(0, 1, 0);
    // 下臂肘端的烘焙坐标，单位为格。
    private static final Vec3 LOWER_ELBOW = new Vec3(37.5 / 16, -2.37778 / 16, 0);
    // 上臂肘端的烘焙坐标，单位为格。
    private static final Vec3 UPPER_ELBOW = new Vec3(-74.0 / 16, 0, 0);
    /// 肩轴距头部中心的横向距离，单位为模型格。
    private static final double SHOULDER_WIDTH = 2.85;
    /// 上下排肩轴相对头部中心的高度，单位为模型格。
    private static final double SHOULDER_HEIGHT = 1.4;
    /// 两段臂杆在肘端保持的悬浮间距，单位为模型格。
    private static final double ELBOW_GAP = 1.35;
    /// 腕端与武器头中心之间的距离，单位为模型格。
    private static final double WEAPON_CLEARANCE = 2.35;
    static final double UPPER_LENGTH = UPPER_INNER.x - UPPER_ELBOW.x;
    static final double LOWER_LENGTH = LOWER_ELBOW.x - LOWER_HAND.x + ELBOW_GAP + WEAPON_CLEARANCE;
    /// 头部外缘加上腕端和武器外壳的余量，单位为模型格。
    private static final double HEAD_SWEEP_CLEARANCE = 3.9;
    /// 前臂相对上臂伸展方向的最大偏转，超过该角度时保持肘部可达姿态。
    private static final double MAX_ELBOW_FLEX = Math.toRadians(100);
    private static final double SAW_LOWER = LOWER_LENGTH + WEAPON_FORWARD_OFFSET;
    private static final double SAW_REACH = UPPER_LENGTH + SAW_LOWER - 0.02;
    private static final double SAW_MIN_REACH = Math.sqrt(UPPER_LENGTH * UPPER_LENGTH + SAW_LOWER * SAW_LOWER
            + 2 * UPPER_LENGTH * SAW_LOWER * Math.cos(MAX_ELBOW_FLEX));
    /// 手腕最多偏离前臂 80 度，避免近距离瞄准时手掌翻向肘部。
    private static final double MAX_WRIST_FLEX = Math.toRadians(80);
    /// 上臂和前臂模型绕局部 X、Y、Z 轴的角度偏移，单位为度。
    private static final ArmPose LASER_POSE = new ArmPose(new Vec3(0, 0, -12), new Vec3(0, 0, 6));
    private static final ArmPose SAW_POSE = new ArmPose(Vec3.ZERO, Vec3.ZERO);
    // 下排的杆轴就是机械肘的实际轴线，模型角度不能再把它偏出屈肘平面。
    private static final ArmPose LOWER_POSE = new ArmPose(Vec3.ZERO, Vec3.ZERO);
    private static final double LOWER_WRIST_FORWARD_MIN = 0.25;
    // 待机时武器头从外臂中轴向本体面朝方向偏转的角度，单位为度。
    private static final float IDLE_FORWARD_ANGLE = 50;

    public static ArmPose poseFor(SkeletronPrimeArm arm) {
        return switch (arm.getArmType()) {
            case SkeletronPrimeArm.SAW -> SAW_POSE;
            case SkeletronPrimeArm.VICE, SkeletronPrimeArm.CANNON -> LOWER_POSE;
            default -> LASER_POSE;
        };
    }

    public static Quaternionf localRotation(Vec3 degrees) {
        return new Quaternionf().rotationXYZ((float) Math.toRadians(degrees.x),
                (float) Math.toRadians(degrees.y), (float) Math.toRadians(degrees.z));
    }

    public static Quaternionf segmentRotation(Vec3 direction, Vec3 angles, Vec3 up) {
        Quaternionf base = new Quaternionf().rotationY((float) Math.atan2(-direction.z, direction.x))
                .rotateZ((float) Math.atan2(direction.y, direction.horizontalDistance()));
        Vec3 baseUp = new Vec3(base.transform(new Vector3f(0, 1, 0)));
        Vec3 projectedUp = up.subtract(direction.scale(up.dot(direction))).normalize();
        if (projectedUp.lengthSqr() > 1.0E-8) {
            base.rotateX((float) Math.atan2(direction.dot(baseUp.cross(projectedUp)), baseUp.dot(projectedUp)));
        }
        return angles.lengthSqr() == 0 ? base : base.mul(localRotation(angles));
    }

    public static SkeletronPrimeArmPose of(Vec3 center, Vec3 hand, SkeletronPrimeArm arm, SkeletronPrime owner, float partialTick) {
        Vec3 up = FORMATION_UP;
        float yaw = Mth.rotLerp(partialTick, owner.yBodyRotO, owner.yBodyRot);
        Vec3 side = arm.formationSide(yaw);
        boolean upper = arm.getArmType() == SkeletronPrimeArm.LASER || arm.getArmType() == SkeletronPrimeArm.SAW;
        Vec3 vertical = upper ? up : up.scale(-1);
        Vec3 shoulder = center.add(side.scale(SHOULDER_WIDTH)).add(vertical.scale(SHOULDER_HEIGHT));
        Vec3 forwardAxis = Vec3.directionFromRotation(0, yaw);
        float idleWeight = arm.idlePoseWeight(partialTick);
        // 保留队形的上下浮动，同时让待机时的前臂沿参考姿态向外展开。
        double hover = arm.hoverOffset(owner);
        if (arm.getArmType() == SkeletronPrimeArm.SAW) {
            return solveSaw(center, shoulder, hand, side, forwardAxis, up, idleWeight, hover, owner.singularitySequence());
        }
        double restSlope = upper ? 0.82 : 0.64;
        Vec3 restLower = side.add(vertical.scale(restSlope)).add(up.scale(0.35 * hover))
                .add(forwardAxis.scale(upper ? 0.38 : 0.48)).normalize();
        Vec3 neutral = upper ? side.add(vertical.scale(1.05)).normalize() : vertical.add(side.scale(0.32)).normalize();
        // 腕部目标保留在所属侧与上下排。肘部求解也使用同一活动区域。
        hand = hand.add(forwardAxis.scale(Math.max(0, -hand.subtract(center).dot(forwardAxis))));
        Vec3 relative = hand.subtract(center);
        boolean aimingLower = !upper && !owner.isCastingArmSkill() && idleWeight < 1;
        double sideLimit = aimingLower && arm.getArmType() == SkeletronPrimeArm.CANNON ? -5 : SHOULDER_WIDTH;
        hand = hand.add(side.scale(Math.max(0, sideLimit - relative.dot(side))))
                .add(vertical.scale((owner.singularitySequence() ? 0 : Math.max(0, SHOULDER_HEIGHT + 0.8 - relative.dot(vertical)))));
        Vec3 requested = hand.subtract(shoulder).normalize();
        float aimWeight = 1 - idleWeight;
        // 固定肩轴，用肩到目标的距离解肘角。目标越近越屈肘，超出臂展时保持伸展。
        double upperLength = UPPER_LENGTH;
        double lowerLength = LOWER_LENGTH;
        double minReach = Math.sqrt(upperLength * upperLength + lowerLength * lowerLength
                + 2 * upperLength * lowerLength * Math.cos(MAX_ELBOW_FLEX));
        double reach = Mth.clamp(hand.distanceTo(shoulder), minReach, upperLength + lowerLength - 0.02);
        double cosine = Mth.clamp((reach * reach + upperLength * upperLength - lowerLength * lowerLength)
                / (2 * reach * upperLength), -1, 1);
        // 左右肘各自向外展开，保留向前的分量，避免正对侧方时弯曲平面退化。
        Vec3 pole = upper || owner.singularitySequence() ? side.add(vertical).add(forwardAxis.scale(0.65))
                : vertical.add(side.scale(0.32)).subtract(forwardAxis.scale(0.28));
        Vec3 bendPlane = pole.subtract(requested.scale(pole.dot(requested)));
        // 共线附近平滑减小屈肘分量，避免微小目标移动使肘部瞬间翻面。
        double bendWeight = Math.min(1, bendPlane.length() / 0.35);
        Vec3 solved = requested.scale(cosine).add(bendPlane.normalize().scale(bendWeight * Math.sqrt(1 - cosine * cosine)));
        Vec3 upperOut = neutral.lerp(solved, aimWeight).normalize();

        ArmPose angles = poseFor(arm);
        Vec3 upperTip = rodTip(shoulder, upperOut.scale(-1), angles.upper(), up, UPPER_ELBOW.x - UPPER_INNER.x);
        Vec3 upperEnd = shoulder.add(upperOut);
        Vec3 travel = hand.subtract(upperTip);
        Vec3 lowerOut = travel.lengthSqr() < 1.0E-6 ? neutral : travel.normalize();
        // 以实际烘焙后的上臂中轴作为肘的零角，避免前臂折回上臂。
        Vec3 upperDirection = upperTip.subtract(shoulder).normalize();
        if (upper || aimingLower) {
            double flex = Math.acos(Mth.clamp(upperDirection.dot(lowerOut), -1, 1));
            if (flex > MAX_ELBOW_FLEX) {
                Vec3 bend = lowerOut.subtract(upperDirection.scale(upperDirection.dot(lowerOut))).normalize();
                if (bend.lengthSqr() < 1.0E-6) bend = up.cross(upperDirection).normalize();
                lowerOut = upperDirection.scale(Math.cos(MAX_ELBOW_FLEX)).add(bend.scale(Math.sin(MAX_ELBOW_FLEX)));
            }
            lowerOut = lowerOut.lerp(restLower, idleWeight).normalize();
        } else {
            lowerOut = flexLowerArm(neutral, upperDirection, restLower, forwardAxis, lowerOut, aimWeight);
        }
        lowerOut = limitElbowSweep(center, upperTip, lowerOut, upper ? neutral : upperDirection, angles.lower(), up);
        Vec3 elbow = upperTip.add(lowerOut.scale(ELBOW_GAP));
        // 下臂以肘端为枢轴，先旋转再沿实际中轴找到腕端。
        Vec3 lowerAxis = lowerOut.scale(-1);
        Vec3 wrist = rodTip(elbow, lowerAxis, angles.lower(), up, LOWER_HAND.x - LOWER_ELBOW.x);
        return new SkeletronPrimeArmPose(shoulder, upperEnd, wrist, wrist.add(lowerAxis), up);
    }

    public static Quaternionf weaponFacing(Vec3 direction) {
        return new Quaternionf().rotationY((float) Math.atan2(-direction.x, -direction.z))
                .rotateX((float) Math.atan2(direction.y, direction.horizontalDistance()));
    }

    static PrimeArmDynamics dynamics() {
        return new PrimeArmDynamics(UPPER_LENGTH, LOWER_LENGTH, WEAPON_FORWARD_OFFSET);
    }

    PrimeArmRotation advance(PrimeArmDynamics motion, Vec3 center, SkeletronPrimeArm arm, SkeletronPrime owner, double precision) {
        ArmPose angles = poseFor(arm);
        Quaternionf upper = segmentRotation(inner.subtract(upperEnd).normalize(), angles.upper(), up);
        Quaternionf lower = segmentRotation(lowerEnd.subtract(outer).normalize(), angles.lower(), up);
        Quaternionf hand = handRotation(arm, owner, lower);
        Vector3d a = new Vector3d(upper.transform(new Vector3f(-1, 0, 0))).normalize();
        Vector3d b = new Vector3d(lower.transform(new Vector3f(-1, 0, 0))).normalize();
        Vector3d c = new Vector3d(hand.transform(new Vector3f(0, 0, -1))).normalize();
        motion.trail(a, b, c, arm, owner);
        motion.advance(a, b, c, owner.isParalyzed(), precision);

        // 在实际杆轴上限位，避免模型的初始旋转再次改变肘角。
        Vec3 upperAxis = new Vec3(a.x, a.y, a.z);
        Vec3 elbow = inner.add(upperAxis.scale(UPPER_LENGTH));
        Vec3 lowerAxis = limitBend(upperAxis, new Vec3(b.x, b.y, b.z), MAX_ELBOW_FLEX);
        lowerAxis = limitElbowSweep(center, elbow, lowerAxis, upperAxis, Vec3.ZERO, up);
        Vec3 handAxis = limitBend(lowerAxis, new Vec3(c.x, c.y, c.z), MAX_WRIST_FLEX);
        PrimeArmRotation rest = new PrimeArmRotation(align(upper, new Vector3f(-1, 0, 0), upperAxis),
                align(lower, new Vector3f(-1, 0, 0), lowerAxis), align(hand, new Vector3f(0, 0, -1), handAxis));
        float fold = motion.drillFold(owner);
        if (fold == 0) return rest;
        Vec3 forward = Vec3.directionFromRotation(0, owner.yBodyRot);
        return PrimeDrill.fold(rest, inner.subtract(center), forward, arm.getArmType(), fold);
    }

    static Frame frame(Vec3 center, SkeletronPrimeArm arm, float yaw, PrimeArmRotation rotation, float partialTick) {
        int role = arm.getArmType();
        double height = role == SkeletronPrimeArm.SAW || role == SkeletronPrimeArm.LASER ? SHOULDER_HEIGHT : -SHOULDER_HEIGHT;
        Vec3 shoulder = center.add(arm.formationSide(yaw).scale(SHOULDER_WIDTH)).add(0, height, 0);
        SkeletronPrime boss = arm.getOwner();
        if (boss != null && boss.drilling()) {
            PrimeDrill drill = PrimeDrill.sample(boss, yaw, partialTick);
            Vec3 radial = shoulder.subtract(center);
            shoulder = center.add(drill.rotate(radial));
            rotation = drill.rotate(rotation);
        }
        Vec3 upper = new Vec3(rotation.upper().transform(new Vector3f(-1, 0, 0)));
        Vec3 lower = new Vec3(rotation.lower().transform(new Vector3f(-1, 0, 0)));
        Vec3 elbow = shoulder.add(upper.scale(UPPER_LENGTH));
        Vec3 start = elbow.add(lower.scale(ELBOW_GAP));
        Vec3 wrist = start.add(lower.scale(LOWER_ELBOW.x - LOWER_HAND.x));
        Vec3 forward = new Vec3(rotation.hand().transform(new Vector3f(0, 0, -1)));
        Vec3 tip = wrist.add(lower.scale(WEAPON_CLEARANCE)).add(forward.scale(WEAPON_FORWARD_OFFSET));
        return new Frame(shoulder, elbow, start, wrist, rotation.upper(), rotation.lower(), new WeaponPose(tip, rotation.hand()));
    }

    /// 先排除臂展外的目标，再按挥击时的肘角和避让头部的限制计算锯心。
    static boolean canSweep(SkeletronPrimeArm arm, SkeletronPrime owner, AABB target) {
        Vec3 center = owner.getBoundingBox().getCenter();
        double scale = owner.getScale();
        Vec3 side = arm.formationSide(owner.yBodyRot);
        Vec3 shoulder = side.scale(SHOULDER_WIDTH).add(0, SHOULDER_HEIGHT, 0);
        Vec3 goal = target.getCenter().subtract(center).scale(1 / scale);
        if (goal.distanceToSqr(shoulder) > SAW_REACH * SAW_REACH) return false;
        Vec3 forward = Vec3.directionFromRotation(0, owner.yBodyRot);
        if (goal.dot(forward) < 0 || goal.dot(side) < -0.85) return false;
        SkeletronPrimeArmPose pose = solveSaw(Vec3.ZERO, shoulder, goal, side, forward, FORMATION_UP, 0, 0, false);
        Vec3 upper = pose.upperEnd.subtract(shoulder);
        Vec3 elbow = shoulder.add(upper.scale(UPPER_LENGTH));
        Vec3 lower = pose.outer.subtract(pose.lowerEnd);
        lower = limitElbowSweep(Vec3.ZERO, elbow, lower, upper, Vec3.ZERO, FORMATION_UP);
        Vec3 blade = center.add(elbow.add(lower.scale(SAW_LOWER)).scale(scale));
        // 取锯头碰撞箱最短的半轴，避免依赖某个特定的锯片朝向才能命中。
        double radius = 0.85 * scale;
        return target.distanceToSqr(blade) <= radius * radius;
    }

    private Quaternionf handRotation(SkeletronPrimeArm arm, SkeletronPrime owner, Quaternionf forearm) {
        Vec3 forward = arm.aimDirection(1);
        float weight = arm.idlePoseWeight(1);
        Quaternionf idle = new Quaternionf(forearm).rotateY(Mth.HALF_PI);
        Vec3 idleAxis = new Vec3(idle.transform(new Vector3f(0, 0, -1)));
        if (arm.getArmType() == SkeletronPrimeArm.SAW) {
            Quaternionf aim = weaponFacing(forward);
            float turn = 2 * (float) Math.acos(Mth.clamp(Math.abs(idle.dot(aim)), 0, 1));
            float blend = (1 - weight) * Math.min(1, (60 * Mth.DEG_TO_RAD) / Math.max(0.001F, turn));
            return idle.slerp(aim, blend);
        }
        float yaw = owner.yBodyRot;
        Vec3 bossForward = Vec3.directionFromRotation(0, yaw);
        if (arm.getArmType() == SkeletronPrimeArm.VICE || arm.getArmType() == SkeletronPrimeArm.CANNON) {
            // 武器可转向，但不能绕过腕轴把整个壳体翻回前臂。
            Vec3 rest = arm.formationSide(yaw).add(bossForward.scale(0.85)).add(up.scale(-0.10)).normalize();
            Vec3 desired = forward.lerp(rest, weight).normalize();
            Vec3 direction = desired.add(idleAxis.scale(Math.max(0, LOWER_WRIST_FORWARD_MIN - desired.dot(idleAxis)))).normalize();
            return weaponFacing(direction);
        }
        Vec3 turnAxis = idleAxis.cross(bossForward);
        if (turnAxis.lengthSqr() > 1.0E-8) {
            float separation = (float) Math.atan2(turnAxis.length(), idleAxis.dot(bossForward));
            float angle = Math.min(IDLE_FORWARD_ANGLE * Mth.DEG_TO_RAD, separation);
            idle.premul(new Quaternionf().rotationAxis(angle, turnAxis.normalize().toVector3f()));
        }
        return weaponFacing(forward).slerp(idle, weight);
    }

    private static Vec3 flexLowerArm(Vec3 restUpper, Vec3 upper, Vec3 restLower, Vec3 forward, Vec3 requested, float aimWeight) {
        // 肩转动时带动肘的局部参考系，再在该参考系内混合肘的屈伸角和屈肘平面。
        Quaternionf shoulder = new Quaternionf().rotationTo(restUpper.toVector3f(), upper.toVector3f());
        Vec3 aimBend = new Vec3(shoulder.transform(forward.toVector3f())).normalize();
        Vec3 restBend = restLower.subtract(restUpper.scale(restLower.dot(restUpper))).normalize();
        restBend = new Vec3(shoulder.transform(restBend.toVector3f())).normalize();
        double planeTurn = Math.atan2(upper.dot(restBend.cross(aimBend)), restBend.dot(aimBend));
        Vec3 bend = restBend.scale(Math.cos(planeTurn * aimWeight))
                .add(upper.cross(restBend).scale(Math.sin(planeTurn * aimWeight)));
        double restFlex = Math.acos(Mth.clamp(restUpper.dot(restLower), -1, 1));
        double aimFlex = Math.atan2(Math.max(0, requested.dot(aimBend)), Math.max(0.15, requested.dot(upper)));
        double flex = Mth.lerp(aimWeight, restFlex, aimFlex);
        return upper.scale(Math.cos(flex)).add(bend.scale(Math.sin(flex)));
    }

    private static SkeletronPrimeArmPose solveSaw(Vec3 center, Vec3 shoulder, Vec3 hand, Vec3 side, Vec3 forward, Vec3 up, float idleWeight, double hover, boolean chop) {
        Vec3 delta = hand.subtract(shoulder);
        // 横扫可以从外侧切到身体中线；劈黑洞时锯手留在黑洞臂一侧。
        double sideLimit = chop ? 0.15 : -SHOULDER_WIDTH;
        delta = delta.add(side.scale(Math.max(0, sideLimit - delta.dot(side))))
                .add(forward.scale(Math.max(0, 0.35 - delta.dot(forward))));
        Vec3 direction = delta.normalize();
        Vec3 pole = chop ? side.subtract(forward) : side.subtract(forward.scale(0.35));
        Vec3 bend = pole.subtract(direction.scale(pole.dot(direction))).normalize();
        double upper = UPPER_LENGTH;
        double lower = LOWER_ELBOW.x - LOWER_HAND.x;
        double totalLower = SAW_LOWER;
        double reach = Mth.clamp(delta.length(), SAW_MIN_REACH, SAW_REACH);
        double along = (upper * upper - totalLower * totalLower + reach * reach) / (2 * reach);
        Vec3 upperRod = direction.scale(along).add(bend.scale(Math.sqrt(upper * upper - along * along)));
        Vec3 lowerDirection = direction.scale(reach).subtract(upperRod).normalize();
        Vec3 armUp = direction.cross(bend).normalize();
        Vec3 upperDirection = upperRod.normalize();
        // 圆锯待机与同排激光臂镜像展开，挥击路径沿用同一套关节解算。
        Vec3 restUpper = side.add(up.scale(1.54)).normalize();
        Vec3 restElbow = shoulder.add(restUpper.scale(upper));
        Vec3 restLower = side.add(up.scale(0.64 + 0.35 * hover)).add(forward.scale(0.38)).normalize();
        restLower = limitElbowSweep(center, restElbow, restLower, restUpper, Vec3.ZERO, up);
        upperDirection = upperDirection.lerp(restUpper, idleWeight).normalize();
        lowerDirection = lowerDirection.lerp(restLower, idleWeight).normalize();
        Vec3 wrist = shoulder.add(upperDirection.scale(upper)).add(lowerDirection.scale(lower + ELBOW_GAP));
        return new SkeletronPrimeArmPose(shoulder, shoulder.add(upperDirection),
                wrist, wrist.subtract(lowerDirection), armUp.lerp(up, idleWeight).normalize());
    }

    private static Vec3 limitElbowSweep(Vec3 center, Vec3 upperTip, Vec3 requested, Vec3 neutral, Vec3 angles, Vec3 up) {
        if (clearsHead(center, upperTip, requested, angles, up)) return requested;

        // 只限制绕肘的转角，肩轴和上臂长度都由上游姿态决定。
        double unsafe = 0;
        double safe = 1;
        for (int i = 0; i < 8; i++) {
            double blend = (unsafe + safe) * 0.5;
            Vec3 direction = requested.lerp(neutral, blend).normalize();
            if (clearsHead(center, upperTip, direction, angles, up)) safe = blend;
            else unsafe = blend;
        }
        return requested.lerp(neutral, safe).normalize();
    }

    private static boolean clearsHead(Vec3 center, Vec3 upperTip, Vec3 direction, Vec3 angles, Vec3 up) {
        if (direction.lengthSqr() < 1.0E-8) return false;
        Vec3 elbow = upperTip.add(direction.scale(ELBOW_GAP));
        double reach = LOWER_ELBOW.x - LOWER_HAND.x + WEAPON_CLEARANCE + WEAPON_FORWARD_OFFSET;
        Vec3 end = rodTip(elbow, direction.scale(-1), angles, up, -reach);
        Vec3 path = end.subtract(elbow);
        double closest = Mth.clamp(center.subtract(elbow).dot(path) / path.lengthSqr(), 0, 1);
        return elbow.add(path.scale(closest)).distanceToSqr(center) >= HEAD_SWEEP_CLEARANCE * HEAD_SWEEP_CLEARANCE;
    }

    private static Vec3 rodTip(Vec3 start, Vec3 axis, Vec3 angles, Vec3 up, double length) {
        if (angles.lengthSqr() == 0) return start.add(axis.normalize().scale(length));
        Quaternionf rotation = segmentRotation(axis.normalize(), angles, up);
        return start.add(new Vec3(rotation.transform(new Vector3f((float) length, 0, 0))));
    }

    private static Quaternionf align(Quaternionf rotation, Vector3f axis, Vec3 goal) {
        return new Quaternionf().rotationTo(rotation.transform(axis), goal.toVector3f()).mul(rotation).normalize();
    }

    private static Vec3 limitBend(Vec3 parent, Vec3 child, double angle) {
        double dot = parent.dot(child);
        if (dot >= Math.cos(angle)) return child;
        Vec3 tangent = child.subtract(parent.scale(dot));
        if (tangent.lengthSqr() < 1.0E-8) return parent;
        return parent.scale(Math.cos(angle)).add(tangent.normalize().scale(Math.sin(angle)));
    }

    public record ArmPose(Vec3 upper, Vec3 lower) {}

    public record WeaponPose(Vec3 center, Quaternionf orientation) {
        public Vec3 forward() {
            return new Vec3(orientation.transform(new Vector3f(0, 0, -1)));
        }

        public Vec3 vortexCenter() {return center.add(forward().scale(5));}

        public Vec3 muzzle(int armType) {
            // 黑洞发生器的正面在局部 Z=-50.5 像素，激光与火炮沿用各自共用的炮口距离。
            double front = armType == SkeletronPrimeArm.VICE ? 50.5 : 54.0;
            double muzzleDistance = front / 16 - WEAPON_MODEL_BACK_OFFSET;
            return center.add(forward().scale(muzzleDistance));
        }
    }

    public record Frame(Vec3 shoulder, Vec3 elbow, Vec3 lowerStart, Vec3 wrist,
                        Quaternionf upperRotation,
                        Quaternionf lowerRotation, WeaponPose weapon) {
        void updateBounds(SkeletronPrimeArm arm, Vec3 origin, double scale) {
            arm.updateRodBoxes(origin.add(shoulder.scale(scale)), origin.add(elbow.scale(scale)),
                    origin.add(wrist.scale(scale)), origin.add(lowerStart.scale(scale)), 0.55 * scale);
            Vec3 center = origin.add(weapon.center().scale(scale));
            // 武器头以自身局部轴计算包围范围，避免把轴向长度再当成三轴余量。
            float halfWidth = arm.getArmType() == SkeletronPrimeArm.SAW ? 0.95F : 0.85F;
            Vec3 x = new Vec3(weapon.orientation().transform(new Vector3f(halfWidth, 0, 0)));
            Vec3 y = new Vec3(weapon.orientation().transform(new Vector3f(0, 0.85F, 0)));
            Vec3 z = weapon.forward().scale(1.75);
            Vec3 extent = new Vec3(Math.abs(x.x) + Math.abs(y.x) + Math.abs(z.x),
                    Math.abs(x.y) + Math.abs(y.y) + Math.abs(z.y), Math.abs(x.z) + Math.abs(y.z) + Math.abs(z.z)).scale(scale);
            arm.setBoundingBox(new AABB(center.subtract(extent), center.add(extent)));
        }
    }
}
