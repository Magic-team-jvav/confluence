package org.confluence.mod.common.entity.projectile;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.confluence.mod.common.init.ModEffects;
import org.joml.Vector3f;

public final class DeerclopsThrownIceProjectile extends StraightMonsterProjectile {
    private static final EntityDataAccessor<Vector3f> DATA_ROTATION_AXIS = SynchedEntityData.defineId(DeerclopsThrownIceProjectile.class, EntityDataSerializers.VECTOR3);
    private static final int LIFETIME = 200;
    private static final double GRAVITY = 0.108;
    private static final double DRAG = 0.98;

    private final float rotationSpeed;

    public DeerclopsThrownIceProjectile(EntityType<? extends DeerclopsThrownIceProjectile> type, Level level) {
        super(type, level);
        Vector3f rotationAxis = new Vector3f(random.nextFloat() - 0.5F, random.nextFloat() - 0.5F, random.nextFloat() - 0.5F);
        if (rotationAxis.lengthSquared() < 1.0E-4F) {
            rotationAxis.set(0.0F, 1.0F, 0.0F);
        }
        rotationAxis.normalize();
        entityData.set(DATA_ROTATION_AXIS, rotationAxis);
        this.rotationSpeed = 0.08F + random.nextFloat() * 0.22F;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_ROTATION_AXIS, new Vector3f(0.0F, 1.0F, 0.0F));
    }

    public void configure(Mob owner, Vec3 origin, Vec3 landing, float damage) {
        Vec3 offset = landing.subtract(origin);
        int ticks = 14 + (int) (offset.horizontalDistance() * 0.3) + random.nextInt(5);
        // 每刻先施加重力和阻力再移动，按速度衰减的等比和反推初速度。
        double travel = DRAG * (1.0 - Math.pow(DRAG, ticks)) / (1.0 - DRAG);
        double drop = GRAVITY * DRAG * (ticks - travel) / (1.0 - DRAG);
        Vec3 velocity = offset.add(0, drop, 0).scale(1.0 / travel);
        super.configure(owner, origin, velocity, damage, LIFETIME);
    }

    public Vector3f getRotationAxis() {
        return entityData.get(DATA_ROTATION_AXIS);
    }

    public float getRotationSpeed() {
        return rotationSpeed;
    }

    @Override
    protected Vec3 modifyVelocity(Vec3 velocity) {
        return velocity.add(0.0, -GRAVITY, 0.0).scale(DRAG);
    }

    @Override
    protected void onSuccessfulHit(Mob owner, LivingEntity target) {
        target.addEffect(new MobEffectInstance(ModEffects.FROST_BURN, 100));
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        if (level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY(), getZ(), 50, 0.3, 0.3, 0.3, 0.2);
        }
        super.onHitBlock(result);
    }
}
