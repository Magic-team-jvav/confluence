package org.confluence.mod.common.entity.projectile.mana;

import com.mojang.serialization.Codec;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.confluence.lib.color.FloatRGB;
import org.confluence.lib.util.LibEntityUtils;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.init.entity.ModEntities;
import org.confluence.mod.common.item.mana.gem.GemCastSnapshot;
import org.jetbrains.annotations.Nullable;
import org.mesdag.particlestorm.data.molang.MolangExp;
import org.mesdag.particlestorm.particle.MolangParticleEngine;
import org.mesdag.particlestorm.particle.ParticleEmitter;
import org.mesdag.portlib.wrapper.common.extensions.IPortStringRepresentableExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class BaseManaStaffProjectileEntity extends AbstractManaProjectile {
    protected static final EntityDataAccessor<Integer> DATA_VARIANT_ID = SynchedEntityData.defineId(BaseManaStaffProjectileEntity.class, EntityDataSerializers.INT);
    protected static final EntityDataAccessor<Integer> DATA_GEM_FLAGS = SynchedEntityData.defineId(BaseManaStaffProjectileEntity.class, EntityDataSerializers.INT);
    protected static final EntityDataAccessor<Float> DATA_GEM_SCALE = SynchedEntityData.defineId(BaseManaStaffProjectileEntity.class, EntityDataSerializers.FLOAT);
    protected static final EntityDataAccessor<Integer> DATA_HOMING_TARGET_ID = SynchedEntityData.defineId(BaseManaStaffProjectileEntity.class, EntityDataSerializers.INT);
    private @Nullable GemProjectileSimulation gemSimulation;
    private double clientLerpX;
    private double clientLerpY;
    private double clientLerpZ;
    private int clientLerpSteps;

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
        setPos(living.getX(), living.getEyeY() - 0.1, living.getZ());
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(DATA_VARIANT_ID, 0);
        entityData.define(DATA_GEM_FLAGS, 0);
        entityData.define(DATA_GEM_SCALE, 1.0F);
        entityData.define(DATA_HOMING_TARGET_ID, -1);
    }

    public void setVariant(Variant pVariant) {
        entityData.set(DATA_VARIANT_ID, pVariant.id);
    }

    public Variant getVariant() {
        return Variant.byId(entityData.get(DATA_VARIANT_ID));
    }

    public int getGemFlags() {
        return entityData.get(DATA_GEM_FLAGS);
    }

    public boolean isGemMode() {
        return getGemFlags() != 0;
    }

    public float getGemScale() {
        return entityData.get(DATA_GEM_SCALE);
    }

    public void setGemScale(float scale) {
        if (Math.abs(entityData.get(DATA_GEM_SCALE) - scale) >= 0.004F) {
            entityData.set(DATA_GEM_SCALE, scale);
        }
    }

    public int getHomingTargetId() {
        return entityData.get(DATA_HOMING_TARGET_ID);
    }

    public void setHomingTargetId(int targetId) {
        if (entityData.get(DATA_HOMING_TARGET_ID) != targetId) {
            entityData.set(DATA_HOMING_TARGET_ID, targetId);
        }
    }

    public float getEffectiveDamageInput() {
        return getCalculatedDamage() * (1.0F + getAttackBonus());
    }

    public float getEffectiveBaseKnockBack() {
        return getBaseKnockBack() * (1.0F + getKnockbackBonus());
    }

    public void configureGem(GemCastSnapshot snapshot, Vec3 initialSubstepVelocity, Vec3 waveAxis, float wavePhase, long boltSeed) {
        setVariant(snapshot.visualVariant());
        setNoGravity(true);
        entityData.set(DATA_GEM_FLAGS, snapshot.flags());
        entityData.set(DATA_GEM_SCALE, 1.0F);
        entityData.set(DATA_HOMING_TARGET_ID, -1);
        this.gemSimulation = GemProjectileSimulation.fromSnapshot(snapshot, initialSubstepVelocity, waveAxis, wavePhase, boltSeed);
        setDeltaMovement(initialSubstepVelocity.scale(3.0D));
    }

    @Override
    public void baseTick() {
        super.baseTick();

        if (isGemMode()) {
            if (level().isClientSide) {
                if (this.clientLerpSteps > 0) {
                    double nx = getX() + (this.clientLerpX - getX()) / this.clientLerpSteps;
                    double ny = getY() + (this.clientLerpY - getY()) / this.clientLerpSteps;
                    double nz = getZ() + (this.clientLerpZ - getZ()) / this.clientLerpSteps;
                    this.clientLerpSteps--;
                    setPos(nx, ny, nz);
                } else {
                    doSimpleMove();
                }
                ensureParticleEmitter();
            } else if (this.gemSimulation != null) {
                this.gemSimulation.tickServer(this);
            } else {
                discard();
            }
        } else {
            Vec3 vec3 = doSimpleMove();
            if (!isNoGravity()) {
                setDeltaMovement(vec3.x, vec3.y - getGravity1211(), vec3.z);
            }
            ensureParticleEmitter();
            doAgeCheck(200);
        }
    }

    private void ensureParticleEmitter() {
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

    @Override
    protected void doHitCheck() {
        if (!isGemMode()) {
            super.doHitCheck();
        }
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int lerpSteps, boolean teleport) {
        if (isGemMode()) {
            if (teleport || position().distanceToSqr(x, y, z) > 16.0D) {
                setPos(x, y, z);
                this.clientLerpSteps = 0;
            } else {
                this.clientLerpX = x;
                this.clientLerpY = y;
                this.clientLerpZ = z;
                this.clientLerpSteps = Math.max(1, lerpSteps);
            }
            setRot(yRot, xRot);
        } else {
            super.lerpTo(x, y, z, yRot, xRot, lerpSteps, teleport);
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag compound) {
        super.addAdditionalSaveData(compound);
        compound.putInt("Variant", getVariant().id);
        int gemFlags = getGemFlags();
        compound.putInt("GemFlags", gemFlags);
        if (gemFlags != 0 && this.gemSimulation != null) {
            this.gemSimulation.save(compound);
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
        int gemFlags = compound.getInt("GemFlags");
        entityData.set(DATA_GEM_FLAGS, gemFlags);
        if (gemFlags != 0) {
            setNoGravity(true);
            this.gemSimulation = GemProjectileSimulation.load(compound, gemFlags);
            entityData.set(DATA_GEM_SCALE, this.gemSimulation.getJadeScale());
            entityData.set(DATA_HOMING_TARGET_ID, this.gemSimulation.getHomingTargetId());
        } else {
            this.gemSimulation = null;
            entityData.set(DATA_GEM_SCALE, 1.0F);
            entityData.set(DATA_HOMING_TARGET_ID, -1);
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        discard();
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        Entity entity = result.getEntity();
        if (doPenetrateCheck(entity)) {
            doHurtAndKnockback(entity, 0.5, 0.2);
            doDiscardInMaxPenetrate(2);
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
    public double getDefaultGravity() {
        return getVariant().gravity;
    }

    protected float getBaseKnockBack() {
        return getVariant().knockBack;
    }

    public record Variant(
            int id,
            String name,
            double gravity,
            float knockBack,
            FloatRGB color
    ) implements StringRepresentable {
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

        public static final Codec<Variant> CODEC = IPortStringRepresentableExtension.fromValues(() -> VALUES.toArray(Variant[]::new));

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
