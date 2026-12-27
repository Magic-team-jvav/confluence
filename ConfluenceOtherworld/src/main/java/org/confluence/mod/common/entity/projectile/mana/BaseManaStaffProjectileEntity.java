package org.confluence.mod.common.entity.projectile.mana;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.Lifecycle;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.confluence.lib.color.FloatRGB;
import org.confluence.lib.util.LibEntityUtils;
import org.confluence.lib.util.LibEntityUtils.TargetPolicy;
import org.confluence.lib.util.LibEntityUtils.WeaponTargeting;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.entity.projectile.mana.GemStaffRules.GemAbility;
import org.confluence.mod.common.entity.projectile.mana.GemStaffRules.GemCastSnapshot;
import org.confluence.mod.common.init.entity.ModEntities;
import org.confluence.mod.common.item.mana.GemStaffCastHandler;
import org.jetbrains.annotations.Nullable;
import org.mesdag.particlestorm.data.molang.MolangExp;
import org.mesdag.particlestorm.particle.MolangParticleEngine;
import org.mesdag.particlestorm.particle.ParticleEmitter;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public class BaseManaStaffProjectileEntity extends AbstractManaProjectile {
    protected static final EntityDataAccessor<Integer> DATA_VARIANT_ID = SynchedEntityData.defineId(BaseManaStaffProjectileEntity.class, EntityDataSerializers.INT);
    protected static final EntityDataAccessor<Integer> DATA_GEM_FLAGS = SynchedEntityData.defineId(BaseManaStaffProjectileEntity.class, EntityDataSerializers.INT);
    protected static final EntityDataAccessor<Float> DATA_JADE_SCALE = SynchedEntityData.defineId(BaseManaStaffProjectileEntity.class, EntityDataSerializers.FLOAT);
    protected static final EntityDataAccessor<Integer> DATA_HOMING_TARGET_ID = SynchedEntityData.defineId(BaseManaStaffProjectileEntity.class, EntityDataSerializers.INT);
    private static final ResourceLocation RUBY_ARMOR_PEN_ID = Confluence.asResource("gem_staff_ruby_armor_penetration");
    private static final WeaponTargeting TARGETING = new WeaponTargeting(TargetPolicy.ENEMY_FACTION);

    private boolean gemConfigured;
    private boolean gemKilled;
    private int gemCastSequence;
    private long gemSeed;
    private double gemMultiplier = 1.0;
    private float gemShotDamage;
    private float gemExplosionDamage;
    private float gemShotKnockback;
    private int gemArmorPen;
    private int gemPierceRemaining = 1;
    private int gemSimStep;
    private int gemMaxLifetimeSteps = 300;
    private double gemWavePhase;
    private Vec3 gemWaveAxis = new Vec3(1.0, 0.0, 0.0);
    private Vec3 stepVelocity = Vec3.ZERO;
    private final List<Vec3> historyPositions = new ArrayList<>(5);
    private final Map<UUID, Integer> localHitCooldowns = new HashMap<>();

    private record SweptCandidate(Entity entity, double t) {}

    public BaseManaStaffProjectileEntity(EntityType<? extends BaseManaStaffProjectileEntity> entityType, Level level) {
        super(entityType, level);
    }

    public BaseManaStaffProjectileEntity(LivingEntity living, Variant variant) {
        this(ModEntities.BASE_MANA_STAFF.get(), living, living.level(), variant);
    }

    public BaseManaStaffProjectileEntity(EntityType<? extends BaseManaStaffProjectileEntity> entityType, LivingEntity living, Level level, Variant variant) {
        super(entityType, level);
        setOwner(living);
        setNoGravity(variant.gravity <= 0.0);
        setVariant(variant);
        GemAbility staffGem = GemAbility.fromVariant(variant);
        if (staffGem != null) {
            setGemFlags(staffGem.bit);
        }
        setPos(living.getX(), living.getEyeY() - 0.1, living.getZ());
    }

    /// 创建 6171 宝石法杖例外射弹模板
    public static BaseManaStaffProjectileEntity createBejeweled(LivingEntity living) {
        BaseManaStaffProjectileEntity projectile = new BaseManaStaffProjectileEntity(living, Variant.DIAMOND);
        projectile.setGemFlags(GemStaffRules.ALL_GEMS_BASE_FLAGS);
        return projectile;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder
                .define(DATA_VARIANT_ID, 0)
                .define(DATA_GEM_FLAGS, 0)
                .define(DATA_JADE_SCALE, 1.0F)
                .define(DATA_HOMING_TARGET_ID, -1));
    }

    public void setVariant(Variant pVariant) {
        entityData.set(DATA_VARIANT_ID, pVariant.id);
    }

    public Variant getVariant() {
        return Variant.byId(entityData.get(DATA_VARIANT_ID));
    }

    public void setGemFlags(int flags) {
        entityData.set(DATA_GEM_FLAGS, flags);
    }

    public int getGemFlags() {
        return entityData.get(DATA_GEM_FLAGS);
    }

    public boolean isGemProjectile() {
        return GemStaffRules.isGemFlags(getGemFlags());
    }

    public boolean isAllGems() {
        return GemStaffRules.isAllGems(getGemFlags());
    }

    public boolean isSameColor() {
        return GemStaffRules.isSameColor(getGemFlags());
    }

    public float getJadeScale() {
        return entityData.get(DATA_JADE_SCALE);
    }

    public int getHomingTargetId() {
        return entityData.get(DATA_HOMING_TARGET_ID);
    }

    public int getGemCastSequence() {
        return gemCastSequence;
    }

    public long getGemSeed() {
        return gemSeed;
    }

    public double getGemMultiplier() {
        return gemMultiplier;
    }

    public float getGemShotDamage() {
        return gemShotDamage;
    }

    public float getGemExplosionDamage() {
        return gemExplosionDamage;
    }

    public int getGemArmorPenetration() {
        return gemArmorPen;
    }

    public int getGemPierceRemaining() {
        return gemPierceRemaining;
    }

    public int getGemSimStep() {
        return gemSimStep;
    }

    public int getGemMaxLifetimeSteps() {
        return gemMaxLifetimeSteps;
    }

    public Vec3 getStepVelocity() {
        return stepVelocity;
    }

    /// 写入服务端施法快照，确保后续换装不改变已发射弹体
    public void configureGemShot(
            GemCastSnapshot snapshot,
            Variant visualVariant,
            Vec3 spawnPos,
            Vec3 direction,
            double speedScale,
            Vec3 waveAxis,
            double wavePhase,
            long projectileSeed
    ) {
        setVariant(visualVariant);
        setGemFlags(snapshot.flags());
        setNoGravity(true);
        setPos(spawnPos);
        this.gemCastSequence = snapshot.castSequence();
        this.gemSeed = projectileSeed;
        this.gemMultiplier = snapshot.damageMultiplier();
        this.gemShotDamage = snapshot.shotDamage();
        this.gemExplosionDamage = snapshot.explosionDamage();
        this.gemShotKnockback = snapshot.shotKnockback();
        this.gemArmorPen = snapshot.armorPenetration();
        this.gemPierceRemaining = snapshot.pierceBudget();
        this.gemMaxLifetimeSteps = snapshot.maxLifetimeSteps();
        this.gemSimStep = 0;
        this.gemWavePhase = wavePhase;
        this.gemWaveAxis = waveAxis;
        this.gemKilled = false;
        this.gemConfigured = true;
        entityData.set(DATA_JADE_SCALE, 1.0F);
        entityData.set(DATA_HOMING_TARGET_ID, -1);

        double stepSpeed = snapshot.initialSpeedBlocksPerStep() * speedScale;
        this.stepVelocity = direction.normalize().scale(stepSpeed);
        setDamage(snapshot.shotDamage());
        setDefaultVelocity((float) (stepSpeed * 3.0));
        setDeltaMovement(stepVelocity.scale(3.0));
        updateRotationFromVelocity(stepVelocity);
        this.hasImpulse = true;

        this.localHitCooldowns.clear();
        this.historyPositions.clear();
        if (GemStaffRules.hasFlag(snapshot.flags(), GemAbility.JADE)) {
            this.historyPositions.add(spawnPos);
        }
    }

    @Override
    protected void doHitCheck() {
        if (!isGemProjectile()) {
            super.doHitCheck();
        }
    }

    @Override
    public void baseTick() {
        super.baseTick();

        if (isGemProjectile()) {
            if (level().isClientSide) {
                doSimpleMove();
                attachClientEmitter();
            } else {
                if (getOwner() instanceof ServerPlayer serverPlayer) {
                    GemStaffCastHandler.tickPlayer(serverPlayer);
                }
                ensureGemInitialized();
                Vec3 tickStartPos = position();
                Vec3 tickStartVel = stepVelocity;
                for (int step = 0; step < 3 && !gemKilled && !isRemoved(); step++) {
                    simulateGemSubstep();
                }
                if (!gemKilled && !isRemoved()) {
                    Vec3 tickDelta = position().subtract(tickStartPos);
                    setDeltaMovement(tickDelta);
                    updateRotationFromVelocity(stepVelocity.lengthSqr() > 1.0E-10 ? stepVelocity : tickDelta);
                    if (stepVelocity.distanceToSqr(tickStartVel) > 1.0E-8 || GemStaffRules.hasFlag(getGemFlags(), GemAbility.SAPPHIRE)) {
                        this.hasImpulse = true;
                    }
                }
            }
        } else {
            Vec3 vec3 = doSimpleMove();
            if (!isNoGravity()) {
                setDeltaMovement(vec3.x, vec3.y - getGravity(), vec3.z);
            }
            attachClientEmitter();
            doAgeCheck(200);
        }
    }

    private void attachClientEmitter() {
        if (level().isClientSide && (emitter == null || emitter.isRemoved())) {
            Variant variant = getVariant();
            ResourceLocation particleId;
            MolangExp expression = MolangExp.EMPTY;
            if (variant == Variant.FROST) {
                particleId = Confluence.asResource("frost_projectile");
            } else if (variant == Variant.SPARK) {
                particleId = Confluence.asResource("spark_projectile");
            } else if (variant == Variant.THUNDER_ZAPPER) {
                particleId = Confluence.asResource("thunder_zapper");
            } else {
                particleId = Confluence.asResource("base_mana_staff_projectile");
                expression = new MolangExp(Map.of(
                        "variable.red", Float.toString(variant.color.red()),
                        "variable.green", Float.toString(variant.color.green()),
                        "variable.blue", Float.toString(variant.color.blue())
                ));
            }
            this.emitter = new ParticleEmitter(level(), position(), particleId, expression);
            emitter.attachEntity(this);
            MolangParticleEngine.INSTANCE.addEmitter(emitter);
        }
    }

    private void ensureGemInitialized() {
        if (!gemConfigured) {
            int flags = getGemFlags();
            boolean allGems = GemStaffRules.isAllGems(flags);
            boolean sameColor = GemStaffRules.isSameColor(flags);
            GemStaffRules.SourceStaffStats sourceStats = GemStaffRules.resolveSourceStats(GemAbility.fromVariant(getVariant()), allGems);
            this.gemMultiplier = GemStaffRules.computeDamageMultiplier(flags);
            float baseMcDamage = Math.max(0.0F, getCalculatedDamage());
            if (baseMcDamage > 0.0F && sourceStats != null && sourceStats.baseDamage() > 0) {
                double mcPerSourceUnit = (double) baseMcDamage / (double) sourceStats.baseDamage();
                float sourceShotDamage = GemStaffRules.computeShotDamage(sourceStats.baseDamage(), gemMultiplier, sameColor);
                float sourceExplosionDamage = GemStaffRules.computeExplosionDamage(sourceShotDamage, gemMultiplier);
                this.gemShotDamage = (float) (sourceShotDamage * mcPerSourceUnit);
                this.gemExplosionDamage = (float) (sourceExplosionDamage * mcPerSourceUnit);
            } else {
                this.gemShotDamage = (float) (baseMcDamage * gemMultiplier);
                this.gemExplosionDamage = computeFallbackExplosionDamage(flags, this.gemShotDamage, gemMultiplier);
            }
            this.gemShotKnockback = computeFallbackKnockback(flags, sourceStats);
            this.gemArmorPen = GemStaffRules.computeArmorPenetration(flags);
            this.gemPierceRemaining = GemStaffRules.computePierceBudget(flags);
            this.gemMaxLifetimeSteps = GemStaffRules.computeMaxLifetimeSteps(flags);
            this.stepVelocity = getDeltaMovement().scale(1.0 / 3.0);
            this.gemWaveAxis = GemStaffRules.AimBasis.fromLook(stepVelocity, getYRot()).right();
            this.gemConfigured = true;
            if (GemStaffRules.hasFlag(flags, GemAbility.JADE) && historyPositions.isEmpty()) {
                historyPositions.add(position());
            }
        }
    }

    private float computeFallbackExplosionDamage(int flags, float shotDamage, double multiplier) {
        if (shotDamage <= 0.0F || multiplier <= 0.0) {
            return 0.0F;
        }
        GemStaffRules.SourceStaffStats sourceStats = GemStaffRules.resolveSourceStats(
                GemAbility.fromVariant(getVariant()),
                GemStaffRules.isAllGems(flags)
        );
        if (sourceStats != null && sourceStats.baseDamage() > 0) {
            float sourceShotDamage = GemStaffRules.computeShotDamage(sourceStats.baseDamage(), multiplier, GemStaffRules.isSameColor(flags));
            if (sourceShotDamage > 0.0F) {
                float sourceExplosionDamage = GemStaffRules.computeExplosionDamage(sourceShotDamage, multiplier);
                return (float) ((double) shotDamage * ((double) sourceExplosionDamage / (double) sourceShotDamage));
            }
        }
        return (float) ((double) shotDamage * 0.35 / multiplier);
    }

    private float computeFallbackKnockback(int flags, @Nullable GemStaffRules.SourceStaffStats sourceStats) {
        float baseRawKb = sourceStats != null ? sourceStats.knockback() : getVariant().knockBack * 8.0F;
        return GemStaffRules.computeRawKnockback(baseRawKb, GemStaffRules.isSameColor(flags)) / 8.0F;
    }

    /// 单次 60Hz 逻辑子步：追踪、双波、扫掠体素与实体视线命中、弹跳与滞留
    private void simulateGemSubstep() {
        decrementLocalHitCooldowns();
        int flags = getGemFlags();
        Vec3 currentPos = position();

        if (GemStaffRules.hasFlag(flags, GemAbility.AMETHYST)) {
            applyAmethystHoming(currentPos, flags);
        }

        Vec3 waveDelta = Vec3.ZERO;
        if (GemStaffRules.hasFlag(flags, GemAbility.SAPPHIRE) && stepVelocity.length() * 32.0 > 0.1) {
            updateWaveAxis(stepVelocity);
            double prevSin = Math.sin(gemWavePhase + (Math.PI * 2.0 * gemSimStep) / 20.0);
            double nextSin = Math.sin(gemWavePhase + (Math.PI * 2.0 * (gemSimStep + 1)) / 20.0);
            waveDelta = gemWaveAxis.scale((nextSin - prevSin) * (6.0 / 32.0));
        }

        double remainingFraction = 1.0;
        for (int sub = 0; sub < 3 && remainingFraction > 1.0E-4 && !gemKilled && !isRemoved(); sub++) {
            Vec3 segmentMove = stepVelocity.scale(remainingFraction).add(sub == 0 ? waveDelta : Vec3.ZERO);
            Vec3 segmentEnd = currentPos.add(segmentMove);
            BlockHitResult blockHit = segmentMove.lengthSqr() > 1.0E-12
                    ? level().clip(new ClipContext(currentPos, segmentEnd, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this))
                    : null;
            boolean hitBlock = blockHit != null && blockHit.getType() == HitResult.Type.BLOCK;
            Vec3 actualEnd = hitBlock ? pullBackFromBlock(blockHit) : segmentEnd;

            processSweptEntityHits(currentPos, actualEnd, flags);
            if (!gemKilled && !isRemoved() && GemStaffRules.hasFlag(flags, GemAbility.JADE)) {
                processHistoricalEntityHits(flags);
            }

            if (!gemKilled && !isRemoved()) {
                if (hitBlock) {
                    double totalDist = segmentMove.length();
                    double hitDist = currentPos.distanceTo(blockHit.getLocation());
                    double consumed = totalDist > 1.0E-6 ? Mth.clamp(hitDist / totalDist, 0.0, 1.0) : 1.0;
                    currentPos = actualEnd;
                    setPos(currentPos);

                    if (GemStaffRules.hasFlag(flags, GemAbility.AMBER)) {
                        gemPierceRemaining--;
                        if (gemPierceRemaining <= 0) {
                            killGemProjectile(currentPos);
                        } else {
                            applyAmberBounce(currentPos, blockHit.getDirection(), flags);
                            this.hasImpulse = true;
                            remainingFraction *= (1.0 - consumed);
                        }
                    } else if (GemStaffRules.hasFlag(flags, GemAbility.JADE)) {
                        stepVelocity = Vec3.ZERO;
                        remainingFraction = 0.0;
                    } else {
                        killGemProjectile(currentPos);
                    }
                } else {
                    currentPos = actualEnd;
                    setPos(currentPos);
                    remainingFraction = 0.0;
                }
            }
        }

        if (!gemKilled && !isRemoved()) {
            if (GemStaffRules.hasFlag(flags, GemAbility.JADE)) {
                double speedPx = stepVelocity.length() * 32.0;
                if (speedPx > 0.1) {
                    stepVelocity = stepVelocity.scale(0.97);
                } else {
                    float nextScale = getJadeScale() - 0.005F;
                    entityData.set(DATA_JADE_SCALE, nextScale);
                    if (nextScale < 0.1F) {
                        killGemProjectile(currentPos);
                    }
                }
                if (!gemKilled && !isRemoved()) {
                    recordHistoryPosition(currentPos);
                }
            }
            if (!gemKilled && !isRemoved()) {
                gemSimStep++;
                if (gemSimStep >= gemMaxLifetimeSteps) {
                    killGemProjectile(currentPos);
                }
            }
        }
    }

    private void decrementLocalHitCooldowns() {
        if (!localHitCooldowns.isEmpty()) {
            Iterator<Map.Entry<UUID, Integer>> iterator = localHitCooldowns.entrySet().iterator();
            while (iterator.hasNext()) {
                Map.Entry<UUID, Integer> entry = iterator.next();
                int next = entry.getValue() - 1;
                if (next <= 0) {
                    iterator.remove();
                } else {
                    entry.setValue(next);
                }
            }
        }
    }

    private void applyAmethystHoming(Vec3 pos, int flags) {
        double searchRadius = GemStaffRules.computeHomingSearchRadiusBlocks(flags);
        Entity target = findNearestHomingTarget(pos, searchRadius);
        syncHomingTargetId(target != null ? target.getId() : -1);
        if (target != null) {
            double currentSpeed = stepVelocity.length();
            if (currentSpeed * 32.0 > 0.1) {
                Vec3 toTarget = target.getBoundingBox().getCenter().subtract(pos);
                double dist = toTarget.length();
                if (dist > 1.0E-5) {
                    Vec3 desiredDir = toTarget.scale(1.0 / dist);
                    boolean hasJade = GemStaffRules.hasFlag(flags, GemAbility.JADE);
                    double targetSpeed = (hasJade ? 16.0 : 8.0) / 32.0;
                    double jadeAttenuation = hasJade && currentSpeed > targetSpeed
                            ? (targetSpeed / currentSpeed) * (targetSpeed / currentSpeed)
                            : 1.0;
                    double nearFactor = Mth.clamp(1.0 - dist / 4.0, 0.0, 1.0);
                    double blend = (0.065 + 0.115 * nearFactor) * jadeAttenuation;
                    double desiredSpeed = Math.max(currentSpeed, targetSpeed);
                    Vec3 desiredVel = desiredDir.scale(desiredSpeed);
                    Vec3 blended = stepVelocity.scale(1.0 - blend).add(desiredVel.scale(blend));
                    double blendedLen = blended.length();
                    if (blendedLen > 1.0E-6) {
                        double targetMag = Mth.lerp(blend, currentSpeed, desiredSpeed);
                        stepVelocity = blended.scale(targetMag / blendedLen);
                    }
                }
            }
        }
    }

    private @Nullable Entity findNearestHomingTarget(Vec3 origin, double radius) {
        AABB searchBox = AABB.ofSize(origin, radius * 2.0, radius * 2.0, radius * 2.0);
        return LibEntityUtils.nearest(
                TARGETING.hitTargets(level(), this, getOwner(), searchBox, target -> {
                    LivingEntity living = LibEntityUtils.effectTarget(target);
                    return living != null && living.isAlive() && !living.isSpectator()
                            && !(living instanceof ArmorStand)
                            && !localHitCooldowns.containsKey(LibEntityUtils.dedupeIdentity(target).getUUID())
                            && hasLineOfSight(origin, target);
                }),
                target -> true,
                Comparator.comparingDouble(target -> target.getBoundingBox().getCenter().distanceToSqr(origin))
        );
    }

    private void syncHomingTargetId(int targetId) {
        if (entityData.get(DATA_HOMING_TARGET_ID) != targetId) {
            entityData.set(DATA_HOMING_TARGET_ID, targetId);
        }
    }

    private void updateWaveAxis(Vec3 velocity) {
        double lenSqr = velocity.lengthSqr();
        if (lenSqr > 1.0E-10) {
            Vec3 dir = velocity.scale(1.0 / Math.sqrt(lenSqr));
            Vec3 projected = gemWaveAxis.subtract(dir.scale(gemWaveAxis.dot(dir)));
            if (projected.lengthSqr() > 1.0E-6) {
                gemWaveAxis = projected.normalize();
            } else {
                Vec3 fallback = Math.abs(dir.y) < 0.9 ? new Vec3(0.0, 1.0, 0.0) : new Vec3(1.0, 0.0, 0.0);
                gemWaveAxis = dir.cross(fallback).normalize();
            }
        }
    }

    private Vec3 pullBackFromBlock(BlockHitResult blockHit) {
        Direction face = blockHit.getDirection();
        return blockHit.getLocation().add(face.getStepX() * 0.02, face.getStepY() * 0.02, face.getStepZ() * 0.02);
    }

    private void applyAmberBounce(Vec3 bouncePos, Direction face, int flags) {
        double preBounceSpeed = stepVelocity.length();
        Direction.Axis axis = face.getAxis();
        double vx = axis == Direction.Axis.X ? -stepVelocity.x : stepVelocity.x;
        double vy = axis == Direction.Axis.Y ? -stepVelocity.y : stepVelocity.y;
        double vz = axis == Direction.Axis.Z ? -stepVelocity.z : stepVelocity.z;
        stepVelocity = new Vec3(vx, vy, vz).scale(0.8);

        if (GemStaffRules.hasFlag(flags, GemAbility.AMETHYST)) {
            Entity bounceTarget = findNearestHomingTarget(bouncePos, 2400.0 / 32.0);
            syncHomingTargetId(bounceTarget != null ? bounceTarget.getId() : -1);
            if (bounceTarget != null && preBounceSpeed > 1.0E-6) {
                Vec3 toTarget = bounceTarget.getBoundingBox().getCenter().subtract(bouncePos);
                if (toTarget.lengthSqr() > 1.0E-8) {
                    stepVelocity = toTarget.normalize().scale(preBounceSpeed * 0.8);
                }
            }
        }
    }

    private void processSweptEntityHits(Vec3 segStart, Vec3 segEnd, int flags) {
        double halfExtent = GemStaffRules.computeHitboxHalfExtentBlocks(flags);
        AABB searchBox = new AABB(segStart, segEnd).inflate(halfExtent);
        List<Entity> candidates = level().getEntities(this, searchBox, this::canHitGemEntity);
        if (!candidates.isEmpty()) {
            double segLen = segStart.distanceTo(segEnd);
            List<SweptCandidate> hits = new ArrayList<>(candidates.size());
            for (Entity candidate : candidates) {
                AABB expanded = candidate.getBoundingBox().inflate(halfExtent);
                double t = -1.0;
                if (expanded.contains(segStart)) {
                    t = 0.0;
                } else if (segLen > 1.0E-7) {
                    Optional<Vec3> clip = expanded.clip(segStart, segEnd);
                    if (clip.isPresent()) {
                        t = clip.get().distanceTo(segStart) / segLen;
                    }
                }
                if (t >= 0.0) {
                    hits.add(new SweptCandidate(candidate, t));
                }
            }
            hits.sort(Comparator.comparingDouble(SweptCandidate::t));
            for (SweptCandidate hit : hits) {
                if (!gemKilled && !isRemoved() && canHitGemEntity(hit.entity())) {
                    Vec3 hitPoint = segStart.lerp(segEnd, hit.t());
                    if (hasLineOfSight(hitPoint, hit.entity())) {
                        applyDirectGemHit(hit.entity(), hitPoint);
                    }
                }
            }
        }
    }

    private void processHistoricalEntityHits(int flags) {
        double side = GemStaffRules.computeHitboxHalfExtentBlocks(flags) * 2.0;
        for (int i = historyPositions.size() - 1; i >= 0 && !gemKilled && !isRemoved(); i--) {
            Vec3 histPos = historyPositions.get(i);
            AABB histBox = AABB.ofSize(histPos, side, side, side);
            List<Entity> candidates = level().getEntities(this, histBox, this::canHitGemEntity);
            if (!candidates.isEmpty()) {
                candidates.sort(Comparator.comparingDouble(e -> e.getBoundingBox().getCenter().distanceToSqr(histPos)));
                for (Entity candidate : candidates) {
                    if (!gemKilled && !isRemoved() && canHitGemEntity(candidate) && hasLineOfSight(histPos, candidate)) {
                        applyDirectGemHit(candidate, histPos);
                    }
                }
            }
        }
    }

    private void applyDirectGemHit(Entity target, Vec3 hitPoint) {
        if (applyGemHurt(target, gemShotDamage, 0.5F, 0.2)) {
            localHitCooldowns.put(LibEntityUtils.dedupeIdentity(target).getUUID(), 60);
            gemPierceRemaining--;
            if (gemPierceRemaining <= 0) {
                setPos(hitPoint);
                killGemProjectile(hitPoint);
            }
        }
    }

    private void killGemProjectile(Vec3 deathPos) {
        if (!gemKilled) {
            this.gemKilled = true;
            setPos(deathPos);
            if (GemStaffRules.hasFlag(getGemFlags(), GemAbility.TOPAZ)) {
                triggerTopazExplosion(deathPos);
            }
            discard();
        }
    }

    /// 黄玉终结爆裂：160px(5格)轴对齐立方体，排除本帧刚直接命中的目标
    private void triggerTopazExplosion(Vec3 deathPos) {
        AABB explosionBox = AABB.ofSize(deathPos, 5.0, 5.0, 5.0);
        Set<UUID> explodedTargets = new HashSet<>();
        for (Entity candidate : level().getEntities(this, explosionBox, this::canHarmGemTarget)) {
            UUID dedupeId = LibEntityUtils.dedupeIdentity(candidate).getUUID();
            if (localHitCooldowns.getOrDefault(dedupeId, 0) < 60 && explodedTargets.add(dedupeId)) {
                applyGemHurt(candidate, gemExplosionDamage, 0.5F * 0.35F, 0.2 * 0.35);
            }
        }
        if (level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.EXPLOSION, deathPos.x, deathPos.y, deathPos.z, 1, 0.0, 0.0, 0.0, 0.0);
            serverLevel.playSound(null, deathPos.x, deathPos.y, deathPos.z, SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.PLAYERS, 0.7F, 1.2F);
        }
    }

    /// 宝石射弹独立伤害结算：允许独立弹体不受原版受击无敌帧取消，并施加红玉穿甲
    private boolean applyGemHurt(Entity target, float rawDamage, float knockbackStrength, double knockbackMotionY) {
        float damage = rawDamage * (1.0F + getAttackBonus());
        LivingEntity livingTarget = LibEntityUtils.effectTarget(target);
        int previousInvulnerableTime = 0;
        AttributeInstance armorAttr = null;
        AttributeModifier penModifier = null;

        if (livingTarget != null) {
            previousInvulnerableTime = livingTarget.invulnerableTime;
            livingTarget.invulnerableTime = 0;
            if (gemArmorPen > 0) {
                armorAttr = livingTarget.getAttribute(Attributes.ARMOR);
                if (armorAttr != null) {
                    double effectivePen = Math.min(Math.max(0.0, armorAttr.getValue()), gemArmorPen);
                    if (effectivePen > 0.0) {
                        armorAttr.removeModifier(RUBY_ARMOR_PEN_ID);
                        penModifier = new AttributeModifier(RUBY_ARMOR_PEN_ID, -effectivePen, AttributeModifier.Operation.ADD_VALUE);
                        armorAttr.addTransientModifier(penModifier);
                    }
                }
            }
        }

        boolean hurt;
        try {
            hurt = target.hurt(getDamageSource(), damage);
        } finally {
            if (armorAttr != null && penModifier != null) {
                armorAttr.removeModifier(penModifier);
            }
        }

        if (hurt) {
            float attackKnockback = getBaseKnockBack() * (1.0F + getKnockbackBonus());
            if ((attackKnockback > 0.0F && knockbackStrength > 0.0F) || knockbackMotionY > 0.0) {
                LibEntityUtils.knockBackA2B(this, LibEntityUtils.encounterOwner(target), attackKnockback * knockbackStrength, knockbackMotionY);
            }
            afterHurtTarget(target);
        } else if (livingTarget != null) {
            livingTarget.invulnerableTime = previousInvulnerableTime;
        }
        return hurt;
    }

    private boolean canHarmGemTarget(Entity target) {
        if (!super.canHitEntity(target)) {
            return false;
        }
        Entity owner = getOwner();
        Entity resolved = LibEntityUtils.encounterOwner(target);
        if (owner != null) {
            if (target == owner || resolved == owner || owner.isAlliedTo(target) || owner.isAlliedTo(resolved)) {
                return false;
            }
            if (owner instanceof Player ownerPlayer && resolved instanceof Player targetPlayer && !ownerPlayer.canHarmPlayer(targetPlayer)) {
                return false;
            }
        }
        return true;
    }

    private boolean canHitGemEntity(Entity target) {
        return canHarmGemTarget(target) && !localHitCooldowns.containsKey(LibEntityUtils.dedupeIdentity(target).getUUID());
    }

    private boolean hasLineOfSight(Vec3 from, Entity target) {
        AABB box = target.getBoundingBox();
        Vec3 center = box.getCenter();
        if (level().clip(new ClipContext(from, center, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS) {
            return true;
        }
        double cx = Mth.clamp(from.x, box.minX, box.maxX);
        double cy = Mth.clamp(from.y, box.minY, box.maxY);
        double cz = Mth.clamp(from.z, box.minZ, box.maxZ);
        Vec3 sample = new Vec3(cx, cy, cz).lerp(center, 0.15);
        return level().clip(new ClipContext(from, sample, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
    }

    private void recordHistoryPosition(Vec3 pos) {
        if (historyPositions.size() >= 5) {
            historyPositions.remove(0);
        }
        historyPositions.add(pos);
    }

    private void updateRotationFromVelocity(Vec3 vel) {
        if (vel.lengthSqr() > 1.0E-10) {
            setYRot((float) (Mth.atan2(vel.x, vel.z) * Mth.RAD_TO_DEG));
            setXRot((float) (Mth.atan2(vel.y, vel.horizontalDistance()) * Mth.RAD_TO_DEG));
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        if (!level().isClientSide && !isGemProjectile()) {
            discardInTicks(1);
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        if (!isGemProjectile()) {
            Entity entity = result.getEntity();
            if (doPenetrateCheck(entity)) {
                doHurtAndKnockback(entity, 0.5, 0.2);
                doDiscardInMaxPenetrate(2);
            }
        }
    }

    @Override
    protected boolean doHurtAndKnockback(Entity target, double knockbackStrength, double knockbackMotionY) {
        float damage = getCalculatedDamage() * (1.0F + getAttackBonus());
        if (target.hurt(getDamageSource(), damage)) {
            float attackKnockback = getBaseKnockBack() * (1.0F + getKnockbackBonus());
            if ((attackKnockback > 0.0F && knockbackStrength > 0) || knockbackMotionY > 0) {
                LibEntityUtils.knockBackA2B(this, LibEntityUtils.encounterOwner(target), attackKnockback * knockbackStrength, knockbackMotionY);
            }
            afterHurtTarget(target);
            return true;
        }
        return false;
    }

    protected void afterHurtTarget(Entity target) {}

    protected float getAttackBonus() {
        return 0.0F;
    }

    protected float getKnockbackBonus() {
        return 0.0F;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    protected double getDefaultGravity() {
        return getVariant().gravity;
    }

    protected float getBaseKnockBack() {
        if (isGemProjectile()) {
            if (gemConfigured) {
                return gemShotKnockback;
            }
            int flags = getGemFlags();
            GemStaffRules.SourceStaffStats sourceStats = GemStaffRules.resolveSourceStats(
                    GemAbility.fromVariant(getVariant()),
                    GemStaffRules.isAllGems(flags)
            );
            return computeFallbackKnockback(flags, sourceStats);
        }
        return getVariant().knockBack;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag compound) {
        super.addAdditionalSaveData(compound);
        compound.putInt("Variant", getVariant().id);
        int flags = getGemFlags();
        if (GemStaffRules.isGemFlags(flags)) {
            compound.putInt("GemFlags", flags);
            compound.putBoolean("GemConfigured", gemConfigured);
            compound.putBoolean("GemKilled", gemKilled);
            compound.putInt("GemCastSequence", gemCastSequence);
            compound.putLong("GemSeed", gemSeed);
            compound.putDouble("GemMultiplier", gemMultiplier);
            compound.putFloat("GemShotDamage", gemShotDamage);
            compound.putFloat("GemExplosionDamage", gemExplosionDamage);
            compound.putFloat("GemShotKnockback", gemShotKnockback);
            compound.putInt("GemArmorPen", gemArmorPen);
            compound.putInt("GemPierceRemaining", gemPierceRemaining);
            compound.putInt("GemSimStep", gemSimStep);
            compound.putInt("GemMaxLifetimeSteps", gemMaxLifetimeSteps);
            compound.putFloat("GemJadeScale", getJadeScale());
            compound.putDouble("GemWavePhase", gemWavePhase);
            compound.putDouble("GemWaveAxisX", gemWaveAxis.x);
            compound.putDouble("GemWaveAxisY", gemWaveAxis.y);
            compound.putDouble("GemWaveAxisZ", gemWaveAxis.z);
            compound.putDouble("GemStepVelX", stepVelocity.x);
            compound.putDouble("GemStepVelY", stepVelocity.y);
            compound.putDouble("GemStepVelZ", stepVelocity.z);

            if (!historyPositions.isEmpty()) {
                ListTag historyTag = new ListTag();
                for (Vec3 pos : historyPositions) {
                    CompoundTag posTag = new CompoundTag();
                    posTag.putDouble("X", pos.x);
                    posTag.putDouble("Y", pos.y);
                    posTag.putDouble("Z", pos.z);
                    historyTag.add(posTag);
                }
                compound.put("GemHistory", historyTag);
            }

            if (!localHitCooldowns.isEmpty()) {
                ListTag cooldownTag = new ListTag();
                for (Map.Entry<UUID, Integer> entry : localHitCooldowns.entrySet()) {
                    CompoundTag entryTag = new CompoundTag();
                    entryTag.putUUID("Uuid", entry.getKey());
                    entryTag.putInt("Steps", entry.getValue());
                    cooldownTag.add(entryTag);
                }
                compound.put("GemLocalCooldowns", cooldownTag);
            }
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag compound) {
        super.readAdditionalSaveData(compound);
        if (compound.contains("Variant")) {
            int variantId = compound.getInt("Variant");
            if (variantId >= 0 && variantId < Variant.VALUES.size()) {
                setVariant(Variant.byId(variantId));
            }
        }
        if (compound.contains("GemFlags")) {
            int flags = compound.getInt("GemFlags");
            setGemFlags(flags);
            this.gemConfigured = compound.getBoolean("GemConfigured");
            this.gemKilled = compound.getBoolean("GemKilled");
            this.gemCastSequence = compound.getInt("GemCastSequence");
            this.gemSeed = compound.getLong("GemSeed");
            this.gemMultiplier = compound.contains("GemMultiplier") ? compound.getDouble("GemMultiplier") : 1.0;
            this.gemShotDamage = compound.getFloat("GemShotDamage");
            this.gemExplosionDamage = compound.contains("GemExplosionDamage", Tag.TAG_ANY_NUMERIC)
                    ? Math.max(0.0F, compound.getFloat("GemExplosionDamage"))
                    : computeFallbackExplosionDamage(flags, this.gemShotDamage, this.gemMultiplier);
            this.gemShotKnockback = compound.getFloat("GemShotKnockback");
            this.gemArmorPen = compound.getInt("GemArmorPen");
            this.gemPierceRemaining = compound.getInt("GemPierceRemaining");
            this.gemSimStep = compound.getInt("GemSimStep");
            this.gemMaxLifetimeSteps = compound.getInt("GemMaxLifetimeSteps");
            entityData.set(DATA_JADE_SCALE, compound.contains("GemJadeScale") ? compound.getFloat("GemJadeScale") : 1.0F);
            this.gemWavePhase = compound.getDouble("GemWavePhase");
            this.gemWaveAxis = new Vec3(
                    compound.getDouble("GemWaveAxisX"),
                    compound.getDouble("GemWaveAxisY"),
                    compound.getDouble("GemWaveAxisZ")
            );
            this.stepVelocity = new Vec3(
                    compound.getDouble("GemStepVelX"),
                    compound.getDouble("GemStepVelY"),
                    compound.getDouble("GemStepVelZ")
            );

            this.historyPositions.clear();
            if (compound.contains("GemHistory", Tag.TAG_LIST)) {
                ListTag historyTag = compound.getList("GemHistory", Tag.TAG_COMPOUND);
                for (int i = 0; i < historyTag.size(); i++) {
                    CompoundTag posTag = historyTag.getCompound(i);
                    this.historyPositions.add(new Vec3(posTag.getDouble("X"), posTag.getDouble("Y"), posTag.getDouble("Z")));
                }
            }

            this.localHitCooldowns.clear();
            if (compound.contains("GemLocalCooldowns", Tag.TAG_LIST)) {
                ListTag cooldownTag = compound.getList("GemLocalCooldowns", Tag.TAG_COMPOUND);
                for (int i = 0; i < cooldownTag.size(); i++) {
                    CompoundTag entryTag = cooldownTag.getCompound(i);
                    if (entryTag.hasUUID("Uuid")) {
                        this.localHitCooldowns.put(entryTag.getUUID("Uuid"), entryTag.getInt("Steps"));
                    }
                }
            }
        }
    }

    public record Variant(int id, String name, double gravity, float knockBack,
                          FloatRGB color) implements StringRepresentable {
        public static final List<Variant> VALUES = new ArrayList<>();

        public static final Variant AMETHYST = register("amethyst", -1.0, 3.25F, 0.91765F, 0.41961F, 1F);
        public static final Variant TOPAZ = register("topaz", -1.0, 3.5F, 1F, 0.81569F, 0F);
        public static final Variant SAPPHIRE = register("sapphire", -1.0, 4.0F, 0.30196F, 0.65098F, 1F);
        public static final Variant JADE = register("jade", -1.0, 4.25F, 0.12941F, 0.72157F, 0.45098F);
        public static final Variant RUBY = register("ruby", -1.0, 4.75F, 0.92157F, 0.38824F, 0.45882F);
        public static final Variant AMBER = register("amber", -1.0, 4.75F, 0.98824F, 0.75686F, 0.17647F);
        public static final Variant DIAMOND = register("diamond", -1.0, 5.5F, 0.60392F, 1F, 0.86667F);
        public static final Variant FROST = register("frost", 0.04, 0.0F, 0, 0, 0);
        public static final Variant SPARK = register("spark", 0.04, 0.0F, 0, 0, 0);
        public static final Variant THUNDER_ZAPPER = register("thunder_zapper", -1.0, 0.0F, 0, 0, 0);

        public static final Codec<Variant> CODEC = StringRepresentable.fromValues(() -> VALUES.toArray(new Variant[0])).mapResult(new Codec.ResultFunction<>() {
            @Override
            public <T> DataResult<Pair<Variant, T>> apply(DynamicOps<T> ops, T input, DataResult<Pair<Variant, T>> a) {
                if (a.isError()) {
                    return DataResult.success(new Pair<>(JADE, input), Lifecycle.stable());
                }
                return a;
            }

            @Override
            public <T> DataResult<T> coApply(DynamicOps<T> ops, Variant input, DataResult<T> t) {
                return t;
            }
        });

        /// @param rawKnockBack 换算前的击退
        private static Variant register(String name, double gravity, float rawKnockBack, float red, float green, float blue) {
            Variant variant = new Variant(VALUES.size(), name, gravity, rawKnockBack / 8.0F, new FloatRGB(red, green, blue));
            VALUES.add(variant);
            return variant;
        }

        public static Variant byId(int id) {
            return VALUES.get(id);
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }
}
