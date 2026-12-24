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
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.confluence.lib.util.LibEntityUtils;
import org.confluence.mod.client.effect.CameraShake;
import org.confluence.mod.common.entity.boss.SkeletronPrime;
import org.confluence.mod.common.entity.boss.SkeletronPrimeArm;
import org.confluence.mod.common.entity.monster.difficulty.CreatureDifficultyScaling;
import org.confluence.mod.common.init.entity.BossEntities;
import org.confluence.mod.common.init.entity.ModEntities;
import org.jetbrains.annotations.Nullable;

/// 黑洞弹体共用注册和渲染入口，各种黑洞有独立的结束条件。
public final class PrimeVortexProjectile extends Projectile {
    /// 退出牵引范围后，仍能看到时停效果和最后的坍缩。
    public static final double VORTEX_EFFECT_RADIUS = 64.0;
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
    private static final EntityDataAccessor<Long> FORMATION_END = SynchedEntityData.defineId(PrimeVortexProjectile.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> COLLAPSE_START = SynchedEntityData.defineId(PrimeVortexProjectile.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(PrimeVortexProjectile.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> IMPLOSION_START = SynchedEntityData.defineId(PrimeVortexProjectile.class, EntityDataSerializers.LONG);

    private @Nullable LivingEntity target;
    private @Nullable Vec3 clientDestination;
    private int predictionTicks;
    private int brakeTicks = -1;
    private boolean released;

    public PrimeVortexProjectile(EntityType<? extends Projectile> type, Level level) {
        super(type, level);
        // 黑洞沿技能弹道推进，碰撞箱用于表示核心范围，方块碰撞不应改变它的位置。
        noPhysics = true;
        setBoundingBox(makeBoundingBox());
    }

    /// 成功加入世界后才替换本体持有的黑洞，失败时保留已有弹体。
    public static @Nullable PrimeVortexProjectile form(SkeletronPrime owner, Kind kind, LivingEntity target) {
        SkeletronPrimeArm arm = owner.getArm(SkeletronPrimeArm.VICE);
        if (arm == null || !owner.canLaunchVortex(kind)) return null;
        PrimeVortexProjectile shot = ModEntities.PRIME_VORTEX.get().create(owner.level());
        if (shot == null) return null;
        shot.setOwner(owner);
        shot.entityData.set(KIND, kind.ordinal());
        shot.entityData.set(FORMATION_END, owner.level().getGameTime() + shot.settings().castTicks());
        shot.setPos(arm.muzzle(owner));
        shot.target = target;
        if (!owner.level().addFreshEntity(shot)) return null;
        owner.replaceVortex(shot);
        arm.onVortexFormed();
        return shot;
    }

    public Kind kind() {return Kind.values()[entityData.get(KIND)];}

    public Vortex settings() {
        return switch (kind()) {
            case ARM_VORTEX, MARK_VORTEX -> balance().armVortex().vortex();
            default -> balance().singularity().vortex();
        };
    }

    public boolean forming() {
        return entityData.get(FORMATION_END) != 0;
    }

    public int ticksUntilLaunch() {
        return (int) (entityData.get(FORMATION_END) - level().getGameTime());
    }

    public float formationProgress(float partialTick) {
        if (!forming()) return 1;
        return Mth.clamp(1 - (ticksUntilLaunch() - partialTick) / settings().formationTicks(), 0, 1);
    }

    public void launch(SkeletronPrime owner) {
        SkeletronPrimeArm arm = owner.getArm(SkeletronPrimeArm.VICE);
        if (arm == null || target == null || !target.isAlive()) {
            discard();
            return;
        }
        entityData.set(FORMATION_END, 0L);
        setPos(arm.muzzle(owner));
        Vec3 destination = target.getBoundingBox().getCenter();
        setDeltaMovement(destination.subtract(position()).normalize().scale(settings().launchSpeed()));
        this.hasImpulse = true;
        if (kind() == Kind.ARM_VORTEX) scheduleImplosion(settings().duration());
        if (kind() == Kind.SINGULARITY)
            scheduleImplosion(balance().singularity().pull().unsplitTicks());
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), SoundSource.HOSTILE, 0.65F, 0.58F);
    }

    public float renderRadius() {
        return settings().renderRadius();
    }

    public float coreRadius() {
        return renderRadius() * CORE_EXTENT;
    }

    public double lensRadius() {
        return coreRadius() * implosionScale(0);
    }

    /// 激光弹和持续光束按相同的曲率偏折，只改变方向。
    public Vec3 bendLight(Vec3 start, Vec3 direction, double step) {
        Vec3 offset = position().subtract(start);
        double distance = offset.length();
        if (distance <= lensRadius() || distance >= settings().range()) return direction;
        Vec3 normal = offset.subtract(direction.scale(direction.dot(offset)));
        double bend = 0.58 * lensRadius() * step / (distance * distance * distance);
        return direction.add(normal.scale(bend)).normalize();
    }

    /// 取光路与球面的首次交点，防止高速激光穿过黑核。
    public double lightTravel(Vec3 start, Vec3 direction, double step) {
        Vec3 offset = position().subtract(start);
        double radius = lensRadius();
        double outside = offset.lengthSqr() - radius * radius;
        if (outside <= 0) return 0;
        double along = offset.dot(direction);
        double discriminant = along * along - outside;
        return along <= 0 || discriminant < 0 ? step : Math.min(step, along - Math.sqrt(discriminant));
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (key == KIND || key == FORMATION_END || key == IMPLOSION_START)
            setBoundingBox(makeBoundingBox());
    }

    /// 圆锯和弹体共用离手时的速度，劈中前不再追踪目标。
    public Vec3 predictSingularityPosition(int ticks) {
        return position().add(getDeltaMovement().scale(ticks));
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        // 碰撞箱会随球心缩小，不能让距离剔除提前截断最后几帧。
        return distance <= VORTEX_EFFECT_RADIUS * VORTEX_EFFECT_RADIUS || super.shouldRenderAtSqrDistance(distance);
    }

    public Collapse collapse() {
        return switch (kind()) {
            case ARM_VORTEX, MARK_VORTEX -> balance().armVortex().collapse();
            default -> balance().singularity().collapse();
        };
    }

    public float implosionAge(float partialTick) {
        long start = entityData.get(IMPLOSION_START);
        return start == 0 ? 0 : Math.max(0, level().getGameTime() - start + partialTick);
    }

    public float implosionProgress(float partialTick) {
        return collapse().progress(implosionAge(partialTick));
    }

    public float implosionScale(float partialTick) {
        float age = implosionAge(partialTick);
        return age >= collapse().burstTick() ? 0 : 1 - 0.96F * collapse().progress(age);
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
        if (kind() != Kind.MARK_VORTEX) return;
        if (forming()) discard();
        else if (entityData.get(IMPLOSION_START) == 0) scheduleImplosion(0);
    }

    public void split() {
        if (kind() != Kind.SINGULARITY) return;
        entityData.set(COLLAPSE_START, level().getGameTime());
        scheduleImplosion(COLLAPSE_TICKS + settings().duration());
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
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps) {
        if (!level().isClientSide || forming() || kind() != Kind.ARM_VORTEX || steps <= 0 || distanceToSqr(x, y, z) > 64 * 64) {
            this.clientDestination = null;
            super.lerpTo(x, y, z, yaw, pitch, steps);
            return;
        }
        this.clientDestination = new Vec3(x, y, z);
        this.predictionTicks = 0;
        setRot(yaw, pitch);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (kind() == Kind.ARM_VORTEX && !forming()) tickClientVortex();
            if (implosionScale(0) < 1) setBoundingBox(makeBoundingBox());
            return;
        }
        if (!(getOwner() instanceof SkeletronPrime owner) || !owner.isAlive() || owner.isParalyzed()) {
            discard();
            return;
        }

        if (forming()) {
            var arm = owner.getArm(SkeletronPrimeArm.VICE);
            if (
                    arm == null || !arm.isAlive() || owner.isSpinning() || target == null || !target.isAlive()
                            || target.level() != level() || !owner.canAttack(target)
            ) {
                discard();
                return;
            }
            // 大黑洞由圆锯的动作时间线发射，普通黑洞在蓄力结束时自行离手。
            if (kind() != Kind.SINGULARITY && ticksUntilLaunch() <= 0) launch(owner);
            else setPos(arm.muzzle(owner));
            return;
        }

        long start = entityData.get(IMPLOSION_START);
        if (start != 0 && level().getGameTime() >= start) {
            tickCollapse(owner, level().getGameTime() - start);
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
            int flightAge = settings().duration() - (int) (start - level().getGameTime());
            boolean captured = pull(owner, flightAge);
            var attack = balance().armVortex().attack();
            if (brakeTicks < 0 && (captured || flightAge >= attack.flightTicks())) {
                this.brakeTicks = attack.brakingTicks();
            }
            // 牵引先使用本刻的实际位移，再同步下一刻的速度。停住后不再跟随目标。
            if (brakeTicks > 0) {
                this.brakeTicks--;
                setDeltaMovement(brakeTicks == 0 ? Vec3.ZERO : getDeltaMovement().scale((double) brakeTicks / (brakeTicks + 1)));
                this.hasImpulse = true;
            }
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
                pull(owner, 0);
            }
            return;
        }
        if (kind == Kind.SPLIT_SINGULARITY) {
            pull(owner, settings().duration() - (int) (start - level().getGameTime()));
            return;
        }
        if (kind == Kind.SINGULARITY) {
            setPos(position().add(getDeltaMovement()));
        }
    }

    @Override
    protected AABB makeBoundingBox() {
        // 弹体坐标就是球心。爆炸期按膨胀峰值留足空间，覆盖客户端插值的每一帧。
        float radius = forming() ? 0 : coreRadius() * implosionScale(0);
        if (kind() == Kind.SPLIT_SINGULARITY && collapseAge(0) < COLLAPSE_TICKS + SHOCKWAVE_TICKS) {
            radius *= BURST_PEAK_SCALE;
        }
        return new AABB(position(), position()).inflate(radius);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(FORMATION_END, 0L);
        builder.define(COLLAPSE_START, 0L);
        builder.define(KIND, 0);
        builder.define(IMPLOSION_START, 0L);
    }

    private static SkeletronPrime.Balance balance() {
        return ModEntities.bossBalance(BossEntities.SKELETRON_PRIME.get(), SkeletronPrime.Balance.class);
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

    private static void applyPull(LivingEntity victim, Vec3 impulse) {
        if (impulse.lengthSqr() < 1.0E-10) return;
        victim.push(impulse.x, impulse.y, impulse.z);
        victim.hurtMarked = true;
    }

    private void tickCollapse(SkeletronPrime owner, long age) {
        Collapse timing = collapse();
        if (age >= timing.burstTick() + timing.afterglow()) {
            discard();
            return;
        }
        if (released) return;
        if (!getDeltaMovement().equals(Vec3.ZERO)) {
            setDeltaMovement(Vec3.ZERO);
            this.hasImpulse = true;
        }
        setBoundingBox(makeBoundingBox());
        if (age >= timing.burstTick()) {
            this.released = true;
            ServerLevel server = (ServerLevel) level();
            boolean small = kind() == Kind.ARM_VORTEX || kind() == Kind.MARK_VORTEX;
            server.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY(), getZ(), small ? 24 : 64, 0.3, 0.3, 0.3, 0.35);
            server.playSound(
                    null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE.value(),
                    SoundSource.HOSTILE, small ? 0.75F : 1.25F, small ? 1.15F : 0.65F
            );
            server.broadcastEntityEvent(this, small ? VORTEX_POP_EVENT : SINGULARITY_SHAKE_EVENT);
            if (kind() == Kind.ARM_VORTEX || kind() == Kind.SPLIT_SINGULARITY) damageBurst(owner);
            return;
        }
        if (kind() != Kind.ARM_VORTEX && kind() != Kind.SPLIT_SINGULARITY) return;
        // 收缩时保留原黑核的捕获范围，避免实体被不断缩小的碰撞箱甩掉。
        double radius = coreRadius();
        double response = settings().convergence() * (1 + timing.progress(age) * 0.65);
        AABB bounds = new AABB(position(), position()).inflate(radius);
        for (LivingEntity victim : level().getEntitiesOfClass(LivingEntity.class, bounds, owner::canPullWithVortex)) {
            Vec3 offset = position().subtract(victim.getBoundingBox().getCenter());
            if (offset.lengthSqr() > radius * radius || !unobstructed(victim)) continue;
            applyPull(victim, offset.scale(response).subtract(victim.getDeltaMovement()));
        }
    }

    private void scheduleImplosion(int ticks) {
        entityData.set(IMPLOSION_START, level().getGameTime() + ticks);
    }

    private Damage damage() {
        return kind() == Kind.ARM_VORTEX ? balance().armVortex().damage() : balance().singularity().damage();
    }

    private void damageBurst(SkeletronPrime owner) {
        Damage damage = damage();
        double radius = damage.burstRadius();
        AABB bounds = new AABB(position(), position()).inflate(radius);
        for (LivingEntity victim : level().getEntitiesOfClass(LivingEntity.class, bounds, owner::canPullWithVortex)) {
            if (position().distanceToSqr(victim.getBoundingBox().getCenter()) <= radius * radius && unobstructed(victim)) {
                hurtTarget(owner, victim, damage.burst());
            }
        }
    }

    private boolean unobstructed(LivingEntity victim) {
        var ray = new ClipContext(position(), victim.getEyePosition(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this);
        return level().clip(ray).getType() == HitResult.Type.MISS;
    }

    private boolean hurtTarget(SkeletronPrime owner, LivingEntity victim, float baseDamage) {
        if (baseDamage <= 0 || !LibEntityUtils.canMobHit(owner, victim)) return false;
        float amount = (float) CreatureDifficultyScaling.projectileDamage(owner, baseDamage, false);
        return victim.hurt(damageSources().mobProjectile(this, owner), amount);
    }

    private boolean pull(SkeletronPrime owner, int age) {
        boolean small = kind() == Kind.ARM_VORTEX;
        boolean captured = false;
        double range = settings().range();
        Damage damage = damage();
        boolean pulse = age % damage.interval() == 0;
        AABB bounds = new AABB(position(), position()).inflate(range);
        for (LivingEntity victim : level().getEntitiesOfClass(LivingEntity.class, bounds, owner::canPullWithVortex)) {
            Vec3 offset = position().subtract(victim.getBoundingBox().getCenter());
            double distance = offset.length();
            if (distance >= range) continue;
            boolean inPulse = pulse && distance <= damage.radius();
            // 大黑洞的引力可以穿墙，伤害仍要求球心与目标之间无遮挡。
            boolean visible = (small || inPulse) && unobstructed(victim);
            if (small && !visible) continue;
            if (distance <= coreRadius()) captured = true;
            if (inPulse && visible) {
                boolean hit = hurtTarget(owner, victim, damage.pulse());
                if (small && hit) owner.reportArmHit(SkeletronPrimeArm.VICE, victim);
            }
            double falloff = 1 - distance / range;
            double acceleration;
            if (small) {
                acceleration = balance().armVortex().attack().pull() * falloff;
            } else {
                var pull = balance().singularity().pull();
                double speed = pull.speed() * Math.sqrt(falloff);
                double radial = victim.getDeltaMovement().dot(offset) / Math.max(distance, 1.0E-4);
                acceleration = Mth.clamp((speed - radial) * pull.response(), -pull.braking(), pull.acceleration());
            }
            pullToCenter(victim, offset, distance, acceleration);
        }
        return captured;
    }

    /// 每刻按剩余距离收拢，抵达球心后只跟随黑洞移动。
    private void pullToCenter(LivingEntity victim, Vec3 offset, double distance, double acceleration) {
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
        applyPull(victim, impulse);
    }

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

    public record ArmVortex(Vortex vortex, VortexAttack attack, Damage damage, Collapse collapse) {}

    public record Singularity(Vortex vortex, SingularityPull pull, Damage damage,
                              Collapse collapse) {}

    /// 各阶段的时长以刻为单位。爆炸时停止牵引，余辉结束后移除实体。
    public record Collapse(int unstable, int infall, int compression, int pause, int afterglow) {
        public int burstTick() {
            return unstable + infall + compression + pause;
        }

        /// 先缓慢收缩，压缩结束后保持亮点大小直到爆炸。
        public float progress(float age) {
            if (age < unstable) return 0.08F * age / unstable;
            float elapsed = age - unstable;
            if (elapsed < infall) return 0.08F + 0.57F * elapsed / infall;
            float t = Math.min(1, (elapsed - infall) / compression);
            return 0.65F + 0.35F * t * (2 - t);
        }
    }

    /// @param renderRadius   吸积盘和黑核共用的尺寸基准，单位为格。
    /// @param launchSpeed    离手后的飞行速度，单位为格/刻。
    /// @param windupTicks    收臂前摇的刻数，结束后才出现黑洞。
    /// @param formationTicks 从掌心聚集到发射的刻数。
    /// @param thrustTicks    掌心前送的刻数，包含在成形时间内。
    /// @param duration       牵引持续刻数。普通黑洞从发射起算，大黑洞从劈开爆炸起算。
    /// @param range          牵引半径，单位为格。
    /// @param convergence    每刻消除的相对距离比例，取值为 0 到 1。
    /// @param distortion     球心处的最大画面扭曲强度，取值为 0 到 1。
    public record Vortex(
            float renderRadius, double launchSpeed, int windupTicks, int formationTicks,
            int thrustTicks, int duration, double range,
            double convergence, float distortion
    ) {
        public int castTicks() {
            return windupTicks + formationTicks;
        }
    }

    /// @param pulse       牵引期间每次命中的基础伤害。
    /// @param interval    两次伤害判定之间的刻数。
    /// @param radius      持续伤害半径，单位为格。
    /// @param burst       坍缩结束时的单次基础伤害。
    /// @param burstRadius 爆炸伤害半径，单位为格。
    public record Damage(float pulse, int interval, double radius, float burst,
                         double burstRadius) {}

    /// @param pull         普通黑洞的最大牵引加速度，单位为格/刻²。
    /// @param flightTicks  未捕获实体时最多匀速飞行的刻数。
    /// @param brakingTicks 捕获实体或飞行到期后，速度降至零所需的刻数。
    public record VortexAttack(double pull, int flightTicks, int brakingTicks) {}

    /// @param unsplitTicks 大黑洞未被劈中时，从发射到开始坍缩的刻数。
    /// @param speed        朝球心移动的目标速度上限，单位为格/刻。
    /// @param response     每刻修正的速度差比例。
    /// @param braking      每刻最多降低的径向速度，单位为格/刻。
    /// @param acceleration 每刻最多增加的径向速度，单位为格/刻。
    public record SingularityPull(int unsplitTicks, double speed, double response, double braking,
                                  double acceleration) {}
}
