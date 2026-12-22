package org.confluence.mod.common.entity.projectile;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import org.confluence.lib.common.LibAttributes;
import org.confluence.lib.util.LibEntityUtils;
import org.confluence.mod.common.item.boomerang.BoomerangItem;
import org.confluence.mod.common.item.boomerang.LogBreakingBoomerangItem;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4x3f;
import org.mesdag.particlestorm.particle.MolangParticleEngine;
import org.mesdag.particlestorm.particle.ParticleEmitter;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class BoomerangProjectile extends Projectile {
    private static final EntityDataAccessor<ItemStack> DATA_WEAPON = SynchedEntityData.defineId(BoomerangProjectile.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Boolean> DATA_RETURNING = SynchedEntityData.defineId(BoomerangProjectile.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> DATA_DAMAGE = SynchedEntityData.defineId(BoomerangProjectile.class, EntityDataSerializers.FLOAT);
    /// 本颗投掷物携带的符文序号，-1 表示该武器不用符文。同步给客户端是为了让粒子挑对贴图。
    private static final EntityDataAccessor<Integer> DATA_RUNE = SynchedEntityData.defineId(BoomerangProjectile.class, EntityDataSerializers.INT);

    private final Set<UUID> hitEntities = new HashSet<>();
    /// 仅用于错开不同回旋镖的视觉摆动相位，不参与服务端运动计算。
    private final int visualRotationOffset = random.nextInt(114514);
    /// 跟随本颗投掷物的符文粒子发射器，只在客户端持有。
    private @Nullable ParticleEmitter runeEmitter;
    private float backSpeed = 1.5F;
    private int forwardTicks = 15;
    private int penetration = 1;
    private boolean fire;

    public BoomerangProjectile(EntityType<? extends BoomerangProjectile> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_WEAPON, ItemStack.EMPTY);
        builder.define(DATA_RETURNING, false);
        builder.define(DATA_DAMAGE, 1.0F);
        builder.define(DATA_RUNE, -1);
    }

    public void configure(LivingEntity owner, ItemStack weapon, BoomerangItem.Settings settings) {
        AttributeInstance attack = owner.getAttribute(LibAttributes.getAttackDamage());
        float damage = settings.damage();
        if (attack != null) {
            AttributeInstance preview = new AttributeInstance(attack.getAttribute(), ignored -> {});
            preview.setBaseValue(attack.getBaseValue() + damage - 1.0);
            attack.getModifiers().forEach(preview::addTransientModifier);
            damage = (float) preview.getValue();
        }
        configure(owner, weapon, damage, settings.backSpeed(), settings.forwardTicks(), settings.penetration());
        this.fire = settings.fire();
        /// 1.21 差异：`Entity#setSecondsOnFire(int)` 已改名成 `igniteForSeconds(float)`
        /// （既有同名写法：`CultistProjectile.java:44`、`TwinEyeProjectile.java:41`、`PirateShot.java:35`）。
        if (fire) igniteForSeconds(4);
    }

    /// 使用攻击方已结算的伤害，去程速度由发射时的初速度决定。
    public void configure(LivingEntity owner, ItemStack weapon, float damage, float backSpeed, int forwardTicks, int penetration) {
        setOwner(owner);
        setPos(owner.getX(), owner.getEyeY() - 0.15, owner.getZ());
        entityData.set(DATA_WEAPON, weapon.copyWithCount(1));
        entityData.set(DATA_DAMAGE, Math.max(0, damage));
        this.backSpeed = Math.max(0.01F, backSpeed);
        this.forwardTicks = Math.max(1, forwardTicks);
        this.penetration = Math.max(1, penetration);
        this.fire = false;
        entityData.set(DATA_RUNE, -1);
        setNoGravity(true);
    }

    public ItemStack getWeapon() {
        return entityData.get(DATA_WEAPON);
    }

    public @Nullable EntityDimensions getConfiguredDimensions() {
        return getWeapon().getItem() instanceof BoomerangItem item ? item.projectileDimensions() : null;
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        EntityDimensions dimensions = getConfiguredDimensions();
        return dimensions == null ? super.getDimensions(pose) : dimensions;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_WEAPON.equals(key)) {
            refreshDimensions();
        }
    }

    /// 由武器在发射瞬间调用一次；-1 表示这把回旋镖不带符文。
    public void setRune(int rune) {
        entityData.set(DATA_RUNE, rune);
    }

    public int getRune() {
        return entityData.get(DATA_RUNE);
    }

    public boolean belongsTo(Player player) {
        Entity owner = getOwner();
        return owner != null && owner.getUUID().equals(player.getUUID());
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        Entity owner = getOwner();
        return LibEntityUtils.canHit(owner, target)
                && !hitEntities.contains(LibEntityUtils.dedupeIdentity(target).getUUID())
                && super.canHitEntity(target);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        if (level().isClientSide) {
            return;
        }
        Entity target = result.getEntity();
        Entity owner = getOwner();
        if (owner instanceof LivingEntity livingOwner) {
            DamageSource source = damageSources().mobProjectile(this, livingOwner);
            if (target.hurt(source, entityData.get(DATA_DAMAGE))) {
                hitEntities.add(LibEntityUtils.dedupeIdentity(target).getUUID());
                LivingEntity livingTarget = LibEntityUtils.effectTarget(target);
                if (livingTarget != null) {
                    Vec3 push = getDeltaMovement().multiply(1.0, 0.0, 1.0).normalize().scale(0.35);
                    livingTarget.push(push.x, 0.1, push.z);
                    livingOwner.setLastHurtMob(livingTarget);
                    if (livingTarget.isAlive() && getWeapon().getItem() instanceof BoomerangItem boomerang)
                        boomerang.onProjectileHit(this, livingOwner, livingTarget);
                }
            }
        }
        if (--penetration <= 0) {
            startReturning();
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        BlockPos pos = result.getBlockPos();
        if (!isReturning() && getWeapon().getItem() instanceof LogBreakingBoomerangItem && hasOffhandAxe()
                && level().getBlockState(pos).is(BlockTags.LOGS) && getOwner() instanceof Player player
                && !level().isClientSide && player.mayBuild() && level().mayInteract(player, pos)) {
            level().destroyBlock(pos, true, player);
        }
        if (!isReturning()) {
            playSound(SoundEvents.WOOD_HIT, 0.5F, 1.35F);
        }
        startReturning();
        super.onHitBlock(result);
    }

    @Override
    public void tick() {
        Entity owner = getOwner();
        if (!level().isClientSide && (owner == null || owner.isRemoved())) {
            discard();
            return;
        }
        super.tick();
        boolean ricochets = getWeapon().getItem() instanceof BoomerangItem item && item.bouncesOffBlocks();
        Vec3 start = position();
        Vec3 velocity = getDeltaMovement();
        HitResult hit;
        boolean passThroughBlocks = ricochets && isReturning();
        if (getConfiguredDimensions() != null) {
            hit = traceBoundingBox(start, velocity, passThroughBlocks);
        } else if (passThroughBlocks) {
            hit = ProjectileUtil.getEntityHitResult(level(), this, start, start.add(velocity),
                    getBoundingBox().expandTowards(velocity).inflate(1.0), this::canHitEntity);
        } else if (passesThroughLogs()) {
            Vec3 end = start.add(velocity);
            BlockHitResult block = level().clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this) {
                @Override
                public VoxelShape getBlockShape(BlockState state, BlockGetter level, BlockPos pos) {
                    return state.is(BlockTags.LOGS) ? Shapes.empty() : super.getBlockShape(state, level, pos);
                }
            });
            EntityHitResult entity = ProjectileUtil.getEntityHitResult(level(), this, start, block.getLocation(),
                    getBoundingBox().expandTowards(velocity).inflate(1.0), this::canHitEntity);
            hit = entity == null ? block : entity;
        } else {
            hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
        }
        if (hit != null && hit.getType() != HitResult.Type.MISS && !NeoForge.EVENT_BUS.post(new ProjectileImpactEvent(this, hit)).isCanceled()) {
            if (ricochets && !isReturning() && hit instanceof BlockHitResult blockHit && tickCount < forwardTicks) {
                ricochet(blockHit, velocity);
                return;
            }
            hitTargetOrDeflectSelf(hit);
        }
        if (!isReturning() && tickCount >= forwardTicks) {
            startReturning();
        }
        if (isReturning() && owner instanceof LivingEntity livingOwner) {
            Vec3 target = livingOwner.getEyePosition().subtract(0.0, 0.25, 0.0);
            Vec3 direction = target.subtract(position());
            if (direction.lengthSqr() < Mth.square(backSpeed * 0.75F)) {
                discard();
                return;
            }
            setDeltaMovement(direction.normalize().scale(backSpeed));
            noPhysics = true;
        }
        Vec3 motion = getDeltaMovement();
        if (level().isClientSide) {
            initRuneEmitter();
            if (getWeapon().getItem() instanceof BoomerangItem boomerang)
                boomerang.emitFlightParticles(this, motion);
        }
        setPos(getX() + motion.x, getY() + motion.y, getZ() + motion.z);
        updateRotation();
    }

    /// 客户端每刻只在这里补建一次发射器：按 `isRemoved()` 反复重建会让短命弹幕把引擎的表踩崩
    /// （见 `SoulLureProjectile#tick` 上的注释），所以建好之后一律交给引擎和实体生命周期处理。
    private void initRuneEmitter() {
        if (runeEmitter != null || getRune() < 0) return;
        if (!(getWeapon().getItem() instanceof BoomerangItem boomerang)) return;
        ParticleEmitter emitter = boomerang.createRuneEmitter(this, getRune());
        if (emitter == null) return;
        emitter.attachEntity(this);
        emitter.setLocalSpace(new Matrix4x3f().setTranslation(0, getBbHeight() * 0.5F, 0));
        MolangParticleEngine.INSTANCE.addEmitter(emitter);
        this.runeEmitter = emitter;
    }

    private boolean passesThroughLogs() {
        return getWeapon().getItem() instanceof LogBreakingBoomerangItem && (isReturning() || !hasOffhandAxe());
    }

    private boolean hasOffhandAxe() {
        if (!(getOwner() instanceof Player player)) return false;
        ItemStack offhand = player.getOffhandItem();
        return offhand.is(ItemTags.AXES) || offhand.canPerformAction(ItemAbilities.AXE_DIG);
    }

    private @Nullable HitResult traceBoundingBox(Vec3 start, Vec3 velocity, boolean passThroughBlocks) {
        AABB swept = getBoundingBox().expandTowards(velocity);
        Vec3 end = start.add(velocity);
        HitResult closest = passThroughBlocks ? null : traceBlockCollisions(start, end, swept);
        double closestDistance = closest == null ? Double.POSITIVE_INFINITY : start.distanceToSqr(closest.getLocation());
        for (Entity target : level().getEntities(this, swept, this::canHitEntity)) {
            AABB bounds = expandForProjectile(target.getBoundingBox());
            Vec3 contact = bounds.contains(start) ? start : bounds.clip(start, end).orElse(null);
            if (contact != null) {
                double distance = start.distanceToSqr(contact);
                if (distance < closestDistance) {
                    closest = new EntityHitResult(target, contact);
                    closestDistance = distance;
                }
            }
        }
        return closest;
    }

    private @Nullable BlockHitResult traceBlockCollisions(Vec3 start, Vec3 end, AABB swept) {
        BlockHitResult closest = null;
        double closestDistance = Double.POSITIVE_INFINITY;
        CollisionContext context = CollisionContext.of(this);
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(swept.minX, swept.minY - 1.0, swept.minZ),
                BlockPos.containing(swept.maxX, swept.maxY, swept.maxZ))) {
            if (passesThroughLogs() && level().getBlockState(pos).is(BlockTags.LOGS)) continue;
            var boxes = level().getBlockState(pos).getCollisionShape(level(), pos, context).toAabbs();
            if (boxes.isEmpty()) continue;
            BlockHitResult hit = AABB.clip(boxes.stream().map(this::expandForProjectile).toList(), start, end, pos.immutable());
            if (hit != null) {
                double distance = start.distanceToSqr(hit.getLocation());
                if (distance < closestDistance) {
                    closest = hit;
                    closestDistance = distance;
                }
            }
        }
        return closest;
    }

    // 按投掷物的尺寸扩大目标碰撞范围，再检测投掷物底部中心的移动轨迹。
    private AABB expandForProjectile(AABB bounds) {
        double radius = getBbWidth() * 0.5;
        return bounds.inflate(radius, 0.0, radius).expandTowards(0.0, -getBbHeight(), 0.0);
    }

    private void ricochet(BlockHitResult hit, Vec3 velocity) {
        Vec3 normal = Vec3.atLowerCornerOf(hit.getDirection().getNormal());
        Vec3 rebound = velocity.subtract(normal.scale(2.0 * velocity.dot(normal)));
        Vec3 contact = hit.getLocation().add(normal.scale(0.01));
        setPos(contact.x, contact.y, contact.z);
        setDeltaMovement(rebound);
        hasImpulse = true;
        playSound(SoundEvents.WOOD_HIT, 0.5F, 1.35F);
        updateRotation();
    }

    private void startReturning() {
        if (isReturning()) return;
        entityData.set(DATA_RETURNING, true);
        noPhysics = true;
        hitEntities.clear();
    }

    public boolean isReturning() {
        return entityData.get(DATA_RETURNING);
    }

    public int getVisualRotationOffset() {
        return visualRotationOffset;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.put("Weapon", getWeapon().save(level().registryAccess(), new CompoundTag()));
        tag.putBoolean("Returning", isReturning());
        tag.putFloat("Damage", entityData.get(DATA_DAMAGE));
        tag.putFloat("BackSpeed", backSpeed);
        tag.putInt("ForwardTicks", forwardTicks);
        tag.putInt("Penetration", penetration);
        tag.putBoolean("Fire", fire);
        tag.putInt("Rune", getRune());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(DATA_WEAPON, ItemStack.parseOptional(level().registryAccess(), tag.getCompound("Weapon")));
        entityData.set(DATA_RETURNING, tag.getBoolean("Returning"));
        entityData.set(DATA_DAMAGE, Math.max(0.0F, tag.getFloat("Damage")));
        backSpeed = Math.max(0.1F, tag.getFloat("BackSpeed"));
        forwardTicks = Math.max(1, tag.getInt("ForwardTicks"));
        penetration = Math.max(1, tag.getInt("Penetration"));
        fire = tag.getBoolean("Fire");
        entityData.set(DATA_RUNE, tag.contains("Rune") ? tag.getInt("Rune") : -1);
        setNoGravity(true);
        noPhysics = isReturning();
    }
}
