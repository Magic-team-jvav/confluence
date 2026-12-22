package org.confluence.mod.common.entity.boss;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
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
    /// @param angle     初始方位角，单位为弧度
    /// @param elevation 光矛仰角，单位为弧度
    static void spawn(EmpressOfLight boss, Kind kind, Vec3 pos, double angle, double elevation) {
        EmpressOfLightProjectile shot = new EmpressOfLightProjectile(BossEntities.EMPRESS_OF_LIGHT_PROJECTILE.get(), boss.level());
        shot.setOwner(boss);
        shot.entityData.set(ELEVATION, (float) elevation);
        shot.setPos(pos);
        shot.anchor = boss.getTarget().getBoundingBox().getCenter();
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
        return entityData.get(ANGLE) - (kind() == Kind.SUN ? Math.toRadians(20) * Mth.clamp((age - 16) / 44, 0, 1) : 0);
    }

    /// 预警、模型和服务端碰撞使用同一条三维射线。
    public Vec3 axis(float age) {
        double yaw = angle(age);
        double pitch = entityData.get(ELEVATION);
        if (kind() == Kind.SUN) {
            double progress = Mth.clamp((age - 20) / 40, 0, 1);
            yaw -= progress * 0.61;
            pitch = -0.48 - 0.68 * progress;
        }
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
                    double distance = target.distanceTo(start);
                    double speed = Math.min(spiral() ? 2.35 : 2.2, velocity.length() + 0.24);
                    Vec3 intercept = target.add(boss.targetMotion().scale(Math.min(7, distance / speed)));
                    Vec3 delta = intercept.subtract(start);
                    Vec3 heading = velocity.normalize();
                    Vec3 desired = delta.normalize();
                    double error = Math.acos(Mth.clamp(heading.dot(desired), -1, 1));
                    double limit = age < 16 ? 0.56 : 0.22;
                    Vec3 tangent = desired.subtract(heading.scale(heading.dot(desired))).normalize();
                    if (tangent.lengthSqr() < 1e-6)
                        tangent = heading.cross(Math.abs(heading.y) < 0.9 ? UP : RIGHT).normalize();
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
                Vec3 orbit = anchor.add(Math.cos(turn) * radius, Math.sin(angle * 3 + age * 0.075) * 1.8, Math.sin(turn) * radius);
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
        for (Player player : boss.fighters()) {
            Vec3 point = player.getBoundingBox().getCenter();
            boolean hit = intersects(point, start, end, kind == Kind.SUN ? 0.62 : 0.48);
            if (!hit && kind == Kind.RAINBOW) {
                Vec3 previous = start;
                for (Vec3 sample : trail) {
                    if (intersects(point, previous, sample, 0.46)) {
                        hit = true;
                        break;
                    }
                    previous = sample;
                }
            }
            if (hit && player.hurt(damageSources().mobProjectile(this, boss), boss.damage(kind)) && kind == Kind.BOLT) {
                discard();
                return;
            }
        }
    }

    /// 检查目标到弹道线段的最短距离，避免高速弹幕跨过目标。
    ///
    /// @param point  目标在世界空间中的中心
    /// @param start  线段起点
    /// @param end    线段终点
    /// @param radius 命中半径，单位为格
    private static boolean intersects(Vec3 point, Vec3 start, Vec3 end, double radius) {
        Vec3 line = end.subtract(start);
        double t = Mth.clamp(point.subtract(start).dot(line) / Math.max(1e-8, line.lengthSqr()), 0, 1);
        return point.distanceToSqr(start.add(line.scale(t))) <= radius * radius;
    }
}
