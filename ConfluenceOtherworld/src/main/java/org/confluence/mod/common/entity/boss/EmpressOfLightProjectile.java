package org.confluence.mod.common.entity.boss;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.confluence.mod.common.entity.ai.SweptContactAttack;
import org.confluence.mod.common.init.entity.BossEntities;

import java.util.ArrayDeque;
import java.util.Deque;

import static org.confluence.mod.common.entity.boss.BattlePlane.*;

public class EmpressOfLightProjectile extends Projectile {
    public enum Kind {
        BOLT(67), LANCE(52), SUN(60), RAINBOW(220);

        public final int lifetime;

        Kind(int lifetime) {
            this.lifetime = lifetime;
        }
    }

    public static final double SUN_LENGTH = 42;
    private static final double LANCE_SPEED = 2.9;
    public static final double LANCE_RANGE = LANCE_SPEED * (Kind.LANCE.lifetime - 20);

    private static final EntityDataAccessor<Boolean> SPIRAL = SynchedEntityData.defineId(EmpressOfLightProjectile.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(EmpressOfLightProjectile.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> ELEVATION = SynchedEntityData.defineId(EmpressOfLightProjectile.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> ANGLE = SynchedEntityData.defineId(EmpressOfLightProjectile.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Long> START = SynchedEntityData.defineId(EmpressOfLightProjectile.class, EntityDataSerializers.LONG);
    private final Deque<Vec3> trail = new ArrayDeque<>();
    private Vec3 velocity = Vec3.ZERO;
    private boolean committed;
    private Vec3 anchor = Vec3.ZERO;

    public EmpressOfLightProjectile(EntityType<? extends Projectile> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(SPIRAL, false);
        entityData.define(KIND, 0);
        entityData.define(ELEVATION, 0F);
        entityData.define(ANGLE, 0F);
        entityData.define(START, 0L);
    }

    /// 创建由女皇统一清理的弹幕。
    ///
    /// @param boss      本场战斗的女皇
    /// @param kind      决定轨迹、伤害和寿命的弹幕类型
    /// @param pos       发射点的世界坐标
    /// @param angle     光矛用世界方位角，其余招式用竖直面内的角度，单位为弧度
    /// @param elevation 光矛仰角，单位为弧度
    static void spawn(EmpressOfLight boss, Kind kind, Vec3 pos, double angle, double elevation) {
        EmpressOfLightProjectile shot = new EmpressOfLightProjectile(BossEntities.EMPRESS_OF_LIGHT_PROJECTILE.get(), boss.level());
        shot.setOwner(boss);
        shot.entityData.set(ELEVATION, (float) elevation);
        shot.setPos(pos);
        // 彩虹以玩家上方为圆心，保留贴地穿过的弧段，避免半圈都埋在地下。
        if (kind == Kind.RAINBOW)
            shot.anchor = boss.getTarget().getBoundingBox().getCenter().add(0, 5, 0);
        shot.entityData.set(KIND, kind.ordinal());
        shot.entityData.set(ANGLE, (float) angle);
        shot.entityData.set(START, boss.level().getGameTime());
        shot.entityData.set(SPIRAL, kind == Kind.BOLT && boss.firingSpiral());
        shot.velocity = direction(angle).scale(shot.spiral() ? 0.98 : 0.72);
        if (boss.level().addFreshEntity(shot)) boss.addSubEntity(shot);
    }

    public boolean spiral() {
        return entityData.get(SPIRAL);
    }

    public Kind kind() {
        return Kind.values()[entityData.get(KIND)];
    }

    public int age() {
        return (int) Math.max(0, level().getGameTime() - entityData.get(START));
    }

    public double angle(float age) {
        return entityData.get(ANGLE) - (kind() == Kind.SUN ? Math.toRadians(20) * Mth.clamp((age - 20) / 40, 0, 1) : 0);
    }

    /// 预警、模型和服务端碰撞使用同一条三维射线。
    public Vec3 axis(float age) {
        if (kind() == Kind.SUN) return direction(angle(age));
        double yaw = angle(age);
        double pitch = entityData.get(ELEVATION);
        return new Vec3(Math.cos(yaw) * Math.cos(pitch), Math.sin(pitch), Math.sin(yaw) * Math.cos(pitch));
    }

    public Iterable<Vec3> trail() {
        return trail;
    }

    @Override
    public void tick() {
        super.tick();
        Kind kind = kind();
        int age = age();
        if (kind == Kind.RAINBOW || kind == Kind.BOLT) {
            trail.addFirst(position());
            if (trail.size() > (kind == Kind.RAINBOW ? 25 : 7)) trail.removeLast();
        }
        if (level().isClientSide) return;
        if (age >= kind.lifetime || !(getOwner() instanceof EmpressOfLight boss) || !boss.isAlive()
                || boss.isDisengageRetreating() || boss.getTarget() == null) {
            discard();
            return;
        }
        Vec3 start = position();
        Vec3 end;
        double angle = angle(age);
        switch (kind) {
            case BOLT -> {
                Vec3 target = boss.getTarget().getBoundingBox().getCenter();
                // 散开、转向拦截、锁定直飞。近身后不再追踪，给侧闪留下窗口。
                if (age < 7) {
                    velocity = spiral() ? direction(angle - age * 0.18).scale(0.92) : velocity.scale(0.94);
                } else if (!committed) {
                    // 普通光弹在发射时的竖直面内追踪；螺旋光弹保留三维拦截。
                    if (!spiral()) target = atDepth(target, start);
                    double distance = target.distanceTo(start);
                    double speed = Math.min(spiral() ? 2.35 : 2.2, velocity.length() + 0.24);
                    Vec3 intercept = target.add(boss.targetMotion().scale(Math.min(7, distance / speed)));
                    if (!spiral()) intercept = atDepth(intercept, start);
                    Vec3 delta = intercept.subtract(start);
                    Vec3 heading = velocity.normalize();
                    Vec3 desired = delta.normalize();
                    double error = Math.acos(Mth.clamp(heading.dot(desired), -1, 1));
                    double limit = age < 16 ? 0.56 : 0.22;
                    Vec3 tangent = desired.subtract(heading.scale(heading.dot(desired))).normalize();
                    if (tangent.lengthSqr() < 1e-6) {
                        Vec3 normal = spiral() ? (Math.abs(heading.y) < 0.9 ? UP : RIGHT) : NORMAL;
                        tangent = heading.cross(normal).normalize();
                    }
                    velocity = error <= limit ? desired.scale(speed)
                            : heading.scale(Math.cos(limit)).add(tangent.scale(Math.sin(limit))).scale(0.62);
                    committed = age >= 42 || distance < 3.6 && error < limit;
                }
                end = start.add(velocity);
                setPos(end);
            }
            case RAINBOW -> {
                double turn = angle - age * 0.062;
                double radius = 8 + 6 * Math.cos(age * 0.054);
                Vec3 orbit = anchor.add(direction(turn).scale(radius));
                end = start.lerp(orbit, Math.min(1, 0.78 / Math.max(0.01, start.distanceTo(orbit))));
                setPos(end);
            }
            case SUN -> {
                start = boss.getBoundingBox().getCenter();
                setPos(start);
                end = start.add(axis(age).scale(SUN_LENGTH));
            }
            case LANCE -> {
                end = age < 20 ? start : start.add(axis(age).scale(LANCE_SPEED));
                setPos(end);
            }
            default -> throw new IllegalStateException();
        }
        Vec3 motion = kind == Kind.SUN || kind == Kind.LANCE ? axis(age) : end.subtract(start);
        setYRot((float) Math.toDegrees(Math.atan2(-motion.x, motion.z)));
        setXRot((float) -Math.toDegrees(Math.atan2(motion.y, motion.horizontalDistance())));
        if ((kind == Kind.SUN || kind == Kind.LANCE) && age < 20) return;
        for (LivingEntity victim : boss.fighters()) {
            // 沿实际弹道扫过目标当前姿态的包围盒，发光边缘不额外参与判定。
            AABB bounds = victim.getBoundingBox();
            boolean hit = SweptContactAttack.intersects(bounds.inflate(kind == Kind.SUN ? 0.62 : 0.48), start, end);
            if (!hit && kind == Kind.RAINBOW) {
                AABB trailBounds = bounds.inflate(0.46);
                Vec3 previous = start;
                for (Vec3 sample : trail) {
                    if (SweptContactAttack.intersects(trailBounds, previous, sample)) {
                        hit = true;
                        break;
                    }
                    previous = sample;
                }
            }
            if (hit && victim.hurt(damageSources().mobProjectile(this, boss), boss.damage(kind)) && kind == Kind.BOLT) {
                discard();
                return;
            }
        }
    }
}
