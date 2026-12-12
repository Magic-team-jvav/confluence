package org.confluence.mod.common.entity.boss;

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

    /// 传入上臂、前臂和手的目标方向，返回时三个向量已更新为这一刻的实际方向。
    /// 头部旋转或麻痹时清除惯性，避免恢复行动后接着上一次挥击甩动。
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
