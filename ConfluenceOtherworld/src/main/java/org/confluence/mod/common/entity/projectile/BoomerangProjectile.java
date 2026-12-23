package org.confluence.mod.common.entity.projectile;

import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import it.unimi.dsi.fastutil.objects.ReferenceOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import org.confluence.lib.common.LibAttributes;
import org.confluence.lib.util.LibEntityUtils;
import org.confluence.mod.common.init.ModAttachmentTypes;
import org.confluence.mod.common.item.boomerang.BoomerangItem;
import org.confluence.mod.common.item.boomerang.LogBreakingBoomerangItem;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4x3f;
import org.mesdag.particlestorm.particle.MolangParticleEngine;
import org.mesdag.particlestorm.particle.ParticleEmitter;

import java.util.Comparator;
import java.util.Set;
import java.util.UUID;

public class BoomerangProjectile extends Projectile {
    private static final EntityDataAccessor<ItemStack> DATA_WEAPON = SynchedEntityData.defineId(BoomerangProjectile.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Boolean> DATA_RETURNING = SynchedEntityData.defineId(BoomerangProjectile.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> DATA_DAMAGE = SynchedEntityData.defineId(BoomerangProjectile.class, EntityDataSerializers.FLOAT);
    /// 本颗投掷物携带的符文序号，-1 表示该武器不用符文。同步给客户端是为了让粒子挑对贴图。
    private static final EntityDataAccessor<Integer> DATA_RUNE = SynchedEntityData.defineId(BoomerangProjectile.class, EntityDataSerializers.INT);

    private static final LibEntityUtils.WeaponTargeting TARGETING = new LibEntityUtils.WeaponTargeting(LibEntityUtils.TargetPolicy.ENEMY_ONLY);
    /// 出手后保留的直飞时间，单位为刻。
    private static final int AIM_TICKS = 3;
    /// 每次索敌的可达时间和最长追踪时间，单位为刻。
    private static final int SEEK_TICKS = 8;
    /// 限制同一刻内重叠碰撞的次数，避免多个方块相交时死循环。
    private static final int MAX_CONTACTS = 12;
    /// 持有者传送或持续远离时的额外回收时限，单位为刻。
    private static final int MAX_FLIGHT_TICKS = 200;
    /// 扫过接手点周围此半径内即视为接住，单位为格。
    private static final double CATCH_RADIUS = 0.75;

    private final BoomerangMotion motion = new BoomerangMotion();
    private final Set<UUID> hitEntities = new ObjectOpenHashSet<>();
    private final Set<Entity> contacts = new ReferenceOpenHashSet<>();
    /// 仅用于错开不同回旋镖的视觉摆动相位，不参与服务端运动计算。
    private final int visualRotationOffset = random.nextInt(114514);
    private @Nullable BoomerangItem weapon;
    private @Nullable ServerPlayer thrower;
    private @Nullable Entity target;
    private int targetDeadline;
    private double trackingSpeed;
    /// 客户端每刻只消费一次同步位置，避免在同步终点上再叠加一整刻速度。
    private @Nullable Vec3 clientDestination;
    private Vec3 clientStep = Vec3.ZERO;
    private Vec3 clientBend = Vec3.ZERO;
    private boolean clientCorner;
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
        return weapon == null ? null : weapon.projectileDimensions();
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
            this.weapon = getWeapon().getItem() instanceof BoomerangItem item ? item : null;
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

    @Override
    public void onAddedToLevel() {
        super.onAddedToLevel();
        if (weapon != null && getOwner() instanceof ServerPlayer player) {
            this.thrower = player;
            player.getData(ModAttachmentTypes.ACTIVE_BOOMERANGS).addTo(weapon, 1);
        }
    }

    @Override
    public void onRemovedFromLevel() {
        if (thrower != null && weapon != null) {
            var counts = thrower.getData(ModAttachmentTypes.ACTIVE_BOOMERANGS);
            if (counts.addTo(weapon, -1) <= 1) counts.removeInt(weapon);
            this.thrower = null;
        }
        super.onRemovedFromLevel();
    }

    public boolean belongsTo(Player player) {
        Entity owner = getOwner();
        return owner != null && owner.getUUID().equals(player.getUUID());
    }

    /// 保留碰撞后的惯性，剩余位移从接触点起算。
    public void rebound() {
        if (isReturning()) return;
        setDeltaMovement(getDeltaMovement().scale(-0.7));
        startReturning();
    }

    public void scaleDamage(float factor) {
        entityData.set(DATA_DAMAGE, entityData.get(DATA_DAMAGE) * factor);
    }

    /// 只在武器确认有效命中后调用。找到下一个可见目标时改变航向并保持当前速率。
    public boolean redirectToNextEnemy() {
        Vec3 velocity = getDeltaMovement();
        this.target = findTarget(velocity, true);
        if (target == null) return false;
        this.trackingSpeed = velocity.length();
        this.targetDeadline = tickCount + SEEK_TICKS;
        Vec3 offset = LibEntityUtils.aimPoint(target, position()).subtract(position());
        if (offset.lengthSqr() > 1.0E-8) setDeltaMovement(offset.normalize().scale(trackingSpeed));
        return true;
    }

    public void startReturning() {
        if (isReturning()) return;
        this.target = null;
        this.targetDeadline = 0;
        entityData.set(DATA_RETURNING, true);
        this.noPhysics = true;
        if (weapon == null || !weapon.sharesHitLimit()) hitEntities.clear();
    }

    public boolean isReturning() {
        return entityData.get(DATA_RETURNING);
    }

    public int getVisualRotationOffset() {
        return visualRotationOffset;
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        if (weapon == null || weapon.sharesHitLimit() && penetration <= 0) return false;
        return LibEntityUtils.canHit(getOwner(), target)
                && !contacts.contains(target)
                && !hitEntities.contains(LibEntityUtils.dedupeIdentity(target).getUUID())
                && super.canHitEntity(target);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        if (level().isClientSide || weapon == null || !(getOwner() instanceof LivingEntity owner))
            return;
        Entity target = result.getEntity();
        DamageSource source = damageSources().mobProjectile(this, owner);
        if (!target.hurt(source, entityData.get(DATA_DAMAGE))) return;

        hitEntities.add(LibEntityUtils.dedupeIdentity(target).getUUID());
        LivingEntity livingTarget = LibEntityUtils.effectTarget(target);
        if (livingTarget != null) {
            Vec3 push = getDeltaMovement().multiply(1, 0, 1).normalize().scale(0.35);
            livingTarget.push(push.x, 0.1, push.z);
            owner.setLastHurtMob(livingTarget);
            if (livingTarget.isAlive()) weapon.onProjectileHit(this, owner, livingTarget);
        }
        if (!isReturning() || weapon.sharesHitLimit()) weapon.afterHit(this, --penetration);
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        BlockPos pos = result.getBlockPos();
        if (weapon instanceof LogBreakingBoomerangItem && hasOffhandAxe()
                && level().getBlockState(pos).is(BlockTags.LOGS) && getOwner() instanceof Player player
                && !level().isClientSide && player.mayBuild() && level().mayInteract(player, pos)) {
            level().destroyBlock(pos, true, player);
        }
        playSound(SoundEvents.WOOD_HIT, 0.5F, 1.35F);
        rebound();
        super.onHitBlock(result);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            initRuneEmitter();
            advanceClient();
            if (weapon != null) weapon.emitFlightParticles(this, clientStep);
            return;
        }
        if (!(getOwner() instanceof LivingEntity owner) || !owner.isAlive() || owner.level() != level()
                || weapon == null || tickCount > forwardTicks + MAX_FLIGHT_TICKS) {
            discard();
            return;
        }
        contacts.clear();
        Vec3 hand = owner.getEyePosition().subtract(0, 0.25, 0);
        Vec3 previous = getDeltaMovement();
        updateMotion(owner, hand);
        travel(hand);
        if (!previous.equals(getDeltaMovement())) this.hasImpulse = true;
        updateRotation();
    }

    /// 在当前速度上逐轴施加引导。所有武器在出程结束后共用同一段制动、侧移和回收。
    private void updateMotion(LivingEntity owner, Vec3 hand) {
        Vec3 velocity = getDeltaMovement();
        if (!isReturning()) {
            boolean outbound = tickCount <= BoomerangMotion.straightTicks(forwardTicks);
            if (motion.isBouncing()) {
                if (outbound) {
                    setDeltaMovement(motion.fall(velocity));
                    return;
                }
            } else {
                if (weapon.seeksEnemies() && tickCount > AIM_TICKS && guide(velocity, outbound))
                    return;
                if (outbound && targetDeadline == 0) return;
            }
            startReturning();
        }
        setDeltaMovement(motion.returning(velocity, hand.subtract(position()), owner, backSpeed));
    }

    private boolean guide(Vec3 velocity, boolean outbound) {
        if (targetDeadline > 0 && tickCount > targetDeadline) return false;
        if (target == null && outbound && targetDeadline == 0) {
            this.target = findTarget(velocity, false);
            if (target != null) {
                this.targetDeadline = tickCount + SEEK_TICKS;
                this.trackingSpeed = velocity.length();
            }
        }
        if (target == null || !TARGETING.canKeep(getOwner(), target) || !canHitEntity(target)
                || !LibEntityUtils.hasProjectileLineOfSight(this, target)) return false;
        Vec3 offset = LibEntityUtils.aimPoint(target, position()).subtract(position());
        if (offset.dot(velocity) <= 0 || offset.lengthSqr() > Mth.square(trackingSpeed * SEEK_TICKS))
            return false;
        setDeltaMovement(BoomerangMotion.guide(velocity, offset, trackingSpeed));
        return true;
    }

    /// 首次索敌只考虑仍在前方的目标。实际命中后允许从接触点向后弹射。
    private @Nullable Entity findTarget(Vec3 velocity, boolean allowBehind) {
        double range = velocity.length() * SEEK_TICKS;
        var candidates = TARGETING.hitTargets(level(), this, getOwner(), getBoundingBox().inflate(range), this::canHitEntity);
        return LibEntityUtils.nearest(candidates, candidate -> {
            Vec3 offset = LibEntityUtils.aimPoint(candidate, position()).subtract(position());
            double radius = (getBbWidth() + candidate.getBbWidth()) * 0.5;
            return offset.lengthSqr() <= range * range
                    && (allowBehind || BoomerangMotion.canReach(velocity, offset, radius))
                    && LibEntityUtils.hasProjectileLineOfSight(this, candidate);
        }, Comparator.comparingDouble(this::distanceToSqr));
    }

    /// 每次扫掠和实际移动使用同一段位移。只在接触点改向，后续碰撞使用本刻剩余时间。
    private void travel(Vec3 hand) {
        double remaining = 1;
        for (int i = 0; i < MAX_CONTACTS && remaining > 1.0E-6 && !isRemoved(); i++) {
            Vec3 start = position();
            Vec3 step = getDeltaMovement().scale(remaining);
            boolean caught = false;
            if (isReturning()) {
                Vec3 toHand = hand.subtract(start);
                double fraction = Mth.clamp(toHand.dot(step) / Math.max(1.0E-10, step.lengthSqr()), 0, 1);
                Vec3 closest = step.scale(fraction);
                if (closest.distanceToSqr(toHand) <= CATCH_RADIUS * CATCH_RADIUS) {
                    step = closest;
                    remaining *= fraction;
                    caught = true;
                }
            }
            HitResult hit = traceMotion(start, step);
            if (hit == null || NeoForge.EVENT_BUS.post(new ProjectileImpactEvent(this, hit)).isCanceled()) {
                setPos(start.add(step));
                if (caught) discard();
                return;
            }
            Vec3 contact = hit.getLocation();
            remaining *= 1 - Mth.clamp(start.distanceTo(contact) / Math.max(1.0E-8, step.length()), 0, 1);
            setPos(contact);
            if (hit instanceof BlockHitResult block && weapon.bouncesOffBlocks()) {
                ricochet(block);
            } else {
                if (hit instanceof EntityHitResult entityHit) contacts.add(entityHit.getEntity());
                hitTargetOrDeflectSelf(hit);
            }
        }
    }

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps) {
        if (!level().isClientSide || steps <= 0 || distanceToSqr(x, y, z) > 64) {
            clientDestination = null;
            clientStep = clientBend = Vec3.ZERO;
            clientCorner = false;
            super.lerpTo(x, y, z, yaw, pitch, steps);
            return;
        }
        clientDestination = new Vec3(x, y, z);
        setRot(yaw, pitch);
    }

    private void advanceClient() {
        Vec3 velocity = getDeltaMovement();
        // 生成包可能先于首个位置包抵达，第一刻不要预先飞出再被拉回生成点。
        Vec3 next = clientDestination;
        if (next == null) next = tickCount == 1 ? position() : position().add(velocity);
        clientDestination = null;
        Vec3 step = next.subtract(position());
        // 触墙时本刻位移止于接触点，同步速度已经反射。折点两侧用直线，避免曲线越过墙面。
        boolean corner = step.distanceToSqr(velocity) > 0.01;
        boolean smooth = !corner && !clientCorner && clientStep.dot(step) > 0
                && clientStep.lengthSqr() <= 4 * step.lengthSqr();
        clientBend = smooth ? clientStep.subtract(step) : Vec3.ZERO;
        clientStep = step;
        clientCorner = corner;
        setPos(next);
        updateRotation();
    }

    /// 原版已线性插值位置。以相邻两刻位移作起止切线，Hermite 曲线只需补上这一项。
    public Vec3 flightOffset(float partialTick) {
        double remaining = 1.0 - partialTick;
        return clientBend.scale(partialTick * remaining * remaining);
    }

    /// 使用同一条曲线的导数确定模型朝向，单位为格/刻。
    public Vec3 flightTangent(float partialTick) {
        return clientStep.add(clientBend.scale((1.0 - partialTick) * (1.0 - 3.0 * partialTick)));
    }

    /// 客户端每刻只在这里补建一次发射器：按 `isRemoved()` 反复重建会让短命弹幕把引擎的表踩崩
    /// （见 `SoulLureProjectile#tick` 上的注释），所以建好之后一律交给引擎和实体生命周期处理。
    private void initRuneEmitter() {
        if (runeEmitter != null || getRune() < 0) return;
        if (weapon == null) return;
        ParticleEmitter emitter = weapon.createRuneEmitter(this, getRune());
        if (emitter == null) return;
        emitter.attachEntity(this);
        emitter.setLocalSpace(new Matrix4x3f().setTranslation(0, getBbHeight() * 0.5F, 0));
        MolangParticleEngine.INSTANCE.addEmitter(emitter);
        this.runeEmitter = emitter;
    }

    private boolean passesThroughLogs() {
        return weapon instanceof LogBreakingBoomerangItem && !hasOffhandAxe();
    }

    private boolean hasOffhandAxe() {
        if (!(getOwner() instanceof Player player)) return false;
        ItemStack offhand = player.getOffhandItem();
        return offhand.is(ItemTags.AXES) || offhand.canPerformAction(ItemAbilities.AXE_DIG);
    }

    private @Nullable HitResult traceMotion(Vec3 start, Vec3 velocity) {
        AABB swept = getBoundingBox().expandTowards(velocity);
        Vec3 end = start.add(velocity);
        HitResult closest = isReturning() ? null : traceBlockCollisions(start, end, swept);
        double closestDistance = closest == null ? Double.POSITIVE_INFINITY : start.distanceToSqr(closest.getLocation());
        for (Entity target : LibEntityUtils.queryHitCandidates(level(), this, swept, this::canHitEntity)) {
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

    private void ricochet(BlockHitResult hit) {
        Vec3 normal = Vec3.atLowerCornerOf(hit.getDirection().getNormal());
        Vec3 rebound = motion.reflect(getDeltaMovement(), normal);
        setPos(hit.getLocation().add(normal.scale(1.0E-4)));
        setDeltaMovement(rebound);
        this.target = null;
        this.targetDeadline = 0;
        if (motion.settled(rebound)) startReturning();
        playSound(SoundEvents.WOOD_HIT, 0.5F, 1.35F);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.put("Weapon", getWeapon().save(level().registryAccess(), new CompoundTag()));
        tag.putBoolean("Returning", isReturning());
        tag.putInt("FlightAge", tickCount);
        motion.save(tag);
        if (target != null) {
            tag.putUUID("FlightTarget", target.getUUID());
            tag.putInt("TargetDeadline", targetDeadline);
            tag.putDouble("TrackingSpeed", trackingSpeed);
        }
        if (!hitEntities.isEmpty()) {
            ListTag hits = new ListTag();
            for (UUID id : hitEntities) hits.add(NbtUtils.createUUID(id));
            tag.put("HitEntities", hits);
        }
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
        this.penetration = Math.max(weapon != null && weapon.sharesHitLimit() ? 0 : 1, tag.getInt("Penetration"));
        this.tickCount = Math.max(0, tag.getInt("FlightAge"));
        motion.load(tag);
        if (tag.hasUUID("FlightTarget") && level() instanceof ServerLevel level) {
            this.target = level.getEntity(tag.getUUID("FlightTarget"));
            this.targetDeadline = tag.getInt("TargetDeadline");
            this.trackingSpeed = tag.getDouble("TrackingSpeed");
        }
        hitEntities.clear();
        for (Tag id : tag.getList("HitEntities", Tag.TAG_INT_ARRAY))
            hitEntities.add(NbtUtils.loadUUID(id));
        fire = tag.getBoolean("Fire");
        entityData.set(DATA_RUNE, tag.contains("Rune") ? tag.getInt("Rune") : -1);
        setNoGravity(true);
        noPhysics = isReturning();
    }
}
