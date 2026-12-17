package org.confluence.mod.common.entity.projectile;

import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.confluence.lib.util.LibEntityUtils;
import org.confluence.lib.util.LibUtils;
import org.confluence.mod.common.data.map.CreatureDefinition.ProjectileOverrides;
import org.confluence.mod.common.init.ModEffects;
import org.joml.Vector3f;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/// 每条冰刺波只命中同一目标一次，分段高度由服务端沿地形采样。
public final class DeerclopsIcePillarProjectile extends Projectile implements GeoEntity {
    public static final List<Section> SECTIONS = List.of(
            section("bone4", 0, 0, 0.55, 1.5),
            section("bone3", 2, 1.65, 0.65, 3.25),
            section("bone2", 5, 4, 1.0, 6.25),
            section("bone", 8, 7.1, 1.55, 8.75)
    );
    private static final EntityDataAccessor<Vector3f> DATA_WAVE_DIRECTION = SynchedEntityData.defineId(DeerclopsIcePillarProjectile.class, EntityDataSerializers.VECTOR3);
    private static final int LIFETIME = 40;

    private final Set<UUID> hitEntities = new ObjectOpenHashSet<>();
    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
    private float damage;

    public DeerclopsIcePillarProjectile(EntityType<? extends DeerclopsIcePillarProjectile> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    public void configure(Mob owner, Vec3 direction, float damage) {
        setOwner(owner);
        setPos(owner.position().add(direction.scale(owner.getBbWidth() * 0.5 + 0.5)));
        this.damage = ProjectileOverrides.get(owner, getType()).damageOr(damage);
        entityData.set(DATA_WAVE_DIRECTION, direction.toVector3f());

        // 逐格检查相邻落差，遇到高墙或断崖时截断后续冰刺。
        double height = getY();
        double distance = -1.0;
        for (Section section : SECTIONS) {
            while (distance < section.distance()) {
                distance = Math.min(section.distance(), distance + 1);
                Vec3 point = position().add(direction.scale(distance));
                if (!LibUtils.hasChunkAt(level(), BlockPos.containing(point))) return;
                Vec3 from = new Vec3(point.x, height + 1.25, point.z);
                var hit = level().clip(new ClipContext(from, from.add(0, -3, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
                if (hit.getType() == HitResult.Type.MISS || hit.isInside()) return;
                height = hit.getLocation().y;
            }
            entityData.set(section.offset(), (float) (height - getY()));
        }
    }

    public Vec3 getWaveDirection() {
        return new Vec3(entityData.get(DATA_WAVE_DIRECTION));
    }

    public float heightOffset(Section section) {
        return entityData.get(section.offset());
    }

    public boolean isVisible(Section section, float age) {
        return age >= section.delay() && age < LIFETIME - section.delay() && Float.isFinite(heightOffset(section));
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(10, 20, 10);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_WAVE_DIRECTION, new Vector3f(0, 0, 1));
        for (Section section : SECTIONS) builder.define(section.offset(), Float.NaN);
    }

    @Override
    public void tick() {
        super.tick();
        if (tickCount >= LIFETIME) {
            discard();
            return;
        }
        if (level().isClientSide || !(getOwner() instanceof Mob owner)) return;
        Vec3 direction = getWaveDirection();
        for (Section section : SECTIONS) {
            if (!isVisible(section, tickCount)) continue;
            Vec3 feet = position().add(direction.scale(section.distance())).add(0, heightOffset(section), 0);
            AABB bounds = AABB.ofSize(feet.add(0, section.height() * 0.5, 0), section.radius() * 2, section.height(), section.radius() * 2);
            for (Entity target : LibEntityUtils.areaTargets(level(), this, bounds, this::canHitEntity)) {
                if (hitEntities.add(LibEntityUtils.dedupeIdentity(target).getUUID()) && target.hurt(damageSources().mobProjectile(this, owner), damage)) {
                    LivingEntity living = LibEntityUtils.effectTarget(target);
                    if (living != null)
                        living.addEffect(new MobEffectInstance(ModEffects.FROST_BURN, 100));
                }
            }
        }
    }

    @Override
    public boolean canHitEntity(Entity target) {
        return LibEntityUtils.canMobHit(getOwner(), target)
                && !hitEntities.contains(LibEntityUtils.dedupeIdentity(target).getUUID());
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {}

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animationCache;
    }

    private static Section section(String bone, int delay, double distance, double radius, double height) {
        return new Section(bone, delay, distance, radius, height, SynchedEntityData.defineId(DeerclopsIcePillarProjectile.class, EntityDataSerializers.FLOAT));
    }

    /// @param bone     对应冰刺模型的骨骼名。
    /// @param delay    出现和提前隐去的时间，单位为刻。
    /// @param distance 冰刺中心沿波前进的距离，单位为格。
    /// @param radius   水平碰撞半径，单位为格。
    /// @param height   碰撞高度，单位为格。
    /// @param offset   相对起点的地面高度差，单位为格。
    public record Section(String bone, int delay, double distance, double radius, double height,
                          EntityDataAccessor<Float> offset) {}
}
