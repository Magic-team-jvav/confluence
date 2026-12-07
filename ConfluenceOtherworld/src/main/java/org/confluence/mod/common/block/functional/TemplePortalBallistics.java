package org.confluence.mod.common.block.functional;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.animal.FlyingAnimal;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;
import org.confluence.mod.util.OverworldUtils;

import java.util.ArrayList;
import java.util.Comparator;

/** 返回门的离散弹道求解及连续扫掠检测；只赋予初速度，不逐 tick 接管玩家或 AI。 */
final class TemplePortalBallistics {
    private static final double EPSILON = 1.0E-6;
    private static final int MAX_FLIGHT_TICKS = 60;

    record Launch(Vec3 position, Vec3 velocity) {}

    /** 原生空中运动参数；不假定所有生物都使用固定 0.08 的重力。 */
    record Physics(double gravity, double horizontalDrag, double verticalDrag, boolean slowFalling, int levitation) {
        static Physics of(LivingEntity entity) {
            var levitation = entity.getEffect(MobEffects.LEVITATION);
            return new Physics(entity.getGravity(), entity.shouldDiscardFriction() ? 1 : (double) 0.91F,
                    entity.shouldDiscardFriction() ? 1 : entity instanceof FlyingAnimal ? (double) 0.91F : (double) 0.98F,
                    entity.hasEffect(MobEffects.SLOW_FALLING), levitation == null ? -1 : levitation.getAmplifier());
        }

        double nextVertical(double velocity) {
            if (levitation >= 0) return (velocity + (0.05 * (levitation + 1) - velocity) * 0.2) * verticalDrag;
            double acceleration = slowFalling && velocity <= 0 ? Math.min(gravity, 0.01) : gravity;
            return (velocity - acceleration) * verticalDrag;
        }

        Vec3 nextVelocity(Vec3 velocity) {
            return new Vec3(velocity.x * horizontalDrag, nextVertical(velocity.y), velocity.z * horizontalDrag);
        }

        Vec3 solve(Vec3 displacement, int ticks) {
            // 水平方向满足 v(k+1)=q*v(k)，N tick 位移为 v(0)*(1-q^N)/(1-q)。
            // 直接反解初速度，避免使用连续抛物线后被原版空气阻力缩短射程。
            double horizontalSum = geometricSum(horizontalDrag, ticks);
            double vertical;
            if (!slowFalling && levitation < 0) {
                // 垂直方向先移动，再施加重力和阻力：v(k+1)=r*(v(k)-g)。
                // 累加可得 dy=A*v(0)-g*r*(N-A)/(1-r)，其中 A=(1-r^N)/(1-r)。
                double sum = geometricSum(verticalDrag, ticks);
                vertical = Math.abs(1 - verticalDrag) < EPSILON
                        ? displacement.y / ticks + gravity * (ticks - 1) * 0.5
                        : (displacement.y + gravity * verticalDrag * (ticks - sum) / (1 - verticalDrag)) / sum;
            } else {
                // 缓降在速度变为向下时改变重力，漂浮也会改变递推式，不能套常重力公式。
                // 固定 N 后位移对初始竖直速度仍单调，用二分反解；24 步误差小于百万分之一。
                double low = -3.8, high = 3.8;
                for (int step = 0; step < 24; step++) {
                    double middle = (low + high) * 0.5, velocity = middle, height = 0;
                    for (int tick = 0; tick < ticks; tick++) { height += velocity; velocity = nextVertical(velocity); }
                    if (height < displacement.y) low = middle;
                    else high = middle;
                }
                vertical = (low + high) * 0.5;
            }
            // 原生速度包按 1/8000 量化；预先量化后验证，客户端收到的弹道才与验证一致。
            return quantize(new Vec3(displacement.x / horizontalSum, vertical, displacement.z / horizontalSum));
        }
    }

    private record Candidate(Vec3 velocity, int ticks) {}

    private TemplePortalBallistics() {}

    static @Nullable Launch solve(ServerLevel level, LivingEntity entity, Vec3 start, Vec3 landing) {
        // 不能用匍匐/滑翔时的矮判定箱：离门后恢复站姿仍须容得下整个实体。
        AABB local = entity.getDimensions(Pose.STANDING).makeBoundingBox(Vec3.ZERO);
        // 连续管壁中间各层的“顶面”仍埋在墙内，先拒绝这些站不下的落点，
        // 避免对每个无效墙面都生成并扫掠几十条弹道。
        if (!clearPosition(level, entity, local.move(start)) || !clearPosition(level, entity, local.move(landing))) return null;
        Physics physics = Physics.of(entity);
        var candidates = new ArrayList<Candidate>(MAX_FLIGHT_TICKS);
        for (int ticks = 4; ticks <= MAX_FLIGHT_TICKS; ticks++) {
            Vec3 velocity = physics.solve(landing.subtract(start), ticks);
            if (velocity.y > 0 && Math.abs(velocity.x) < 3.8 && velocity.y < 3.8 && Math.abs(velocity.z) < 3.8) {
                candidates.add(new Candidate(velocity, ticks));
            }
        }
        // 先试初动能最小的弧线；受阻时继续试更高/更低的弧线，而非立刻误判平台不可达。
        candidates.sort(Comparator.comparingDouble(candidate -> candidate.velocity.lengthSqr()));
        for (Candidate candidate : candidates) {
            if (clearFlight(level, entity, local, physics, start, landing, candidate)) return new Launch(start, candidate.velocity);
        }
        return null;
    }

    private static boolean clearFlight(ServerLevel level, Entity entity, AABB local, Physics physics,
                                       Vec3 start, Vec3 landing, Candidate candidate) {
        Vec3 position = start, velocity = candidate.velocity;
        for (int tick = 0; tick <= candidate.ticks + 2; tick++) {
            Vec3 next = position.add(velocity);
            boolean landed = velocity.y < 0 && position.y >= landing.y && next.y <= landing.y;
            // 量化会带来极小的落点偏差。下降到平台顶面时截断最后一段，允许接触地面，禁止穿地。
            if (landed) next = position.lerp(next, (position.y - landing.y) / -velocity.y);
            if (!clearSegment(level, entity, local, position, next)) return false;
            if (landed) {
                return Math.abs(next.x - landing.x) <= 0.1 && Math.abs(next.z - landing.z) <= 0.1
                        && clearPosition(level, entity, local.move(next));
            }
            position = next;
            velocity = physics.nextVelocity(velocity);
        }
        return false;
    }

    static boolean clearPosition(ServerLevel level, Entity entity, AABB box) {
        if (!OverworldUtils.isInBuildHeight(level, box.minY, box.maxY)
                || !level.getWorldBorder().isWithinBounds(box) || level.containsAnyLiquid(box)) return false;
        for (VoxelShape shape : level.getBlockCollisions(entity, box.deflate(EPSILON))) {
            if (!shape.isEmpty()) return false;
        }
        return true;
    }

    private static boolean clearSegment(ServerLevel level, Entity entity, AABB local, Vec3 start, Vec3 end) {
        AABB swept = local.move(start).minmax(local.move(end)).deflate(EPSILON);
        if (!OverworldUtils.isInBuildHeight(level, swept.minY, swept.maxY)
                || !level.getWorldBorder().isWithinBounds(swept) || level.containsAnyLiquid(swept)) return false;
        // 宽阶段仅枚举包围盒覆盖到的方块；窄阶段用 Minkowski 扩张，把“整个实体移动”
        // 化成“脚底参考点对扩张障碍盒的线段求交”。这是连续扫掠，不会从两次采样间漏过薄墙。
        // 必须读取实时碰撞形状：已开启的神庙门即使不是空气，其空碰撞形状也不会阻断路径。
        for (VoxelShape shape : level.getBlockCollisions(entity, swept)) {
            for (AABB obstacle : shape.toAabbs()) {
                if (sweptIntersects(start, end, local, obstacle)) return false;
            }
        }
        return true;
    }

    static boolean sweptIntersects(Vec3 start, Vec3 end, AABB local, AABB obstacle) {
        AABB expanded = new AABB(obstacle.minX - local.maxX + EPSILON, obstacle.minY - local.maxY + EPSILON,
                obstacle.minZ - local.maxZ + EPSILON, obstacle.maxX - local.minX - EPSILON,
                obstacle.maxY - local.minY - EPSILON, obstacle.maxZ - local.minZ - EPSILON);
        return expanded.contains(start) || expanded.contains(end) || expanded.clip(start, end).isPresent();
    }

    static double geometricSum(double drag, int ticks) {
        return Math.abs(1 - drag) < EPSILON ? ticks : (1 - Math.pow(drag, ticks)) / (1 - drag);
    }

    private static Vec3 quantize(Vec3 velocity) {
        return new Vec3(Math.round(velocity.x * 8000) / 8000.0, Math.round(velocity.y * 8000) / 8000.0,
                Math.round(velocity.z * 8000) / 8000.0);
    }
}
