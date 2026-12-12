package org.confluence.mod.common.entity.projectile;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.confluence.mod.client.effect.CameraShake;
import org.confluence.mod.common.entity.boss.SkeletronPrime;
import org.confluence.mod.common.entity.boss.SkeletronPrimeArm;
import org.confluence.mod.common.init.entity.ModEntities;

/// 黑洞弹体共用注册和渲染入口，各种黑洞有独立的结束条件。
public final class PrimeSkillProjectile extends Projectile {
    public enum Kind {
        /// 二技能发射后匀速飞行，等待圆锯命中。
        SINGULARITY,
        /// 爆炸后持续牵引玩家，客户端在此阶段播放一次变色和还原。
        SPLIT_SINGULARITY,
        /// 普通攻击发射的黑洞。
        ARM_VORTEX,
        /// 炮击连携的弹体标记，由本体在炮击结算或连携中断时清除。
        MARK_VORTEX,
        /// 被圆锯劈中后原地收缩，进入爆炸阶段前的短暂过渡。
        COLLAPSING_SINGULARITY
    }

    /// 退出牵引范围后，仍能看到时停效果和最后的坍缩。
    public static final double TIME_STOP_RADIUS = 64.0;
    /// 圆锯命中后到爆炸前的收缩时间，单位为刻。
    public static final int COLLAPSE_TICKS = 2;
    /// 爆炸冲击波的播放时长，也是手臂收招使用的时间，单位为刻。
    public static final int SHOCKWAVE_TICKS = 14;
    /// 核心四边形的半径倍率，对应 prime_vortex.fsh 的核心坐标上限，留出劈裂偏移的空间。
    public static final float CORE_EXTENT = 0.50F;
    /// 爆炸时大黑洞的最大膨胀倍率，绘制和碰撞箱共用。
    public static final float BURST_PEAK_SCALE = 1.27F;
    /// 服务端广播此实体事件，让客户端在爆炸点播放震屏。
    private static final byte SINGULARITY_SHAKE_EVENT = 61;
    private static final byte VORTEX_POP_EVENT = 62;

    /// 同步世界时间而非实体年龄，客户端中途开始追踪时也能接上当前爆炸动画。
    private static final EntityDataAccessor<Long> COLLAPSE_START = SynchedEntityData.defineId(PrimeSkillProjectile.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(PrimeSkillProjectile.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> IMPLOSION_START = SynchedEntityData.defineId(PrimeSkillProjectile.class, EntityDataSerializers.LONG);

    private LivingEntity target;
    private Vec3 clientDestination;
    private int predictionTicks;

    public PrimeSkillProjectile(EntityType<? extends Projectile> type, Level level) {
        super(type, level);
        // 黑洞沿技能弹道推进，碰撞箱用于表示核心范围，方块碰撞不应改变它的位置。
        noPhysics = true;
        setBoundingBox(makeBoundingBox());
    }

    /// 成功加入世界后才替换本体持有的黑洞，失败时保留已有弹体。
    public static PrimeSkillProjectile spawn(SkeletronPrime owner, Kind kind, Vec3 origin, Vec3 velocity, LivingEntity target) {
        if (!owner.canLaunchVortex()) return null;
        PrimeSkillProjectile shot = ModEntities.PRIME_SKILL_PROJECTILE.get().create(owner.level());
        if (shot == null) return null;
        shot.setOwner(owner);
        shot.entityData.set(KIND, kind.ordinal());
        shot.setPos(origin);
        shot.setDeltaMovement(velocity);
        shot.target = target;
        if (kind == Kind.ARM_VORTEX) {
            if (owner.getArm(SkeletronPrimeArm.VICE) == null) return null;
            shot.scheduleImplosion(ModEntities.ARM_VORTEX.duration());
        } else if (kind == Kind.SINGULARITY) {
            shot.scheduleImplosion(ModEntities.SINGULARITY_PULL.unsplitTicks());
        }
        if (!owner.level().addFreshEntity(shot)) return null;
        owner.replaceVortex(shot);
        return shot;
    }

    public Kind kind() {return Kind.values()[entityData.get(KIND)];}

    public Vortex settings() {
        return switch (kind()) {
            case ARM_VORTEX, MARK_VORTEX -> ModEntities.ARM_VORTEX;
            default -> ModEntities.PRIME_SINGULARITY;
        };
    }

    public float renderRadius() {
        return settings().renderRadius();
    }

    public float coreRadius() {
        return renderRadius() * CORE_EXTENT;
    }

    /// 每刻按剩余距离收拢，抵达球心后只跟随黑洞移动。
    public void pullToCenter(LivingEntity victim, Vec3 offset, double distance, double acceleration) {
        // 在黑核外逐渐消除横向惯性，避免高速穿过球心。
        Vec3 velocity = victim.getDeltaMovement();
        // 普通黑洞已先移动一刻。按移动前的相对距离收敛，避免玩家落在黑洞后方。
        Vec3 travel = kind() == Kind.ARM_VORTEX ? getDeltaMovement() : Vec3.ZERO;
        Vec3 relative = offset.subtract(travel);
        double near = Mth.clamp(2.0 - Math.min(distance, relative.length()) / coreRadius(), 0, 1);
        near *= near * (3 - 2 * near);
        Vec3 approach = relative.lengthSqr() < 0.0001 ? travel : travel.add(relative.scale(settings().convergence()));
        Vec3 impulse = approach.subtract(velocity);
        if (near < 1) impulse = offset.scale(acceleration / distance).lerp(impulse, near);
        if (impulse.lengthSqr() < 1.0E-10) return;
        victim.push(impulse.x, impulse.y, impulse.z);
        victim.hurtMarked = true;
    }

    @Override
    protected AABB makeBoundingBox() {
        // 弹体坐标就是球心。爆炸期按膨胀峰值留足空间，覆盖客户端插值的每一帧。
        float radius = coreRadius() * implosionScale(0);
        if (kind() == Kind.SPLIT_SINGULARITY && collapseAge(0) < COLLAPSE_TICKS + SHOCKWAVE_TICKS)
            radius *= BURST_PEAK_SCALE;
        return new AABB(position(), position()).inflate(radius);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (key == KIND || key == IMPLOSION_START) setBoundingBox(makeBoundingBox());
    }

    /// 圆锯和弹体共用离手时的速度，劈中前不再追踪目标。
    public Vec3 predictSingularityPosition(int ticks) {
        return position().add(getDeltaMovement().scale(ticks));
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        // 碰撞箱会随球心缩小，不能让距离剔除提前截断最后几帧。
        return distance <= TIME_STOP_RADIUS * TIME_STOP_RADIUS || super.shouldRenderAtSqrDistance(distance);
    }

    public float implosionProgress(float partialTick) {
        long start = entityData.get(IMPLOSION_START);
        if (start == 0) return 0;
        return Mth.clamp((level().getGameTime() - start + partialTick) / ModEntities.VORTEX_IMPLOSION_TICKS, 0, 1);
    }

    public float implosionScale(float partialTick) {
        float progress = implosionProgress(partialTick);
        return (1 - progress) * (1 + 0.7F * progress);
    }

    /// 冲击波播完再判断是否脱离。开始坍缩后，玩家折返也不会重置计时。
    public void checkEscape(SkeletronPrime owner, double range) {
        if (kind() != Kind.SPLIT_SINGULARITY || collapseAge(0) < COLLAPSE_TICKS + SHOCKWAVE_TICKS)
            return;
        if (level().getGameTime() >= entityData.get(IMPLOSION_START)) return;
        LivingEntity current = owner.getTarget();
        double limit = range * range;
        if (current != null && current.isAlive() && distanceToSqr(current) <= limit) return;
        for (var player : level().players()) {
            if (player.isAlive() && !player.isSpectator() && distanceToSqr(player) <= limit && owner.canAttack(player))
                return;
        }
        scheduleImplosion(0);
    }

    public void endMark() {
        if (kind() == Kind.MARK_VORTEX && entityData.get(IMPLOSION_START) == 0)
            scheduleImplosion(0);
    }

    public void split() {
        if (kind() != Kind.SINGULARITY) return;
        entityData.set(COLLAPSE_START, level().getGameTime());
        scheduleImplosion(COLLAPSE_TICKS + ModEntities.PRIME_SINGULARITY.duration());
        entityData.set(KIND, Kind.COLLAPSING_SINGULARITY.ordinal());
        setDeltaMovement(Vec3.ZERO);
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 0.75F, 1.25F);
    }

    /// 以同步到客户端的劈裂起始刻为基准，供收缩、冲击波和寿命共用。
    public float collapseAge(float partialTick) {
        return Math.max(0, (float) (level().getGameTime() - entityData.get(COLLAPSE_START)) + partialTick);
    }

    @Override
    public void handleEntityEvent(byte event) {
        if (event == VORTEX_POP_EVENT) {
            CameraShake.start(level(), position(), 16, 5, 0.85F);
        } else if (event == SINGULARITY_SHAKE_EVENT) {
            CameraShake.start(level(), position(), 32, 8, 4.4F);
        } else {
            super.handleEntityEvent(event);
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(COLLAPSE_START, 0L);
        builder.define(KIND, 0);
        builder.define(IMPLOSION_START, 0L);
    }

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps) {
        if (!level().isClientSide || kind() != Kind.ARM_VORTEX || steps <= 0 || distanceToSqr(x, y, z) > 64 * 64) {
            this.clientDestination = null;
            super.lerpTo(x, y, z, yaw, pitch, steps);
            return;
        }
        this.clientDestination = new Vec3(x, y, z);
        this.predictionTicks = 0;
        setRot(yaw, pitch);
    }

    private void tickClientVortex() {
        if (clientDestination == null) return;
        long start = entityData.get(IMPLOSION_START);
        if (start != 0 && level().getGameTime() >= start) {
            setPos(position().lerp(clientDestination, 0.5));
            return;
        }
        // 丢包时最多沿弹道多走两刻。正常飞行只平滑位置误差，避免球心落后玩家。
        Vec3 travel = predictionTicks <= 2 ? getDeltaMovement() : Vec3.ZERO;
        if (predictionTicks > 0) this.clientDestination = clientDestination.add(travel);
        this.predictionTicks++;
        setPos(position().add(travel).lerp(clientDestination, 0.25));
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (kind() == Kind.ARM_VORTEX) tickClientVortex();
            if (implosionScale(0) < 1) setBoundingBox(makeBoundingBox());
            return;
        }
        if (!(getOwner() instanceof SkeletronPrime owner) || !owner.isAlive() || owner.isParalyzed()) {
            discard();
            return;
        }

        long start = entityData.get(IMPLOSION_START);
        if (start != 0 && level().getGameTime() >= start) {
            if (level().getGameTime() - start >= ModEntities.VORTEX_IMPLOSION_TICKS) {
                if (level() instanceof ServerLevel server) {
                    server.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY(), getZ(), 24, 0.3, 0.3, 0.3, 0.35);
                    server.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 0.75F, 1.15F);
                    if (kind() == Kind.ARM_VORTEX || kind() == Kind.MARK_VORTEX)
                        server.broadcastEntityEvent(this, VORTEX_POP_EVENT);
                }
                discard();
            } else {
                if (level().getGameTime() == start) {
                    setDeltaMovement(Vec3.ZERO);
                    hasImpulse = true;
                }
                setBoundingBox(makeBoundingBox());
                // 黑洞停下后仍要消去跟随速度，直到坍缩结束。
                if (kind() == Kind.ARM_VORTEX || kind() == Kind.SPLIT_SINGULARITY) {
                    double radius = coreRadius();
                    for (var victim : level().getEntitiesOfClass(LivingEntity.class,
                            new AABB(position(), position()).inflate(radius), owner::canPullWithVortex)) {
                        Vec3 offset = position().subtract(victim.getBoundingBox().getCenter());
                        if (offset.lengthSqr() <= radius * radius && victim.hasLineOfSight(this)) {
                            pullToCenter(victim, offset, offset.length(), 0);
                        }
                    }
                }
            }
            return;
        }
        Kind kind = kind();
        if (kind == Kind.ARM_VORTEX || kind == Kind.MARK_VORTEX) {
            var arm = owner.getArm(SkeletronPrimeArm.VICE);
            if (arm == null || !arm.isAlive() || owner.singularitySequence()) {
                discard();
                return;
            }
            if (kind == Kind.MARK_VORTEX) {
                if (target == null || owner.getMarkedPlayerId() != target.getId() || !target.isAlive()) {
                    discard();
                    return;
                }
                setPos(position().add(getDeltaMovement()));
                return;
            }
            setPos(position().add(getDeltaMovement()));
            arm.tickFlyingVortex(owner, this, tickCount);
            return;
        }
        if (kind == Kind.COLLAPSING_SINGULARITY) {
            if (collapseAge(0) >= COLLAPSE_TICKS) {
                // 冲击波起始刻切换状态，客户端在同一阶段开始时停效果。
                entityData.set(KIND, Kind.SPLIT_SINGULARITY.ordinal());
                level().playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.25F, 0.65F);
                level().broadcastEntityEvent(this, SINGULARITY_SHAKE_EVENT);
                if (level() instanceof ServerLevel server) {
                    // 玩家会被拉向球心，大块爆炸烟雾会贴住镜头。爆发轮廓由冲击波表现。
                    server.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY(), getZ(), 36, 1.5, 1.5, 1.5, 0.45);
                }
                pull(owner);
            }
            return;
        }
        if (kind == Kind.SPLIT_SINGULARITY) {
            pull(owner);
            return;
        }
        if (kind == Kind.SINGULARITY) {
            setPos(position().add(getDeltaMovement()));
        }
    }

    private void scheduleImplosion(int ticks) {
        entityData.set(IMPLOSION_START, level().getGameTime() + ticks);
    }

    private void pull(SkeletronPrime owner) {
        double range = settings().range();
        var pull = ModEntities.SINGULARITY_PULL;
        for (LivingEntity victim : level().getEntitiesOfClass(LivingEntity.class,
                new AABB(position(), position()).inflate(range), owner::canPullWithVortex)) {
            Vec3 offset = position().subtract(victim.getBoundingBox().getCenter());
            double distance = offset.length();
            if (distance >= range) continue;
            double falloff = 1 - distance / range;
            double speed = pull.speed() * Math.sqrt(falloff);
            double radial = victim.getDeltaMovement().dot(offset) / Math.max(distance, 1.0E-4);
            pullToCenter(victim, offset, distance, Mth.clamp((speed - radial) * pull.response(), -pull.braking(), pull.acceleration()));
        }
    }

    /// @param renderRadius 吸积盘和黑核共用的尺寸基准，单位为格。
    /// @param launchSpeed  离手后的飞行速度，单位为格/刻。
    /// @param duration     牵引持续刻数。普通黑洞从发射起算，大黑洞从劈开爆炸起算。
    /// @param range        牵引半径，单位为格。
    /// @param convergence  每刻消除的相对距离比例，取值为 0 到 1。
    /// @param distortion   球心处的最大画面扭曲强度，取值为 0 到 1。
    public record Vortex(float renderRadius, double launchSpeed, int duration, double range,
                         double convergence, float distortion) {}

    /// @param pull           普通黑洞的最大牵引加速度，单位为格/刻²。
    /// @param damageInterval 相邻两次伤害判定的间隔，单位为刻。
    /// @param damageRadius   球心周围的伤害半径，单位为格。
    public record VortexAttack(double pull, int damageInterval, double damageRadius) {}

    /// @param unsplitTicks 大黑洞未被劈中时，从发射到开始坍缩的刻数。
    /// @param speed        朝球心移动的目标速度上限，单位为格/刻。
    /// @param response     每刻修正的速度差比例。
    /// @param braking      每刻最多降低的径向速度，单位为格/刻。
    /// @param acceleration 每刻最多增加的径向速度，单位为格/刻。
    public record SingularityPull(int unsplitTicks, double speed, double response, double braking,
                                  double acceleration) {}
}
