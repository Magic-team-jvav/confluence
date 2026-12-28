package org.confluence.mod.common.entity.projectile.whip;

import it.unimi.dsi.fastutil.objects.ReferenceOpenHashSet;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.confluence.lib.util.LibEntityUtils;
import org.confluence.mod.common.entity.projectile.DamageSettableProjectile;
import org.confluence.mod.common.item.whip.WhipDamageSource;
import org.confluence.mod.mixed.Immunity;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;
import java.util.Set;

/// 短时鞭标效果。服务端决定目标和伤害，射弹类型由注册时的工厂确定。
public final class WhipEffectProjectile extends DamageSettableProjectile implements Immunity {
    private static final Immunity LIGHTNING = new Immunity() {
        @Override
        public Type confluence$getImmunityType() {
            return Type.LOCAL;
        }

        @Override
        public int confluence$getImmunityDuration(DamageSource source) {
            return 0;
        }
    };

    private final Kind kind;
    private final Set<Entity> visited = new ReferenceOpenHashSet<>();
    private @Nullable LivingEntity target;
    private @Nullable LivingEntity origin;
    private int expires;
    private int nextHit;

    public WhipEffectProjectile(EntityType<? extends WhipEffectProjectile> type, Level level, Kind kind) {
        super(type, level);
        this.kind = kind;
        this.noPhysics = true;
        setNoGravity(true);
    }

    public static @Nullable WhipEffectProjectile spawn(Player owner, LivingEntity victim, EntityType<WhipEffectProjectile> type, float damage) {
        return spawn(owner, victim, type, damage, victim.getBoundingBox().getCenter(), Vec3.ZERO);
    }

    public static @Nullable WhipEffectProjectile spawn(Player owner, LivingEntity victim, EntityType<WhipEffectProjectile> type, float damage, Vec3 position, Vec3 velocity) {
        WhipEffectProjectile shot = type.create(owner.level());
        if (shot == null) {
            return null;
        }
        shot.setOwner(owner);
        shot.setDamage(damage);
        shot.origin = victim;
        shot.refresh(victim);
        shot.setPos(position);
        shot.setDeltaMovement(velocity);
        switch (shot.kind) {
            case METEOR -> shot.setPos(position.add(0, 8, 0));
            case REAP -> shot.visited.add(LibEntityUtils.dedupeIdentity(victim));
            case BEAM -> shot.placeEye(position);
            case STAR ->
                    shot.setDeltaMovement(owner.getRandom().nextDouble() - 0.5, 0.5, owner.getRandom().nextDouble() - 0.5);
        }
        return owner.level().addFreshEntity(shot) ? shot : null;
    }

    /// 同一玩家的蜘蛛或雪花重复命中只更新目标和寿命。
    public void refresh(LivingEntity victim) {
        this.target = victim;
        this.expires = tickCount + kind().lifetime;
    }

    public Kind kind() {
        return kind;
    }

    /// 按逻辑实体去重，排除主目标的其余部件。距离单位为格。
    public static List<LivingEntity> nearby(Player owner, LivingEntity victim, double radius, int limit) {
        Vec3 center = victim.getBoundingBox().getCenter();
        Set<Entity> seen = new ReferenceOpenHashSet<>();
        seen.add(LibEntityUtils.dedupeIdentity(victim));
        return owner.level().getEntitiesOfClass(
                        LivingEntity.class, victim.getBoundingBox().inflate(radius),
                        other -> valid(owner, other) && other.getBoundingBox().distanceToSqr(center) <= radius * radius
                ).stream().sorted(Comparator.comparingDouble(other -> other.distanceToSqr(center)))
                .filter(other -> seen.add(LibEntityUtils.dedupeIdentity(other))).limit(limit).toList();
    }

    public static void lightning(Player owner, LivingEntity victim, LivingEntity other) {
        line((ServerLevel) owner.level(), victim.getBoundingBox().getCenter(), other.getBoundingBox().getCenter(), ParticleTypes.ELECTRIC_SPARK);
        Immunity.hurt(LIGHTNING, other, new WhipDamageSource(owner, 0), 20);
    }

    @Override
    public Type confluence$getImmunityType() {
        return Type.LOCAL;
    }

    @Override
    public int confluence$getImmunityDuration(DamageSource source) {
        return 0;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        if (tickCount >= expires || !(getOwner() instanceof Player owner) || !owner.isAlive() || owner.level() != level) {
            discard();
            return;
        }
        switch (kind()) {
            case METEOR -> {
                setPos(position().add(0, -1, 0));
                if (tickCount == 8) {
                    level.sendParticles(ParticleTypes.EXPLOSION, getX(), getY(), getZ(), 1, 0, 0, 0, 0);
                    for (LivingEntity other : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(2))) {
                        if (valid(owner, other) && visited.add(LibEntityUtils.dedupeIdentity(other))) {
                            strike(owner, other, 0);
                        }
                    }
                    discard();
                }
            }
            case REAP -> {
                if (tickCount % 2 == 0) return;
                LivingEntity next = nearest(owner, 25);
                if (next == null) {
                    discard();
                    return;
                }
                Vec3 destination = next.getBoundingBox().getCenter();
                line(level, position(), destination, ParticleTypes.SQUID_INK);
                setPos(destination);
                visited.add(LibEntityUtils.dedupeIdentity(next));
                strike(owner, next, 0);
                if (visited.size() >= 4) discard();
            }
            case BEAM -> {
                if (!valid(owner, target)) {
                    discard();
                    return;
                }
                if (tickCount % 6 == 0) {
                    Vec3 center = target.getBoundingBox().getCenter();
                    line(level, position(), center, ParticleTypes.END_ROD);
                    if (!strike(owner, target, 50) || tickCount >= 18) {
                        discard();
                    } else {
                        placeEye(center);
                    }
                }
            }
            default -> home(owner);
        }
    }

    private void home(Player owner) {
        boolean petal = kind() == Kind.PETAL;
        boolean companion = kind() == Kind.SPIDER || kind() == Kind.SNOWFLAKE;
        if (!companion && tickCount < 5) {
            setPos(position().add(getDeltaMovement()));
            return;
        }
        if (!valid(owner, target) || (petal && tickCount <= 10 && target == origin)) {
            this.target = nearest(owner, 24);
        }
        if (target == null) {
            setDeltaMovement(getDeltaMovement().scale(0.8));
            setPos(position().add(getDeltaMovement()));
            return;
        }
        Vec3 center = target.getBoundingBox().getCenter();
        if (companion && tickCount < nextHit) {
            double angle = tickCount * 0.45;
            double radius = (target.getBbWidth() * 0.5 + 0.6) * Math.sin(Math.PI * (nextHit - tickCount) / 10);
            center = center.add(Math.cos(angle) * radius, radius * 0.5, Math.sin(angle) * radius);
        }
        Vec3 delta = center.subtract(position());
        double speed = companion ? 0.65 : 1.4;
        Vec3 step = delta.lengthSqr() <= speed * speed ? delta : delta.normalize().scale(speed);
        setDeltaMovement(step);
        setPos(position().add(step));
        if (tickCount < nextHit || !target.getBoundingBox().inflate(0.25).contains(position()))
            return;
        strike(owner, target, companion ? 30 : 0);
        if (companion) {
            this.nextHit = tickCount + 10;
        } else {
            discard();
        }
    }

    private @Nullable LivingEntity nearest(Player owner, double radius) {
        List<LivingEntity> candidates = level().getEntitiesOfClass(
                LivingEntity.class, getBoundingBox().inflate(radius),
                other -> valid(owner, other) && distanceToSqr(other) <= radius * radius
                        && !visited.contains(LibEntityUtils.dedupeIdentity(other))
                        && !(kind() == Kind.PETAL && tickCount <= 10 && other == origin)
        );
        return candidates.stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    private static boolean valid(Player owner, @Nullable LivingEntity victim) {
        return victim != null && victim != owner && victim.isAlive() && victim.level() == owner.level()
                && !owner.isAlliedTo(victim) && LibEntityUtils.canHit(owner, victim);
    }

    private boolean strike(Player owner, LivingEntity victim, float pierce) {
        return Immunity.hurt(this, victim, new WhipDamageSource(owner, pierce), damage);
    }

    private void placeEye(Vec3 center) {
        double angle = random.nextDouble() * Math.PI * 2;
        setPos(center.add(Math.cos(angle) * 3, 2, Math.sin(angle) * 3));
    }

    private static void line(ServerLevel level, Vec3 from, Vec3 to, ParticleOptions particle) {
        int count = Math.min(48, (int) (from.distanceTo(to) * 3) + 1);
        for (int i = 0; i <= count; i++) {
            Vec3 point = from.lerp(to, (double) i / count);
            level.sendParticles(particle, point.x, point.y, point.z, 1, 0.04, 0.04, 0.04, 0);
        }
    }

    public enum Kind {
        SPIDER(60),
        SNOWFLAKE(60),
        METEOR(10),
        PETAL(40),
        REAP(8),
        STAR(40),
        BEAM(20);

        private final int lifetime;

        Kind(int lifetime) {
            this.lifetime = lifetime;
        }
    }
}
