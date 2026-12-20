package org.confluence.mod.common.entity.projectile;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.confluence.lib.util.LibEntityUtils;
import org.confluence.mod.common.init.ModSecretSeeds;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public class ClownBomb extends ThrowableProjectile implements GeoEntity {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public ClownBomb(EntityType<? extends ClownBomb> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    private float damage;

    public void setDamage(float damage) {
        this.damage = damage;
    }

    @Override
    protected double getDefaultGravity() {
        return 0.07;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server) || isRemoved()) return;
        if (tickCount >= 100 || !ModSecretSeeds.CELEBRATIONMK10.match(server) && !server.getEntities(this, getBoundingBox().inflate(2.5),
                entity -> distanceToSqr(entity) < 6.25 && canHitEntity(entity)).isEmpty())
            explode();
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return super.canHitEntity(entity) && LibEntityUtils.canMobHit(getOwner(), entity);
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        Vec3 normal = Vec3.atLowerCornerOf(hit.getDirection().getNormal());
        Vec3 speed = getDeltaMovement();
        Vec3 bounce = speed.subtract(normal.scale(1.55 * speed.dot(normal)));
        if (normal.y > 0) bounce = bounce.multiply(0.8, bounce.y < 0.09 ? 0 : 1, 0.8);
        setPos(hit.getLocation().add(normal.scale(0.01)));
        setDeltaMovement(bounce);
        hasImpulse = true;
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        setPos(hit.getLocation());
        explode();
    }

    private void explode() {
        if (!(level() instanceof ServerLevel server) || isRemoved()) return;
        if (getOwner() instanceof Mob owner) detonate(server, this, owner, 4, damage);
        else discard();
    }

    /// 以爆心为中心检查完整伤害范围，半径单位为格，不破坏地形。
    public static void detonate(ServerLevel server, Entity bomb, Mob owner, double radius, float damage) {
        Vec3 center = bomb.getBoundingBox().getCenter();
        server.sendParticles(ParticleTypes.EXPLOSION_EMITTER, center.x, center.y, center.z, 1, 0, 0, 0, 0);
        server.playSound(null, bomb.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1, 1);
        for (Entity victim : LibEntityUtils.areaTargets(server, bomb, new AABB(center, center).inflate(radius),
                entity -> LibEntityUtils.canMobHit(owner, entity))) {
            victim.hurt(server.damageSources().mobProjectile(bomb, owner), damage);
        }
        bomb.discard();
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        RawAnimation fly = RawAnimation.begin().thenLoop("move.fly");
        controllers.add(new AnimationController<>(this, state -> state.setAndContinue(fly)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
