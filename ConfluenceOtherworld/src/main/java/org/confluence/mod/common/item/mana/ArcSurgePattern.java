package org.confluence.mod.common.item.mana;

import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.confluence.mod.util.ConductorArcPath;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.SplittableRandom;
import java.util.function.BiFunction;

/** Common/server-safe discharge geometry. Every transmitted line is also an attack line. */
public final class ArcSurgePattern {
    public static final double RANGE = 32, HALF_ANGLE = 20, HIT_RADIUS = 0.16;
    /** 每次放电的间隔（tick）：伤害结算与线段下发同拍，客户端停留由 ARC_SURGE_LIFETIME_TICKS 决定。 */
    public static final int CAST_TICKS = 2;
    /** 每次放电随机生成 1–2 条主干。 */
    public static final int MIN_TRUNKS = 1, MAX_TRUNKS = 2;
    public record Target(int id, Vec3 point, AABB bounds) {}
    /** depth selects the material band; parent/rootIndex retain an arbitrarily deep feeder hierarchy. */
    public record Path(int depth, int parent, int rootIndex, List<Vec3> points) {
        public Path {
            points = List.copyOf(points);
            if (depth < 0 || depth > 2 || points.size() < 2 || points.size() > 96)
                throw new IllegalArgumentException("Invalid red glove path");
        }
    }
    private ArcSurgePattern() {}

    public static int trunkCount(long seed) {
        return new SplittableRandom(seed).nextInt(MIN_TRUNKS, MAX_TRUNKS + 1);
    }

    public static boolean inRange(Vec3 source, Vec3 look, Vec3 point) {
        Vec3 delta = point.subtract(source);
        if (delta.lengthSqr() < 1.0E-10) return true;
        return delta.lengthSqr() <= RANGE * RANGE
                && delta.normalize().dot(look.normalize()) >= Math.cos(Math.toRadians(HALF_ANGLE));
    }

    public static Vec3 emissionOrigin(Player player, float partialTick) {
        Vec3 eye = player.getEyePosition(partialTick);
        Vec3 forward = player.getViewVector(partialTick);
        Vec3 right = Vec3.directionFromRotation(0, player.getViewYRot(partialTick) + 90);
        Vec3 up = right.cross(forward);
        double handOffset = player.getMainArm() == HumanoidArm.RIGHT ? 0.34 : -0.34;
        Vec3 hand = eye.add(forward.scale(0.78)).add(right.scale(handOffset)).subtract(up.scale(0.31));
        // 贴墙施法时把发射点留在墙的玩家侧。
        return player.level().clip(new ClipContext(eye, hand, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.ANY, player)).getLocation();
    }

    public static List<Path> create(Vec3 source, Vec3 look, long seed, List<Target> targets,
                                    BiFunction<Vec3, Vec3, Vec3> clipper) {
        return create(source, look, seed, targets, clipper, (a, b) -> Vec3.ZERO);
    }
    public static List<Path> create(Vec3 source, Vec3 look, long seed, List<Target> targets,
                                    BiFunction<Vec3, Vec3, Vec3> clipper,
                                    BiFunction<Vec3, Vec3, Vec3> normalAt) {
        List<Path> paths = new ArrayList<>();
        var random = new SplittableRandom(seed);
        int count = random.nextInt(MIN_TRUNKS, MAX_TRUNKS + 1);
        Vec3 forward = look.normalize(), side = perpendicular(forward), up = forward.cross(side).normalize();
        var visible = targets.stream().filter(t -> inRange(source, forward, t.point)
                && clear(source, t.point, clipper)).toList();
        if (!visible.isEmpty()) count = Math.min(count, visible.size());
        var distribution = distributeTargets(source, forward, count, visible);
        double rotation = random.nextDouble(0, Math.PI * 2);
        for (int i = 0; i < count; i++) {
            double angle = rotation + i * Math.PI * 2 / count + random.nextDouble(-0.16, 0.16);
            double radius = Math.sqrt((i + 0.3 + random.nextDouble(0.4)) / count) * Math.tan(Math.toRadians(HALF_ANGLE));
            Vec3 direction = i == 0 ? forward : forward.add(side.scale(Math.cos(angle) * radius))
                    .add(up.scale(Math.sin(angle) * radius * 0.40)).normalize();
            var group = distribution.groups.get(i);
            if (!group.isEmpty()) {
                Vec3 center = Vec3.ZERO;
                for (Target target : group) center = center.add(target.point);
                Vec3 aim = center.scale(1.0 / group.size()).subtract(source);
                if (aim.lengthSqr() > 1.0E-10) direction = aim.normalize();
            }
            Vec3 intended = source.add(direction.scale(RANGE)), hit = clipper.apply(source, intended);
            Vec3 normal = hit.distanceToSqr(intended) > 1.0E-8 ? normalAt.apply(source, intended) : Vec3.ZERO;
            List<Vec3> guide;
            if (normal.lengthSqr() > 0.5) {
                guide = new ArrayList<>(ConductorArcPath.wave(ConductorArcPath.create(source, hit, normal, 32), normal, seed + i * 7919L, 0));
                var fractal = jagged(source, hit, 32, seed + i * 7919L, Math.min(2, Math.max(0.2, source.distanceTo(hit) * 0.06)));
                for (int vertex = 1; vertex < guide.size() - 2; vertex++) {
                    Vec3 offset = fractal.get(vertex).subtract(source.lerp(hit, vertex / 32.0));
                    double height = Math.max(0, guide.get(vertex).subtract(hit).dot(normal));
                    double inward = -offset.dot(normal);
                    if (inward > height * 0.7 && inward > 1.0E-10) offset = offset.scale(height * 0.7 / inward);
                    guide.set(vertex, guide.get(vertex).add(offset));
                }
            } else guide = jagged(source, intended, 32, seed + i * 7919L, 1.92);
            if (!group.isEmpty() && count > 1 && normal.lengthSqr() < 0.5) {
                // Separate the targeted channels before they reach the group; keep the seeded bends.
                double lane = (i - (count - 1) * 0.5) * 3;
                for (int vertex = 1; vertex < guide.size() - 1; vertex++) {
                    double t = vertex / (double) (guide.size() - 1);
                    guide.set(vertex, guide.get(vertex).add(distribution.axis.scale(lane * Math.sin(Math.PI * t))));
                }
            }
            List<Vec3> points = clipped(guide, clipper);
            if (!group.isEmpty() && count > 1 && normal.lengthSqr() < 0.5) {
                var foreign = visible.stream().filter(t -> !group.contains(t)).toList();
                points = avoidForeignHits(source, intended, points, seed + i * 7919L, distribution.axis,
                        (i - (count - 1) * 0.5) * 5, foreign, clipper);
            }
            paths.add(new Path(0, -1, -1, points));
        }
        // A very narrow aperture can stop every random trunk right at the muzzle.
        // Keep the same trunk count, but guide one existing trunk through a verified opening.
        if (paths.stream().noneMatch(path -> !roots(path.points).isEmpty())) {
            for (Target target : targets) {
                if (target.point.distanceToSqr(source) < 1.0E-8 || !inRange(source, forward, target.point)
                        || !clear(source, target.point, clipper)) continue;
                Vec3 direction = target.point.subtract(source).normalize();
                paths.set(0, new Path(0, -1, -1, clipped(straight(source, source.add(direction.scale(RANGE)), 32), clipper)));
                break;
            }
        }
        ArcSurgeSteinerTree.connect(paths, source, forward, seed, visible, clipper, distribution);
        if (paths.size() == count) {
            // One short decorative branch; target connections above are never dropped.
            Path parent = paths.get(0);
            List<Integer> roots = roots(parent.points);
            if (!roots.isEmpty()) {
                int vertex = selectBend(parent.points, roots, random);
                Vec3 root = parent.points.get(vertex);
                Vec3 tip = root.add(forward.scale(1.2)).add(side.scale(0.7)).add(up.scale(0.25));
                var branchPoints = clipped(jagged(root, tip, 4, seed + 301, 0.12), clipper);
                paths.add(new Path(1, 0, vertex, branchPoints));
            }
        }
        return List.copyOf(paths);
    }

    record TargetDistribution(Vec3 axis, List<List<Target>> groups) {}

    /** Balanced contiguous angular groups keep nearby enemies together without one greedy tree taking all of them. */
    static TargetDistribution distributeTargets(Vec3 source, Vec3 look, int count, List<Target> visible) {
        Vec3 side = perpendicular(look), up = look.cross(side).normalize();
        var sideRange = visible.stream().mapToDouble(t -> t.point.subtract(source).normalize().dot(side)).summaryStatistics();
        var upRange = visible.stream().mapToDouble(t -> t.point.subtract(source).normalize().dot(up)).summaryStatistics();
        // A tiny eye/target-height offset in a straight row must not turn the fan downward into the floor.
        double verticalSpan = upRange.getMax() - upRange.getMin();
        Vec3 axis = !visible.isEmpty() && verticalSpan > 0.015 && verticalSpan > sideRange.getMax() - sideRange.getMin()
                ? up : side;
        var ordered = visible.stream().sorted(Comparator
                .comparingDouble((Target t) -> t.point.subtract(source).normalize().dot(axis))
                .thenComparingDouble(t -> t.point.distanceToSqr(source)).thenComparingInt(Target::id)).toList();
        List<List<Target>> groups = new ArrayList<>();
        for (int i = 0; i < count; i++) groups.add(new ArrayList<>());
        for (int i = 0; i < ordered.size(); i++) groups.get(i * count / ordered.size()).add(ordered.get(i));
        return new TargetDistribution(axis, groups.stream().map(List::copyOf).toList());
    }

    /** Keep collision-bearing geometry away from other groups, rather than filtering their damage afterward. */
    static List<Vec3> avoidForeignHits(Vec3 source, Vec3 tip, List<Vec3> initial, long seed, Vec3 axis, double bow,
                                     List<Target> foreign, BiFunction<Vec3, Vec3, Vec3> clipper) {
        List<Vec3> best = initial;
        int bestHits = foreignHits(best, foreign);
        double amplitude = Math.min(1.92, source.distanceTo(tip) * 0.06);
        for (int attempt = 0; attempt < 6 && bestHits > 0; attempt++) {
            var candidate = jagged(source, tip, 32, seed + (attempt + 1) * 65537L, amplitude);
            for (int i = 1; i < candidate.size() - 1; i++)
                candidate.set(i, candidate.get(i).add(axis.scale(bow * Math.sin(Math.PI * i / (candidate.size() - 1)))));
            boolean visible = true;
            for (int i = 1; i < candidate.size(); i++) if (!clear(candidate.get(i - 1), candidate.get(i), clipper)) {
                visible = false; break;
            }
            if (!visible) continue;
            int hits = foreignHits(candidate, foreign);
            if (hits < bestHits) { best = List.copyOf(candidate); bestHits = hits; }
        }
        return best;
    }

    private static int foreignHits(List<Vec3> points, List<Target> foreign) {
        var path = List.of(new Path(0, -1, -1, points));
        int hits = 0;
        for (Target target : foreign) if (intersects(path, target.bounds)) hits++;
        return hits;
    }

    /** 所有已下发线段的整体包围盒，按接触半径外扩，供沿路径取实体使用。 */
    public static AABB bounds(List<Path> paths) {
        double minX = Double.POSITIVE_INFINITY, minY = minX, minZ = minX;
        double maxX = Double.NEGATIVE_INFINITY, maxY = maxX, maxZ = maxX;
        for (Path path : paths) for (Vec3 point : path.points) {
            minX = Math.min(minX, point.x); minY = Math.min(minY, point.y); minZ = Math.min(minZ, point.z);
            maxX = Math.max(maxX, point.x); maxY = Math.max(maxY, point.y); maxZ = Math.max(maxZ, point.z);
        }
        if (minX > maxX) return new AABB(0, 0, 0, 0, 0, 0);
        return new AABB(minX, minY, minZ, maxX, maxY, maxZ).inflate(HIT_RADIUS);
    }

    public static boolean intersects(List<Path> paths, AABB bounds) {
        return intersects(paths, bounds, HIT_RADIUS);
    }
    public static boolean intersects(List<Path> paths, AABB bounds, double radius) {
        AABB hitbox = bounds.inflate(radius);
        for (Path path : paths) for (int i = 1; i < path.points.size(); i++) {
            Vec3 a = path.points.get(i - 1), b = path.points.get(i);
            if (a.distanceToSqr(b) < 1.0E-12) continue;
            if (hitbox.contains(a) || hitbox.contains(b) || hitbox.clip(a, b).isPresent()) return true;
        }
        return false;
    }

    /** Roots are chosen by true polyline arc length, not by an uneven vertex index. */
    public static List<Integer> roots(List<Vec3> points) {
        double length = length(points), distance = 0;
        List<Integer> result = new ArrayList<>();
        if (length < 1.0E-6) return result;
        for (int i = 1; i < points.size() - 1; i++) {
            distance += points.get(i - 1).distanceTo(points.get(i));
            if (distance >= length * 0.25 && distance <= length * 0.75) result.add(i);
        }
        return result;
    }

    public static double length(List<Vec3> points) {
        double length = 0;
        for (int i = 1; i < points.size(); i++) length += points.get(i - 1).distanceTo(points.get(i));
        return length;
    }

    /** Favor bends among similarly reachable target connections; visibility checks still decide legality. */
    static double rootCost(List<Vec3> points, int vertex, double distanceCost) {
        double turn = bendStrength(points, vertex);
        return distanceCost - 3 * turn / (turn + 0.04);
    }

    public static int selectBend(List<Vec3> points, int first, int last, SplittableRandom random) {
        List<Integer> candidates = new ArrayList<>();
        for (int i = first; i <= last; i++) candidates.add(i);
        return selectBend(points, candidates, random);
    }

    public static int selectBend(List<Vec3> points, List<Integer> candidates, SplittableRandom random) {
        if (candidates.isEmpty()) throw new IllegalArgumentException("Branch needs an interior junction");
        double total = 0;
        for (int index : candidates) total += bendWeight(points, index);
        double choice = random.nextDouble() * total;
        for (int index : candidates) {
            choice -= bendWeight(points, index);
            if (choice <= 0) return index;
        }
        return candidates.get(candidates.size() - 1);
    }

    private static double bendWeight(List<Vec3> points, int index) {
        double turn = bendStrength(points, index);
        return 0.000001 + turn * turn;
    }

    private static double bendStrength(List<Vec3> points, int index) {
        Vec3 before = points.get(index).subtract(points.get(index - 1)).normalize();
        Vec3 after = points.get(index + 1).subtract(points.get(index)).normalize();
        return 1 - Math.max(-1, Math.min(1, before.dot(after)));
    }

    private static boolean clear(Vec3 a, Vec3 b, BiFunction<Vec3, Vec3, Vec3> clipper) {
        return clipper.apply(a, b).distanceToSqr(b) < 1.0E-8;
    }

    private static List<Vec3> clipped(List<Vec3> points, BiFunction<Vec3, Vec3, Vec3> clipper) {
        List<Vec3> result = new ArrayList<>(); result.add(points.get(0));
        for (int i = 1; i < points.size(); i++) {
            Vec3 end = clipper.apply(result.get(result.size() - 1), points.get(i));
            result.add(end);
            if (end.distanceToSqr(points.get(i)) > 1.0E-8) break;
        }
        if (result.size() < 2) result.add(result.get(0));
        if (result.size() == 2 && result.get(0).distanceToSqr(result.get(1)) > 1.0E-12)
            result.add(1, result.get(0).lerp(result.get(1), 0.5));
        return List.copyOf(result);
    }

    public static List<Vec3> jagged(Vec3 a, Vec3 b, int segments, long seed, double amplitude) {
        var random = new SplittableRandom(seed);
        Vec3 axis = b.subtract(a).normalize(), side = perpendicular(axis), up = axis.cross(side).normalize();
        List<Vec3> result = new ArrayList<>(List.of(a, b));
        // Deterministic midpoint displacement, matching the skill's fixed-endpoint topology.
        while (result.size() - 1 < segments) {
            List<Vec3> refined = new ArrayList<>(); refined.add(result.get(0));
            for (int i = 1; i < result.size(); i++) {
                Vec3 previous = result.get(i - 1), next = result.get(i);
                double limit = Math.min(amplitude, previous.distanceTo(next) * 0.28);
                refined.add(previous.lerp(next, 0.5).add(side.scale(random.nextDouble(-1, 1) * limit))
                        .add(up.scale(random.nextDouble(-1, 1) * limit * 0.7)));
                refined.add(next);
            }
            result = refined; amplitude *= 0.6;
        }
        double length = a.distanceTo(b);
        for (int i = 1; i < result.size() - 1; i++) {
            double t = i / (double) (result.size() - 1);
            Vec3 center = a.lerp(b, t), delta = result.get(i).subtract(center);
            delta = delta.subtract(axis.scale(delta.dot(axis)));
            double limit = length * 0.2 * Math.sin(Math.PI * t);
            if (delta.length() > limit) delta = delta.scale(limit / delta.length());
            result.set(i, center.add(delta));
        }
        return result;
    }

    private static List<Vec3> straight(Vec3 a, Vec3 b, int segments) {
        List<Vec3> result = new ArrayList<>();
        for (int i = 0; i <= segments; i++) result.add(a.lerp(b, i / (double) segments));
        return result;
    }

    private static Vec3 perpendicular(Vec3 axis) {
        return axis.cross(Math.abs(axis.y) < 0.9 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0)).normalize();
    }
}
