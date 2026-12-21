package org.confluence.mod.common.entity.projectile.mana;

import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.PartEntity;
import org.confluence.lib.color.FloatRGB;
import org.confluence.lib.util.LibEntityUtils;
import org.confluence.mod.common.item.mana.gem.GemCastSnapshot;
import org.confluence.mod.common.item.mana.gem.GemType;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * 宝石射弹服务端 60Hz（每刻 3 子步）权威弹道、碰撞、视线与终结结算状态。
 */
final class GemProjectileSimulation {
    private static final UUID ARMOR_PENETRATION_UUID = UUID.fromString("9e7a2e41-5832-4c1b-9e6d-2b4a7f18c305");

    private final int flags;
    private final int staffGemOrdinal;
    private final long castSeq;
    private final long seed;
    private final double damageMultiplier;
    private final float boltDamage;
    private final float explosionDamage;
    private final float knockback;
    private final int armorPenetration;
    private final int maxLifetimeSubsteps;
    private final float wavePhase;

    private int pierceRemaining;
    private int substepAge;
    private Vec3 substepVelocity;
    private Vec3 waveAxis;
    private float jadeScale;
    private boolean jadeStalled;
    private boolean killed;
    private int homingTargetId;
    private final Deque<Vec3> historyPositions;
    private final Map<UUID, Integer> localImmunity;

    private GemProjectileSimulation(
            int flags,
            int staffGemOrdinal,
            long castSeq,
            long seed,
            double damageMultiplier,
            float boltDamage,
            float explosionDamage,
            float knockback,
            int armorPenetration,
            int pierceRemaining,
            int substepAge,
            int maxLifetimeSubsteps,
            float wavePhase,
            Vec3 substepVelocity,
            Vec3 waveAxis,
            float jadeScale,
            boolean jadeStalled,
            int homingTargetId,
            Deque<Vec3> historyPositions,
            Map<UUID, Integer> localImmunity
    ) {
        this.flags = flags;
        this.staffGemOrdinal = staffGemOrdinal;
        this.castSeq = castSeq;
        this.seed = seed;
        this.damageMultiplier = damageMultiplier;
        this.boltDamage = boltDamage;
        this.explosionDamage = explosionDamage;
        this.knockback = knockback;
        this.armorPenetration = armorPenetration;
        this.pierceRemaining = pierceRemaining;
        this.substepAge = substepAge;
        this.maxLifetimeSubsteps = maxLifetimeSubsteps;
        this.wavePhase = wavePhase;
        this.substepVelocity = substepVelocity;
        this.waveAxis = waveAxis;
        this.jadeScale = jadeScale;
        this.jadeStalled = jadeStalled;
        this.homingTargetId = homingTargetId;
        this.historyPositions = historyPositions;
        this.localImmunity = localImmunity;
    }

    static GemProjectileSimulation fromSnapshot(GemCastSnapshot snapshot, Vec3 initialSubstepVelocity, Vec3 waveAxis, float wavePhase, long boltSeed) {
        int staffOrdinal = snapshot.staffGem() != null ? snapshot.staffGem().ordinal() : -1;
        Vec3 safeAxis = waveAxis.lengthSqr() > 1.0E-8D ? waveAxis.normalize() : new Vec3(1.0D, 0.0D, 0.0D);
        return new GemProjectileSimulation(
                snapshot.flags(),
                staffOrdinal,
                snapshot.castSeq(),
                boltSeed,
                snapshot.damageMultiplier(),
                snapshot.boltDamage(),
                snapshot.explosionDamage(),
                snapshot.knockback(),
                snapshot.armorPenetration(),
                snapshot.pierceBudget(),
                0,
                snapshot.lifetimeSubsteps(),
                wavePhase,
                initialSubstepVelocity,
                safeAxis,
                1.0F,
                false,
                -1,
                new ArrayDeque<>(5),
                new HashMap<>()
        );
    }

    float getJadeScale() {
        return jadeScale;
    }

    int getHomingTargetId() {
        return homingTargetId;
    }

    void tickServer(BaseManaStaffProjectileEntity entity) {
        if (!this.killed) {
            Vec3 tickStart = entity.position();
            boolean impulseNeeded = false;
            for (int step = 0; step < 3 && !this.killed && !entity.isRemoved(); step++) {
                if (runSubstep(entity)) {
                    impulseNeeded = true;
                }
            }
            if (!this.killed && !entity.isRemoved()) {
                Vec3 tickDisplacement = this.jadeStalled ? Vec3.ZERO : entity.position().subtract(tickStart);
                entity.setDeltaMovement(tickDisplacement);
                entity.setGemScale(this.jadeScale);
                entity.setHomingTargetId(this.homingTargetId);
                if (impulseNeeded) {
                    entity.hasImpulse = true;
                }
            }
        }
    }

    private boolean runSubstep(BaseManaStaffProjectileEntity entity) {
        this.substepAge++;
        tickLocalImmunity();
        if (this.substepAge > this.maxLifetimeSubsteps) {
            kill(entity, entity.position());
            return false;
        }

        Vec3 startPos = entity.position();
        recordHistory(startPos);

        boolean impulseNeeded = false;
        boolean hasJade = GemCastSnapshot.hasFlag(this.flags, GemType.JADE);
        if (hasJade) {
            double speed = this.substepVelocity.length();
            if (speed > 0.1D / 32.0D) {
                this.substepVelocity = this.substepVelocity.scale(0.97D);
            } else {
                this.jadeScale -= 0.005F;
                if (this.jadeScale < 0.1F) {
                    kill(entity, startPos);
                    return false;
                }
            }
        }

        if (GemCastSnapshot.hasFlag(this.flags, GemType.AMETHYST) && !this.jadeStalled) {
            applyAmethystHoming(entity, startPos, hasJade);
        }

        Vec3 stepMove = this.jadeStalled ? Vec3.ZERO : this.substepVelocity;
        if (GemCastSnapshot.hasFlag(this.flags, GemType.SAPPHIRE) && !this.jadeStalled) {
            updateWaveAxis();
            double prevAngle = (Math.PI * 2.0D) * (this.substepAge - 1) / 20.0D + this.wavePhase;
            double currAngle = (Math.PI * 2.0D) * this.substepAge / 20.0D + this.wavePhase;
            double sinDiff = Math.sin(currAngle) - Math.sin(prevAngle);
            stepMove = stepMove.add(this.waveAxis.scale(sinDiff * (6.0D / 32.0D)));
        }

        Vec3 targetPos = startPos.add(stepMove);
        Level level = entity.level();
        boolean hitBlock = false;
        BlockHitResult blockHit = null;
        Vec3 endPos = targetPos;
        if (!this.jadeStalled && stepMove.lengthSqr() > 1.0E-12D) {
            blockHit = level.clip(new ClipContext(startPos, targetPos, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, entity));
            if (blockHit.getType() == HitResult.Type.BLOCK) {
                hitBlock = true;
                endPos = pullBackFromBlock(blockHit);
            }
        }

        if (processEntityHits(entity, startPos, endPos, hasJade)) {
            return false;
        }

        entity.setPos(endPos.x, endPos.y, endPos.z);

        if (hitBlock) {
            if (GemCastSnapshot.hasFlag(this.flags, GemType.AMBER)) {
                this.pierceRemaining--;
                if (this.pierceRemaining <= 0) {
                    kill(entity, endPos);
                    return false;
                }
                double preBounceSpeed = this.substepVelocity.length();
                this.substepVelocity = reflectVelocity(this.substepVelocity, blockHit.getDirection().getAxis());
                if (GemCastSnapshot.hasFlag(this.flags, GemType.AMETHYST)) {
                    Entity bounceTarget = findNearestHomingTarget(entity, endPos, 2400.0D / 32.0D);
                    if (bounceTarget != null) {
                        this.homingTargetId = bounceTarget.getId();
                        Vec3 toTarget = bounceTarget.getBoundingBox().getCenter().subtract(endPos);
                        if (toTarget.lengthSqr() > 1.0E-8D) {
                            this.substepVelocity = toTarget.normalize().scale(preBounceSpeed * 0.8D);
                        }
                    }
                }
                impulseNeeded = true;
            } else if (hasJade) {
                this.substepVelocity = Vec3.ZERO;
                if (!this.jadeStalled) {
                    this.jadeStalled = true;
                    impulseNeeded = true;
                }
            } else {
                kill(entity, endPos);
                return false;
            }
        }

        return impulseNeeded;
    }

    private void applyAmethystHoming(BaseManaStaffProjectileEntity entity, Vec3 origin, boolean hasJade) {
        double searchRadius = (hasJade || GemCastSnapshot.hasFlag(this.flags, GemType.AMBER))
                ? (1000.0D / 32.0D)
                : (500.0D / 32.0D);
        Entity target = findNearestHomingTarget(entity, origin, searchRadius);
        if (target == null) {
            this.homingTargetId = -1;
        } else {
            this.homingTargetId = target.getId();
            Vec3 toTarget = target.getBoundingBox().getCenter().subtract(origin);
            double dist = toTarget.length();
            if (dist > 1.0E-6D) {
                double desiredSpeed = hasJade ? (16.0D / 32.0D) : (8.0D / 32.0D);
                double currentSpeed = this.substepVelocity.length();
                double blendAlpha = dist < 3.0D ? 0.14D : 0.075D;
                if (hasJade && currentSpeed > desiredSpeed) {
                    double ratio = desiredSpeed / currentSpeed;
                    blendAlpha *= ratio * ratio;
                }
                double blendSpeed = dist < 3.0D ? desiredSpeed : Math.max(currentSpeed, desiredSpeed);
                Vec3 desiredVel = toTarget.scale(blendSpeed / dist);
                this.substepVelocity = this.substepVelocity.lerp(desiredVel, blendAlpha);
                if (!hasJade && dist >= 3.0D && this.substepVelocity.lengthSqr() > 1.0E-8D) {
                    this.substepVelocity = this.substepVelocity.normalize().scale(Mth.lerp(blendAlpha, currentSpeed, blendSpeed));
                }
            }
        }
    }

    private @Nullable Entity findNearestHomingTarget(BaseManaStaffProjectileEntity entity, Vec3 origin, double radius) {
        AABB box = new AABB(origin.x - radius, origin.y - radius, origin.z - radius, origin.x + radius, origin.y + radius, origin.z + radius);
        double radiusSqr = radius * radius;
        Entity nearest = null;
        double bestDistSqr = radiusSqr;
        Level level = entity.level();
        for (Entity candidate : level.getEntities(entity, box, target -> canHomeTarget(entity, target))) {
            Vec3 center = candidate.getBoundingBox().getCenter();
            double distSqr = origin.distanceToSqr(center);
            if (distSqr <= bestDistSqr && hasLineOfSightToEntity(level, origin, candidate, entity)) {
                bestDistSqr = distSqr;
                nearest = candidate;
            }
        }
        return nearest;
    }

    private void updateWaveAxis() {
        if (this.substepVelocity.lengthSqr() > 1.0E-10D) {
            Vec3 dir = this.substepVelocity.normalize();
            Vec3 projected = this.waveAxis.subtract(dir.scale(this.waveAxis.dot(dir)));
            if (projected.lengthSqr() > 1.0E-8D) {
                this.waveAxis = projected.normalize();
            } else {
                Vec3 fallback = Math.abs(dir.y) > 0.98D ? new Vec3(1.0D, 0.0D, 0.0D) : new Vec3(0.0D, 1.0D, 0.0D);
                this.waveAxis = dir.cross(fallback).normalize();
            }
        }
    }

    private boolean processEntityHits(BaseManaStaffProjectileEntity entity, Vec3 startPos, Vec3 endPos, boolean hasJade) {
        double halfExtent = GemCastSnapshot.hasFlag(this.flags, GemType.DIAMOND) ? (35.0D / 32.0D) : (5.0D / 32.0D);
        AABB queryBox = new AABB(startPos, endPos).inflate(halfExtent);
        if (hasJade) {
            for (Vec3 historyPos : this.historyPositions) {
                queryBox = queryBox.minmax(new AABB(historyPos, historyPos).inflate(halfExtent));
            }
        }

        Level level = entity.level();
        List<Entity> candidates = level.getEntities(entity, queryBox, target -> canHitTarget(entity, target));
        if (candidates.isEmpty()) {
            return false;
        }

        List<HitCandidate> hits = new ArrayList<>();
        for (Entity target : candidates) {
            UUID dedupeId = LibEntityUtils.dedupeIdentity(target).getUUID();
            if (this.localImmunity.getOrDefault(dedupeId, 0) > 0) {
                continue;
            }
            AABB expanded = target.getBoundingBox().inflate(halfExtent);
            Vec3 checkPoint = findSegmentIntersection(expanded, startPos, endPos);
            if (checkPoint != null && hasLineOfSightToEntity(level, checkPoint, target, entity)) {
                hits.add(new HitCandidate(target, dedupeId, checkPoint, startPos.distanceToSqr(checkPoint), 0));
            } else if (hasJade) {
                int histOrder = 1;
                for (Vec3 historyPos : this.historyPositions) {
                    if (expanded.contains(historyPos) && hasLineOfSightToEntity(level, historyPos, target, entity)) {
                        hits.add(new HitCandidate(target, dedupeId, historyPos, 0.0D, histOrder));
                        break;
                    }
                    histOrder++;
                }
            }
        }

        if (hits.isEmpty()) {
            return false;
        }

        hits.sort(Comparator.comparingInt(HitCandidate::priority).thenComparingDouble(HitCandidate::distanceSqr));
        Set<UUID> hitThisSubstep = new HashSet<>();
        for (HitCandidate hit : hits) {
            if (hitThisSubstep.add(hit.dedupeId())) {
                if (hurtTarget(entity, hit.target(), hit.hitPos(), this.boltDamage, this.knockback, 0.5D, 0.2D)) {
                    this.localImmunity.put(hit.dedupeId(), 60);
                    this.pierceRemaining--;
                    if (this.pierceRemaining <= 0) {
                        entity.setPos(hit.hitPos().x, hit.hitPos().y, hit.hitPos().z);
                        kill(entity, hit.hitPos());
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private boolean hurtTarget(BaseManaStaffProjectileEntity entity, Entity target, Vec3 hitPos, float damage, float appliedKnockback, double knockbackStrength, double knockbackMotionY) {
        LivingEntity living = resolveLivingTarget(target);
        int prevTargetInvuln = target.invulnerableTime;
        int prevLivingInvuln = living != null ? living.invulnerableTime : 0;
        if (target.invulnerableTime > 10) {
            target.invulnerableTime = 0;
        }
        if (living != null && living != target && living.invulnerableTime > 10) {
            living.invulnerableTime = 0;
        }

        AttributeInstance armorAttr = this.armorPenetration > 0 && living != null ? living.getAttribute(Attributes.ARMOR) : null;
        double reducedArmor = 0.0D;
        if (armorAttr != null) {
            double currentArmor = armorAttr.getValue();
            if (currentArmor > 0.0D) {
                reducedArmor = Math.min(this.armorPenetration, currentArmor);
                armorAttr.removeModifier(ARMOR_PENETRATION_UUID);
                armorAttr.addTransientModifier(new AttributeModifier(ARMOR_PENETRATION_UUID, "Gem staff armor penetration", -reducedArmor, AttributeModifier.Operation.ADDITION));
            }
        }

        Vec3 prevPos = entity.position();
        entity.setPos(hitPos.x, hitPos.y, hitPos.z);
        boolean hit;
        try {
            hit = target.hurt(entity.getDamageSource(), damage);
        } finally {
            if (reducedArmor > 0.0D && armorAttr != null) {
                armorAttr.removeModifier(ARMOR_PENETRATION_UUID);
            }
            entity.setPos(prevPos.x, prevPos.y, prevPos.z);
        }

        if (hit) {
            if ((appliedKnockback > 0.0F && knockbackStrength > 0.0D) || knockbackMotionY > 0.0D) {
                entity.setPos(hitPos.x, hitPos.y, hitPos.z);
                LibEntityUtils.knockBackA2B(entity, LibEntityUtils.encounterOwner(target), appliedKnockback * knockbackStrength, knockbackMotionY);
                entity.setPos(prevPos.x, prevPos.y, prevPos.z);
            }
            entity.afterHurtTarget(target);
        } else {
            target.invulnerableTime = prevTargetInvuln;
            if (living != null && living != target) {
                living.invulnerableTime = prevLivingInvuln;
            }
        }
        return hit;
    }

    private void kill(BaseManaStaffProjectileEntity entity, Vec3 deathPos) {
        if (!this.killed) {
            this.killed = true;
            entity.setPos(deathPos.x, deathPos.y, deathPos.z);
            if (GemCastSnapshot.hasFlag(this.flags, GemType.TOPAZ) && !entity.level().isClientSide) {
                double half = 80.0D / 32.0D;
                AABB explosionBox = new AABB(
                        deathPos.x - half, deathPos.y - half, deathPos.z - half,
                        deathPos.x + half, deathPos.y + half, deathPos.z + half
                );
                float burstKnockback = this.knockback * 0.35F;
                Set<UUID> exploded = new HashSet<>();
                for (Entity target : entity.level().getEntities(entity, explosionBox, candidate -> canHitTarget(entity, candidate))) {
                    UUID dedupeId = LibEntityUtils.dedupeIdentity(target).getUUID();
                    if (this.localImmunity.getOrDefault(dedupeId, 0) < 60 && exploded.add(dedupeId)) {
                        hurtTarget(entity, target, deathPos, this.explosionDamage, burstKnockback, 0.5D, 0.2D * 0.35D);
                    }
                }
                if (entity.level() instanceof ServerLevel serverLevel) {
                    FloatRGB color = entity.getVariant().color();
                    DustParticleOptions dust = new DustParticleOptions(new Vector3f(color.red(), color.green(), color.blue()), 1.4F);
                    serverLevel.sendParticles(dust, deathPos.x, deathPos.y, deathPos.z, 18, 1.0D, 1.0D, 1.0D, 0.08D);
                }
            }
            entity.discard();
        }
    }

    private boolean canHitTarget(BaseManaStaffProjectileEntity entity, Entity target) {
        if (target.isSpectator() || !target.isAlive() || !target.isPickable()) {
            return false;
        }
        if (target.isInvulnerableTo(entity.getDamageSource())) {
            return false;
        }
        Entity owner = entity.getOwner();
        Entity encountered = LibEntityUtils.encounterOwner(target);
        if (owner != null) {
            if (target == owner || encountered == owner || target.isPassengerOfSameVehicle(owner)) {
                return false;
            }
            if (target.isAlliedTo(owner) || encountered.isAlliedTo(owner)) {
                return false;
            }
            if (target instanceof OwnableEntity ownable && owner.getUUID().equals(ownable.getOwnerUUID())) {
                return false;
            }
            if (owner instanceof Player ownerPlayer && encountered instanceof Player targetPlayer && !ownerPlayer.canHarmPlayer(targetPlayer)) {
                return false;
            }
        }
        return true;
    }

    private boolean canHomeTarget(BaseManaStaffProjectileEntity entity, Entity target) {
        if (!canHitTarget(entity, target) || target instanceof ArmorStand) {
            return false;
        }
        LivingEntity living = resolveLivingTarget(target);
        if (living == null || !living.isAlive() || !living.isAttackable()) {
            return false;
        }
        UUID dedupeId = LibEntityUtils.dedupeIdentity(target).getUUID();
        return this.localImmunity.getOrDefault(dedupeId, 0) <= 0;
    }

    private void recordHistory(Vec3 pos) {
        this.historyPositions.addFirst(pos);
        while (this.historyPositions.size() > 5) {
            this.historyPositions.removeLast();
        }
    }

    private void tickLocalImmunity() {
        Iterator<Map.Entry<UUID, Integer>> iterator = this.localImmunity.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, Integer> entry = iterator.next();
            int remaining = entry.getValue() - 1;
            if (remaining <= 0) {
                iterator.remove();
            } else {
                entry.setValue(remaining);
            }
        }
    }

    private static Vec3 pullBackFromBlock(BlockHitResult blockHit) {
        Vec3 normal = Vec3.atLowerCornerOf(blockHit.getDirection().getNormal());
        return blockHit.getLocation().add(normal.scale(0.02D));
    }

    private static Vec3 reflectVelocity(Vec3 velocity, Direction.Axis axis) {
        if (axis == Direction.Axis.X) {
            return new Vec3(-velocity.x * 0.8D, velocity.y, velocity.z);
        }
        if (axis == Direction.Axis.Y) {
            return new Vec3(velocity.x, -velocity.y * 0.8D, velocity.z);
        }
        return new Vec3(velocity.x, velocity.y, -velocity.z * 0.8D);
    }

    private static @Nullable Vec3 findSegmentIntersection(AABB expanded, Vec3 startPos, Vec3 endPos) {
        if (expanded.contains(startPos)) {
            return startPos;
        }
        Optional<Vec3> clipped = expanded.clip(startPos, endPos);
        if (clipped.isPresent()) {
            return clipped.get();
        }
        if (expanded.contains(endPos)) {
            return endPos;
        }
        return null;
    }

    private static boolean hasLineOfSightToEntity(Level level, Vec3 origin, Entity target, Entity contextEntity) {
        AABB box = target.getBoundingBox();
        if (box.contains(origin)) {
            return true;
        }
        Vec3 center = box.getCenter();
        if (hasClearBlockRay(level, origin, center, contextEntity)) {
            return true;
        }
        Vec3 closest = new Vec3(
                Mth.clamp(origin.x, box.minX, box.maxX),
                Mth.clamp(origin.y, box.minY, box.maxY),
                Mth.clamp(origin.z, box.minZ, box.maxZ)
        );
        return hasClearBlockRay(level, origin, closest.lerp(center, 0.1D), contextEntity);
    }

    private static boolean hasClearBlockRay(Level level, Vec3 from, Vec3 to, Entity contextEntity) {
        if (from.distanceToSqr(to) < 1.0E-8D) {
            return true;
        }
        BlockHitResult hit = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, contextEntity));
        return hit.getType() == HitResult.Type.MISS;
    }

    private static @Nullable LivingEntity resolveLivingTarget(Entity target) {
        LivingEntity living = LibEntityUtils.effectTarget(target);
        if (living != null) {
            return living;
        }
        if (target instanceof PartEntity<?> partEntity && partEntity.getParent() instanceof LivingEntity parent) {
            return parent;
        }
        return target instanceof LivingEntity direct ? direct : null;
    }

    void save(CompoundTag compound) {
        compound.putInt("GemStaffType", this.staffGemOrdinal);
        compound.putLong("GemCastSeq", this.castSeq);
        compound.putLong("GemSeed", this.seed);
        compound.putDouble("GemDamageMult", this.damageMultiplier);
        compound.putFloat("GemBoltDamage", this.boltDamage);
        compound.putFloat("GemExplosionDamage", this.explosionDamage);
        compound.putFloat("GemKnockback", this.knockback);
        compound.putInt("GemArmorPen", this.armorPenetration);
        compound.putInt("GemPierceRemaining", this.pierceRemaining);
        compound.putInt("GemSubstepAge", this.substepAge);
        compound.putInt("GemMaxLifetime", this.maxLifetimeSubsteps);
        compound.putFloat("GemWavePhase", this.wavePhase);
        compound.putDouble("GemWaveAxisX", this.waveAxis.x);
        compound.putDouble("GemWaveAxisY", this.waveAxis.y);
        compound.putDouble("GemWaveAxisZ", this.waveAxis.z);
        compound.putDouble("GemVelX", this.substepVelocity.x);
        compound.putDouble("GemVelY", this.substepVelocity.y);
        compound.putDouble("GemVelZ", this.substepVelocity.z);
        compound.putFloat("GemJadeScale", this.jadeScale);
        compound.putBoolean("GemJadeStalled", this.jadeStalled);
        compound.putInt("GemHomingTarget", this.homingTargetId);

        ListTag historyList = new ListTag();
        for (Vec3 pos : this.historyPositions) {
            CompoundTag posTag = new CompoundTag();
            posTag.putDouble("X", pos.x);
            posTag.putDouble("Y", pos.y);
            posTag.putDouble("Z", pos.z);
            historyList.add(posTag);
        }
        compound.put("GemHistory", historyList);

        ListTag immunityList = new ListTag();
        for (Map.Entry<UUID, Integer> entry : this.localImmunity.entrySet()) {
            CompoundTag entryTag = new CompoundTag();
            entryTag.putUUID("Id", entry.getKey());
            entryTag.putInt("Rem", entry.getValue());
            immunityList.add(entryTag);
        }
        compound.put("GemLocalImmunity", immunityList);
    }

    static GemProjectileSimulation load(CompoundTag compound, int flags) {
        Vec3 axis = new Vec3(
                compound.getDouble("GemWaveAxisX"),
                compound.getDouble("GemWaveAxisY"),
                compound.getDouble("GemWaveAxisZ")
        );
        if (axis.lengthSqr() <= 1.0E-8D) {
            axis = new Vec3(1.0D, 0.0D, 0.0D);
        } else {
            axis = axis.normalize();
        }
        Vec3 velocity = new Vec3(
                compound.getDouble("GemVelX"),
                compound.getDouble("GemVelY"),
                compound.getDouble("GemVelZ")
        );

        Deque<Vec3> history = new ArrayDeque<>(5);
        ListTag historyList = compound.getList("GemHistory", Tag.TAG_COMPOUND);
        for (int i = 0; i < historyList.size() && history.size() < 5; i++) {
            CompoundTag posTag = historyList.getCompound(i);
            history.addLast(new Vec3(posTag.getDouble("X"), posTag.getDouble("Y"), posTag.getDouble("Z")));
        }

        Map<UUID, Integer> immunity = new HashMap<>();
        ListTag immunityList = compound.getList("GemLocalImmunity", Tag.TAG_COMPOUND);
        for (int i = 0; i < immunityList.size(); i++) {
            CompoundTag entryTag = immunityList.getCompound(i);
            int rem = entryTag.getInt("Rem");
            if (rem > 0 && entryTag.hasUUID("Id")) {
                immunity.put(entryTag.getUUID("Id"), rem);
            }
        }

        return new GemProjectileSimulation(
                flags,
                compound.contains("GemStaffType") ? compound.getInt("GemStaffType") : -1,
                compound.getLong("GemCastSeq"),
                compound.getLong("GemSeed"),
                compound.contains("GemDamageMult") ? compound.getDouble("GemDamageMult") : 1.0D,
                compound.getFloat("GemBoltDamage"),
                compound.getFloat("GemExplosionDamage"),
                compound.getFloat("GemKnockback"),
                compound.getInt("GemArmorPen"),
                compound.getInt("GemPierceRemaining"),
                compound.getInt("GemSubstepAge"),
                compound.contains("GemMaxLifetime") ? compound.getInt("GemMaxLifetime") : 300,
                compound.getFloat("GemWavePhase"),
                velocity,
                axis,
                compound.contains("GemJadeScale") ? compound.getFloat("GemJadeScale") : 1.0F,
                compound.getBoolean("GemJadeStalled"),
                compound.contains("GemHomingTarget") ? compound.getInt("GemHomingTarget") : -1,
                history,
                immunity
        );
    }

    private record HitCandidate(Entity target, UUID dedupeId, Vec3 hitPos, double distanceSqr, int priority) {}
}
