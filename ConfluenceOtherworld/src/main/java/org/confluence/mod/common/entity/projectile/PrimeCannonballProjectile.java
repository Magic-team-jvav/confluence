package org.confluence.mod.common.entity.projectile;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import org.confluence.lib.util.LibEntityUtils;
import org.confluence.lib.util.LibUtils;
import org.confluence.mod.common.data.map.CreatureDefinition.ProjectileOverrides;
import org.confluence.mod.common.entity.boss.SkeletronPrime;
import org.confluence.mod.common.entity.boss.SkeletronPrimeArm;
import org.confluence.mod.common.init.entity.ModEntities;
import org.mesdag.portlib.event.entity.PortProjectileImpactEvent;
import org.mesdag.portlib.wrapper.common.extensions.IPortProjectileExtension;

public final class PrimeCannonballProjectile extends Projectile implements IPortProjectileExtension {
    /// 炮弹爆炸的伤害半径，单位为格。
    private static final double BLAST_RADIUS = 3.0;
    /// 子母弹在空中飞行 16 刻后分裂，最多分裂一次。
    private static final int SPLIT_TICKS = 16;
    /// 母弹分裂后生成的子弹数量。
    private static final int FRAGMENT_COUNT = 4;
    /// 每枚子弹继承的母弹伤害比例。
    private static final float FRAGMENT_DAMAGE_MULTIPLIER = 0.6F;
    /// 相邻子弹发射方向的水平夹角，单位为弧度。
    private static final float FRAGMENT_ANGLE = 0.31F;
    /// 向上散开的子弹增加的纵向速度，单位为格/刻。
    private static final double FRAGMENT_UP = 0.14;
    /// 向下散开的子弹增加的纵向速度，单位为格/刻。
    private static final double FRAGMENT_DOWN = -0.1;
    /// 炮弹的默认出膛速度，单位为格/刻。
    private static final float LAUNCH_SPEED = 0.72F;
    /// 炮弹默认的随机射击散布系数。
    private static final float LAUNCH_INACCURACY = 0.03F;
    /// 炮弹每刻损失的向上速度，单位为格/刻²。
    private static final double GRAVITY = 0.018;
    /// 追踪炮弹向目标调整时采用的期望速度，单位为格/刻。
    private static final double HOMING_SPEED = 0.85;
    /// 追踪炮弹每刻将速度向目标方向插值的比例。
    private static final double HOMING_STEERING = 0.16;
    /// 主炮弹的默认最大飞行时间，单位为刻。
    public static final int MAX_LIFETIME = 80;


    private float damage;
    private boolean splits;
    private static final EntityDataAccessor<Integer> HOMING_TARGET = SynchedEntityData.defineId(PrimeCannonballProjectile.class, EntityDataSerializers.INT);
    private boolean reportsArmHit = true;
    private int lifetime = MAX_LIFETIME;

    public PrimeCannonballProjectile(EntityType<? extends PrimeCannonballProjectile> type, Level level) {
        super(type, level);
    }

    public void configure(SkeletronPrime owner, Vec3 origin, Vec3 aim) {
        setOwner(owner);
        setPos(origin);
        var parameters = ProjectileOverrides.get(owner, getType());
        damage = parameters.damageOr((float) owner.getAttributeValue(Attributes.ATTACK_DAMAGE));
        lifetime = parameters.lifetimeOr(MAX_LIFETIME);
        shoot(aim.x, aim.y, aim.z, parameters.speedOr(LAUNCH_SPEED), parameters.inaccuracyOr(LAUNCH_INACCURACY));
    }

    public static Vec3 launchDirection(SkeletronPrime owner, Vec3 origin, Vec3 target) {
        return predictDirection(owner, origin, target, Vec3.ZERO);
    }

    public static Vec3 predictDirection(SkeletronPrime owner, Vec3 origin, Vec3 target, Vec3 motion) {
        float speed = ProjectileOverrides.get(owner, ModEntities.PRIME_CANNONBALL.get()).speedOr(LAUNCH_SPEED);
        Vec3 offset = target.subtract(origin);
        double lead = Math.min(16, Math.min(offset.length() / speed, 5 / Math.max(0.01, motion.length())));
        offset = offset.add(motion.scale(lead));
        double speedTerm = speed * speed - GRAVITY * offset.y;
        double distanceSquared = offset.lengthSqr();
        double discriminant = speedTerm * speedTerm - GRAVITY * GRAVITY * distanceSquared;
        double timeSquared = 2 * distanceSquared / Math.max(speedTerm + Math.sqrt(Math.max(0, discriminant)), 1.0E-6);
        double time = Math.min(MAX_LIFETIME, Math.sqrt(timeSquared));
        return offset.add(0, GRAVITY * time * (time + 1) * 0.5, 0).normalize();
    }

    public void setAttackVariant(boolean splits, LivingEntity homingTarget) {
        this.splits = splits;
        entityData.set(HOMING_TARGET, homingTarget == null ? -1 : homingTarget.getId());
        this.reportsArmHit = homingTarget == null;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(HOMING_TARGET, -1);
    }
    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && splits && tickCount == SPLIT_TICKS) {
            splitInFlight();
            return;
        }
        if (!level().isClientSide && tickCount > lifetime) {
            explodeWithoutTerrainDamage();
            return;
        }

        if (level().isClientSide) {
            level().addParticle(ParticleTypes.SMOKE, getX(), getY(), getZ(), 0.0, 0.0, 0.0);
            if ((tickCount & 1) == 0) {
                level().addParticle(ParticleTypes.FLAME, getX(), getY(), getZ(), 0.0, 0.0, 0.0);
            }
        }

        if (!level().isClientSide) {
            HitResult hitResult = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
            if (hitResult.getType() != HitResult.Type.MISS
                    && !PortProjectileImpactEvent.onProjectileImpact(this, hitResult)) {
                hitTargetOrDeflectSelf(hitResult);
            }
        }
        if (isRemoved()) return;

        checkInsideBlocks();
        Vec3 velocity = getDeltaMovement().add(0.0, -GRAVITY, 0.0);
        if (level().getEntity(entityData.get(HOMING_TARGET)) instanceof LivingEntity homingTarget && homingTarget.isAlive()) {
            Vec3 desired = homingTarget.getEyePosition().subtract(position()).normalize().scale(HOMING_SPEED);
            velocity = velocity.lerp(desired, HOMING_STEERING);
        }
        setDeltaMovement(velocity);
        setPos(getX() + velocity.x, getY() + velocity.y, getZ() + velocity.z);
        updateRotation();
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        explodeWithoutTerrainDamage();
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        explodeWithoutTerrainDamage();
    }

    private void splitInFlight() {
        for (int index = 0; index < FRAGMENT_COUNT; index++) {
            PrimeCannonballProjectile child = getType().create(level()) instanceof PrimeCannonballProjectile shot ? shot : null;
            if (child == null) continue;
            child.setOwner(getOwner());
            child.setPos(position());
            child.damage = damage * FRAGMENT_DAMAGE_MULTIPLIER;
            child.entityData.set(HOMING_TARGET, entityData.get(HOMING_TARGET));
            child.reportsArmHit = reportsArmHit;
            float yaw = (index - (FRAGMENT_COUNT - 1) * 0.5F) * FRAGMENT_ANGLE;
            child.setDeltaMovement(getDeltaMovement().yRot(yaw).add(0, index % 2 == 0 ? FRAGMENT_UP : FRAGMENT_DOWN, 0));
            if (!level().addFreshEntity(child)) child.discard();
        }
        discard();
    }

    private void explodeWithoutTerrainDamage() {
        if (!level().isClientSide && getOwner() instanceof SkeletronPrime prime) {
            if (prime.canBombDestroyBlocks()) {
                for (BlockPos pos : BlockPos.betweenClosed(blockPosition().offset(-2, -2, -2), blockPosition().offset(2, 2, 2))) {
                    if (!LibUtils.hasChunkAt(level(), pos) || pos.distSqr(blockPosition()) > 4.0) continue;
                    BlockState state = level().getBlockState(pos);
                    if (!state.isAir() && state.getDestroySpeed(level(), pos) >= 0.0F
                            && state.getBlock().getExplosionResistance() <= 6.0F
                            && !state.is(BlockTags.FEATURES_CANNOT_REPLACE))
                        level().destroyBlock(pos, true, this);
                }
            }
            AABB blast = getBoundingBox().inflate(BLAST_RADIUS);
            for (Entity target : LibEntityUtils.areaTargets(level(), this, blast,
                    candidate -> LibEntityUtils.canMobHit(prime, candidate))) {
                double distance = Math.sqrt(distanceToSqr(target));
                float scale = (float) Math.max(0.4, 1.0 - distance / (BLAST_RADIUS * 1.6));
                if (target.hurt(damageSources().mobProjectile(this, prime), damage * scale)
                        && reportsArmHit && target instanceof LivingEntity living)
                    prime.reportArmHit(SkeletronPrimeArm.CANNON, living);
            }
        }
        discard();
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        return LibEntityUtils.canMobHit(getOwner(), target) && super.canHitEntity(target);
    }
}
