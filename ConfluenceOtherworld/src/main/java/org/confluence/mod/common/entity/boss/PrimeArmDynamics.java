package org.confluence.mod.common.entity.boss;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;

/// 上臂转动时会带动前臂和手，停下后各段靠阻尼逐渐收稳。
/// 每条手臂单独保存上一刻的方向和速度，只在服务端推进。
final class PrimeArmDynamics {
    private static final int SUBSTEPS = 3;
    private static final double DT = 1.0 / SUBSTEPS;

    private final Link upper;
    private final Link lower;
    private final Link hand;
    private final double upperLower;
    private final double upperHand;
    private final double lowerHand;
    private final Vector3d shoulderDrag = new Vector3d();
    private final Vector3d elbowDrag = new Vector3d();
    private final Vector3d wristDrag = new Vector3d();
    private int dragTicks;
    private float fold;
    private float foldSpeed;
    private boolean initialized;

    PrimeArmDynamics(double upperLength, double lowerLength, double handLength) {
        // 肘、腕、手的相对质量为 3、2、1。上臂要带动三处重量，前臂只需带动腕和手。
        upper = new Link(upperLength, 6, 0.92);
        lower = new Link(lowerLength, 3, 0.79);
        hand = new Link(handLength, 1, 0.68);
        upperLower = upperLength * lowerLength * 3;
        upperHand = upperLength * handLength;
        lowerHand = lowerLength * handLength;
    }

    void turn(float radians) {
        upper.turn(radians);
        lower.turn(radians);
        hand.turn(radians);
    }

    /// 钻头收束量。制动后保持半收臂，连钻直接由此蓄力，结束旋转才逐渐松开。
    float drillFold(SkeletronPrime owner) {
        float goal = owner.drilling() ? (owner.drillAge(1) < PrimeDrill.BRAKE ? 1 : 0.55F) : 0;
        this.foldSpeed += (goal - fold) * 0.11F - foldSpeed * 0.45F;
        this.fold = Mth.clamp(fold + foldSpeed, 0.0F, 1.0F);
        if (fold == 0 || fold == 1) this.foldSpeed = 0;
        return fold;
    }

    void trail(Vector3d a, Vector3d b, Vector3d c, SkeletronPrimeArm arm, SkeletronPrime owner) {
        boolean spinning = owner.isSpinning() && !owner.drilling() && !owner.isParalyzed();
        this.dragTicks = owner.isParalyzed() ? 0 : Mth.clamp(dragTicks + (spinning ? 1 : -1), 0, 10);
        if (owner.isParalyzed()) {
            shoulderDrag.zero();
            elbowDrag.zero();
            wristDrag.zero();
            return;
        }

        // 保留世界空间中的运动方向。肩、肘、腕依次追赶，急停或转身时腕端最后回稳。
        Vec3 velocity = owner.getDeltaMovement();
        double factor = -1 / Math.max(SkeletronPrime.SPIN_SPEED, velocity.length());
        shoulderDrag.lerp(new Vector3d(velocity.x, velocity.y, velocity.z).mul(factor), 0.38);
        elbowDrag.lerp(shoulderDrag, 0.27);
        wristDrag.lerp(elbowDrag, 0.21);
        if (dragTicks == 0) {
            if (owner.isCastingArmSkill() || owner.drilling()) return;
            double idle = arm.idlePoseWeight(1);
            a.fma(0.10 * idle, shoulderDrag).normalize();
            b.fma(0.24 * idle, elbowDrag).normalize();
            c.fma(0.36 * idle, wristDrag).normalize();
            return;
        }

        Vec3 side = arm.formationSide(owner.yBodyRot);
        boolean top = arm.getArmType() == SkeletronPrimeArm.LASER || arm.getArmType() == SkeletronPrimeArm.SAW;
        Vector3d spread = new Vector3d(side.x, top ? 0.64 : -0.64, side.z);
        trailLink(a, spread, shoulderDrag, 0.95);
        trailLink(b, spread, elbowDrag, 2.3);
        trailLink(c, spread, wristDrag, 3.4);
    }

    private void trailLink(Vector3d goal, Vector3d spread, Vector3d drag, double strength) {
        Vector3d direction = new Vector3d(spread).fma(strength, drag);
        // 横移时仍给左右臂留出间隔，避免贴到头部。
        double outward = direction.x * spread.x + direction.z * spread.z;
        if (outward < 0.35)
            direction.add((0.35 - outward) * spread.x, 0, (0.35 - outward) * spread.z);
        goal.lerp(direction.normalize(), dragTicks / 10.0).normalize();
    }

    /// 传入上臂、前臂和手的目标方向，返回时三个向量已更新为这一刻的实际方向。
    /// 麻痹时清除惯性，避免恢复行动后接着上一次挥击甩动。
    void advance(Vector3d upperGoal, Vector3d lowerGoal, Vector3d handGoal, boolean locked, double precision) {
        if (!initialized || locked) {
            upper.reset(upperGoal);
            lower.reset(lowerGoal);
            hand.reset(handGoal);
            initialized = true;
            return;
        }
        for (int step = 0; step < SUBSTEPS; step++) {
            upper.prepare(upperGoal, lower, upperLower, hand, upperHand);
            lower.prepare(lowerGoal, upper, upperLower, hand, lowerHand);
            hand.prepare(handGoal, upper, upperHand, lower, lowerHand);
            // 三段相互牵动，每次用相邻两段刚算出的速度修正当前段。
            for (int sweep = 0; sweep < 4; sweep++) {
                upper.solve(lower, upperLower, hand, upperHand);
                lower.solve(upper, upperLower, hand, lowerHand);
                hand.solve(upper, upperHand, lower, lowerHand);
            }
            upper.integrate();
            lower.integrate();
            hand.integrate();
        }
        // 圆锯下劈时只允许小幅滞后，否则锯片会错过飞行中的黑洞。
        upper.output(upperGoal, 0.23 - 0.195 * precision);
        lower.output(lowerGoal, 0.31 - 0.275 * precision);
        hand.output(handGoal, 0.39 - 0.31 * precision);
    }

    private static final class Link {
        private final Vector3d axis = new Vector3d();
        private final Vector3d velocity = new Vector3d();
        private final Vector3d impulse = new Vector3d();
        private final double inertia;
        private final double stiffness;
        private final double inverse;

        private Link(double length, double mass, double frequency) {
            this.inertia = mass * length * length;
            this.stiffness = inertia * frequency * frequency;
            double damping = 1.8 * inertia * frequency;
            this.inverse = 1 / (inertia + DT * damping + DT * DT * stiffness);
        }

        private void turn(float radians) {
            axis.rotateY(radians);
            velocity.rotateY(radians);
        }

        private void reset(Vector3d target) {
            axis.set(target);
            velocity.zero();
        }

        private void prepare(Vector3d target, Link first, double m1, Link second, double m2) {
            impulse.set(target).sub(axis).mul(DT * stiffness).fma(inertia, velocity)
                    .fma(m1, first.velocity).fma(m2, second.velocity);
        }

        private void solve(Link first, double m1, Link second, double m2) {
            velocity.set(impulse).fma(-m1, first.velocity).fma(-m2, second.velocity).mul(inverse);
            // 去掉沿臂杆方向的速度，关节只能转动。
            velocity.fma(-axis.dot(velocity), axis);
        }

        private void integrate() {
            axis.fma(DT, velocity).normalize();
            velocity.fma(-axis.dot(velocity), axis);
        }

        private void output(Vector3d goal, double maxLag) {
            double distance = axis.distanceSquared(goal);
            if (distance > maxLag * maxLag) {
                axis.sub(goal).mul(maxLag / Math.sqrt(distance)).add(goal).normalize();
                velocity.fma(-axis.dot(velocity), axis);
            }
            goal.set(axis);
        }
    }
}
