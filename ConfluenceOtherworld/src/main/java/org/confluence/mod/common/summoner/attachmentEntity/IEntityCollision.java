package org.confluence.mod.common.summoner.attachmentEntity;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.confluence.lib.util.LibEntityUtils;
import org.jetbrains.annotations.NotNull;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.*;

/// 碰撞攻击接口，为附件实体提供基于历史轨迹的精确碰撞检测与攻击触发能力。

/// @param 附件实体类型
public interface IEntityCollision<T extends AttachmentEntity> {

    /// 获取用于碰撞检测的局部碰撞盒
    @NotNull AABB getHitbox();

    /// 当碰撞检测命中目标时调用，执行具体的攻击逻辑

    /// @param hitContexts 命中上下文列表，按碰撞先后顺序排序
    void onCollisionAttack(List<HitContext> hitContexts);

    /// 是否在客户端渲染碰撞箱
    default boolean renderHitbox() {
        return true;
    }

    /// 是否启用碰撞攻击检测
    default boolean canCollideAttack() {
        return true;
    }

    /// 判断目标是否为有效的碰撞对象
    default boolean isValidCollisionTarget(T entity, Entity target) {
        return entity.getTargetCache().canKeep(target);
    }

    /// 执行基于历史轨迹的精确碰撞检测，并触发攻击
    @SuppressWarnings("unchecked")
    default void entityCollision() {
        T entity = (T) this;
        if (canCollideAttack() && !entity.getHistoryNodes().isEmpty()) {
            AttachmentEntity.CollisionPath path = entity.collisionPath();
            Vec3 origin = path.start().pos();
            Sweep sweep = buildSweep(path.start(), path.end(), path.frames(), getHitbox());
            AABB bounds = sweep.bounds().move(origin);
            List<Entity> targets = entity.getTargetCache().getHitTargets(bounds.inflate(1.0E-7),
                    target -> isValidCollisionTarget(entity, target));
            if (!targets.isEmpty()) {
                Map<Entity, SampledHit> hitPoints = new HashMap<>();
                for (Entity target : targets) {
                    AABB targetBox = target.getBoundingBox().move(-origin.x, -origin.y, -origin.z);
                    SampledHit hit = findHitPoint(sweep, targetBox, !path.frames().isEmpty());
                    if (hit != null) {
                        hitPoints.put(target, hit);
                    }
                }
                if (!hitPoints.isEmpty()) {
                    Set<UUID> identities = new HashSet<>();
                    List<HitContext> hits = hitPoints.entrySet().stream()
                            .sorted(Comparator.comparingDouble(entry -> entry.getValue().order()))
                            .filter(entry -> identities.add(LibEntityUtils.dedupeIdentity(entry.getKey()).getUUID()))
                            .map(entry -> new HitContext(entry.getKey(), entry.getValue().point().add(origin))).toList();
                    onCollisionAttack(hits);
                }
            }
        }
    }

    /** 各段相对缩放后的起点采样，共用一个总包围盒。 */
    private Sweep buildSweep(PathNode prev, PathNode current, List<RenderKeyframe> frames, AABB localBox) {
        Vec3 size = new Vec3(localBox.getXsize(), localBox.getYsize(), localBox.getZsize());
        Vec3 offset = localBox.getCenter();
        boolean hasOffset = offset.lengthSqr() > 1e-5;
        double stepSize = Math.max(Math.min(Math.min(size.x, size.y), size.z) * 0.5, 1.0E-3);
        Vector3f extents = size.toVector3f().mul(0.5f);
        Quaternionf rotation = new Quaternionf();
        Vector3f rotatedOffset = new Vector3f();
        ArrayList<SampledOBB> samples = new ArrayList<>();
        double minX = Double.POSITIVE_INFINITY;
        double minY = Double.POSITIVE_INFINITY;
        double minZ = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY;
        double maxY = Double.NEGATIVE_INFINITY;
        double maxZ = Double.NEGATIVE_INFINITY;
        PathNode from = prev;
        Vec3 start = Vec3.ZERO;
        float startTime = 0;
        Quaternionf startRotation = frames.isEmpty() ? null : prev.toQuaternion();
        for (int segment = 0; segment <= frames.size(); segment++) {
            RenderKeyframe frame = segment < frames.size() ? frames.get(segment) : null;
            PathNode to = frame == null ? current : frame.node();
            float endTime = frame == null ? 1 : frame.partialTick();
            Vec3 end = to.pos().subtract(prev.pos());
            float yawDelta = Mth.wrapDegrees(to.yaw() - from.yaw());
            float pitchDelta = Mth.wrapDegrees(to.pitch() - from.pitch());
            float rollDelta = Mth.wrapDegrees(to.roll() - from.roll());
            boolean rotates = yawDelta != 0 || pitchDelta != 0 || rollDelta != 0;
            double length = start.distanceTo(end);
            if (rotates) {
                double angle = Math.toRadians(Math.abs(yawDelta)) + Math.toRadians(Math.abs(pitchDelta)) + Math.toRadians(Math.abs(rollDelta));
                length += (offset.length() + size.length() * 0.5) * angle;
            }
            int steps = Math.max(2, (int) Math.ceil(length / stepSize));
            int sampleCount = !rotates && length == 0 ? 1 : steps + 1;
            int first = samples.isEmpty() ? 0 : 1;
            samples.ensureCapacity(samples.size() + sampleCount - first);
            Quaternionf endRotation = startRotation != null && rotates ? to.toQuaternion() : startRotation;
            for (int index = first; index < sampleCount; index++) {
                float fraction = (float) index / steps;
                boolean updateRotation = index == 0 || rotates;
                if (updateRotation) {
                    if (startRotation == null) {
                        rotation.identity()
                                .rotateY((float) Math.toRadians(-(from.yaw() + fraction * yawDelta)))
                                .rotateX((float) Math.toRadians(from.pitch() + fraction * pitchDelta))
                                .rotateZ((float) Math.toRadians(from.roll() + fraction * rollDelta));
                    } else if (index == 0 || index == steps) {
                        rotation.set(index == 0 ? startRotation : endRotation);
                    } else {
                        startRotation.slerp(endRotation, fraction, rotation);
                    }
                    if (hasOffset) {
                        rotatedOffset.set((float) offset.x, (float) offset.y, (float) offset.z).rotate(rotation);
                    }
                }
                Vector3f center = new Vector3f(
                        (float) (Mth.lerp(fraction, start.x, end.x) + rotatedOffset.x),
                        (float) (Mth.lerp(fraction, start.y, end.y) + rotatedOffset.y),
                        (float) (Mth.lerp(fraction, start.z, end.z) + rotatedOffset.z));
                OBB obb = updateRotation ? new OBB(center, extents, rotation) : new OBB(center, samples.get(samples.size() - 1).obb());
                AABB bounds = obb.getBoundingBox();
                samples.add(new SampledOBB(obb, bounds, Mth.lerp(fraction, startTime, endTime)));
                minX = Math.min(minX, bounds.minX);
                minY = Math.min(minY, bounds.minY);
                minZ = Math.min(minZ, bounds.minZ);
                maxX = Math.max(maxX, bounds.maxX);
                maxY = Math.max(maxY, bounds.maxY);
                maxZ = Math.max(maxZ, bounds.maxZ);
            }
            from = to;
            start = end;
            startTime = endTime;
            startRotation = endRotation;
        }
        return new Sweep(samples, new AABB(minX, minY, minZ, maxX, maxY, maxZ));
    }

    /** 关键帧路径可能折返，取首次命中；无关键帧时沿用距起点最近的命中点。 */
    private SampledHit findHitPoint(Sweep sweep, AABB targetBox, boolean keyframed) {
        SampledHit closest = null;
        double minDist = keyframed ? 0 : targetBox.distanceToSqr(Vec3.ZERO);
        for (SampledOBB sampled : sweep.samples()) {
            if (overlaps(sampled.bounds(), targetBox)) {
                OBB obb = sampled.obb();
                double hitX = Mth.clamp(obb.center.x, targetBox.minX, targetBox.maxX);
                double hitY = Mth.clamp(obb.center.y, targetBox.minY, targetBox.maxY);
                double hitZ = Mth.clamp(obb.center.z, targetBox.minZ, targetBox.maxZ);
                double order = keyframed ? sampled.t() : Mth.lengthSquared(hitX, hitY, hitZ);
                if ((closest == null || order < closest.order()) && obb.intersects(targetBox)) {
                    closest = new SampledHit(new Vec3(hitX, hitY, hitZ), order);
                    if (keyframed || order == minDist) {
                        break;
                    }
                }
            }
        }
        return closest;
    }

    /// 使用包含边界的比较，避免快速粗筛漏掉相切碰撞。
    private static boolean overlaps(AABB first, AABB second) {
        return first.minX <= second.maxX && first.maxX >= second.minX && first.minY <= second.maxY && first.maxY >= second.minY && first.minZ <= second.maxZ && first.maxZ >= second.minZ;
    }

    /// 采样的 OBB、其缓存包围盒和采样参数
    record SampledOBB(OBB obb, AABB bounds, float t) {
    }

    /// 完整扫掠结果及其总包围盒
    record Sweep(List<SampledOBB> samples, AABB bounds) {
    }

    record SampledHit(Vec3 point, double order) {
    }

    /// 碰撞命中上下文
    record HitContext(Entity entity, Vec3 hitPoint) {
    }
}
