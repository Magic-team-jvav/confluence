package org.confluence.mod.common.entity.yoyo;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import net.minecraftforge.network.NetworkHooks;
import org.confluence.lib.common.LibAttributes;
import org.confluence.lib.common.LibDamageTypes;
import org.confluence.lib.util.LibEntityUtils;
import org.confluence.lib.util.LibEntityUtils.TargetPolicy;
import org.confluence.lib.util.LibEntityUtils.WeaponTargeting;
import org.confluence.mod.common.attachment.YoyoSession;
import org.confluence.mod.common.init.entity.ModEntities;
import org.confluence.mod.common.item.yoyo.YoyoEquipment;
import org.confluence.mod.common.item.yoyo.YoyoItem;
import org.confluence.mod.mixed.Immunity;
import org.jetbrains.annotations.Nullable;
import org.mesdag.portlib.event.entity.PortProjectileImpactEvent;
import org.mesdag.portlib.wrapper.common.extensions.IPortEnchantmentHelperExtension;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/// 悠悠球共享实体。
///
/// 负责生命周期、准星方向运动、方块反弹、接触伤害与收回；具体命中特效回调给 {@link YoyoItem}。
public final class YoyoEntity extends Projectile implements GeoEntity, Immunity {
    /// 有绳球对同一目标的默认伤害间隔，单位为刻。扫掠碰撞仍逐刻检查。
    public static final int HIT_INTERVAL_TICKS = 5;
    private static final WeaponTargeting TARGETING = new WeaponTargeting(TargetPolicy.ENEMY_FACTION);
    private static final EntityDataAccessor<Integer> OWNER_ID = SynchedEntityData.defineId(YoyoEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<ItemStack> WEAPON = SynchedEntityData.defineId(YoyoEntity.class, EntityDataSerializers.ITEM_STACK);
    /// 抛出时已计入攻速和副球倍率，单位为格/刻。
    private static final EntityDataAccessor<Float> TOP_SPEED = SynchedEntityData.defineId(YoyoEntity.class, EntityDataSerializers.FLOAT);
    /// 回收截止时的世界刻数。0 表示尚未开始回收，正常到手时提前移除。
    private static final EntityDataAccessor<Long> RETURN_END = SynchedEntityData.defineId(YoyoEntity.class, EntityDataSerializers.LONG);
    /// 滚轮选定的控制距离，单位为格。超距收回按最大绳长判断。
    private static final EntityDataAccessor<Float> RANGE = SynchedEntityData.defineId(YoyoEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> ROLE = SynchedEntityData.defineId(YoyoEntity.class, EntityDataSerializers.INT);
    /// 副球和平衡锤在客户端查找主球用的实体 ID。
    private static final EntityDataAccessor<Integer> PRIMARY_ID = SynchedEntityData.defineId(YoyoEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DETACHED = SynchedEntityData.defineId(YoyoEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> COUNTERWEIGHT = SynchedEntityData.defineId(YoyoEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> STRING_COLOR = SynchedEntityData.defineId(YoyoEntity.class, EntityDataSerializers.INT);
    /// 平衡锤绕行方向，碰到方块或命中实体时反转。
    private static final EntityDataAccessor<Integer> ORBIT_DIRECTION = SynchedEntityData.defineId(YoyoEntity.class, EntityDataSerializers.INT);
    /// 脱手球每刻增加的下落速度，单位为格/刻。
    private static final double DETACHED_GRAVITY = 0.16875;
    /// 脱手球的速度上限，单位为格/刻。
    private static final double DETACHED_MAX_SPEED = 3;
    /// 滚动时每刻增加的水平速度。
    private static final double DETACHED_ROLL_ACCELERATION = 0.05625;
    /// 下落速度超过此值时停止水平加速，单位为格/刻。
    private static final double DETACHED_ROLL_FALL_SPEED = 0.5625;
    /// 垂直碰撞时，速度超过此值才反弹，单位为格/刻。
    private static final double DETACHED_BLOCK_BOUNCE_SPEED = 0.75;
    /// 反弹后保留的垂直速度比例。
    private static final double DETACHED_BLOCK_RESTITUTION = 0.6;
    /// 脱手后伤害和击退各自保留的比例。
    private static final float DETACHED_HIT_MULTIPLIER = 0.75F;
    /// 脱手球对同一目标的默认伤害间隔，单位为刻。
    private static final int DETACHED_HIT_INTERVAL_TICKS = 4;
    /// 脱手球命中后随机增加的向上速度下限，单位为格/刻。
    private static final double DETACHED_HIT_LIFT_MIN = 0.9375;
    /// 命中后随机增加的向上速度上限，单位为格/刻。
    private static final double DETACHED_HIT_LIFT_MAX = 1.5;
    /// 球与玩家相距超过 64 格时直接移除，脱手球也受此限制。
    private static final double MIN_OWNER_LIMIT = 64.0;

    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
    /// 只有服务端主球持有本次抛出的饰品、伴随球和滞空时间。
    private @Nullable YoyoEquipment equipment;
    private List<YoyoEntity> companions = List.of();
    private int lifetimeTicks;
    private float spinAge;
    private float gloveDrain = 1;
    private float damage;
    private float criticalChance;
    private float knockback;
    /// 上一刻收线后的剩余绳长。首刻没有可供比较的位移，不补偿玩家移动。
    private double previousReturnDistance = Double.POSITIVE_INFINITY;
    private float maximumRange;
    private int remainingBounces;
    private double orbitAngle;

    public YoyoEntity(EntityType<? extends YoyoEntity> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    /// 创建实体并冻结发射瞬间的近战伤害、暴击率与击退。
    public static @Nullable YoyoEntity spawn(ServerPlayer owner, ItemStack weapon, YoyoEquipment equipment, int lifetimeTicks) {
        YoyoEntity yoyo = create(owner, weapon, equipment);
        if (yoyo == null) return null;
        yoyo.equipment = equipment;
        yoyo.lifetimeTicks = lifetimeTicks;
        yoyo.companions = new ObjectArrayList<>(3);
        if (!owner.level().addFreshEntity(yoyo)) {
            yoyo.discard();
            return null;
        }

        return yoyo;
    }

    @Override
    public void tick() {
        super.tick();
        if (isRemoved()) return;
        Entity rawOwner = getOwner();
        YoyoItem item = getYoyoItem();
        if (level().isClientSide) {
            if (rawOwner instanceof Player owner && item != null) {
                if (getRole() == Role.MAIN && !isDetached()) {
                    YoyoSession.of(owner).trackClient(this);
                }
                if (isDetached()) tickDetached(owner, null, item);
                else tickMovement(owner, null, item);
                if (!isCounterweight() && !isReturning()) item.tickVisual(this);
            }

            return;
        }

        if (!(rawOwner instanceof ServerPlayer owner) || owner.level() != level() || !owner.isAlive() || owner.isSpectator() || item == null) {
            discard();
            return;
        }

        if (!isDetached() && !isReturning()) {
            boolean overstretched = getRole() == Role.MAIN && position().distanceTo(owner.getBoundingBox().getCenter()) > maximumRange * 1.3;
            if (overstretched || !YoyoSession.of(owner).owns(this, owner)) beginReturn();
        }
        // 长球线与高攻速可能让合法的绳长超过 64 格，超距收回也需要留出一段运动距离。
        double ownerLimit = Math.max(MIN_OWNER_LIMIT, maximumRange * 1.5);
        if (distanceToSqr(owner) > ownerLimit * ownerLimit) {
            discard();
            return;
        }

        if (damage > 0 && !isCounterweight() && !isReturning()) item.tickAttack(this);
        if (isDetached()) tickDetached(owner, owner, item);
        else tickMovement(owner, owner, item);
    }

    @Override
    public void onClientRemoval() {
        if (getRole() == Role.MAIN && getOwner() instanceof Player owner) {
            YoyoSession.of(owner).untrackClient(this);
        }
        super.onClientRemoval();
    }

    public boolean isControlled() {
        return isAlive() && !isReturning() && !isDetached();
    }

    public boolean controls(YoyoEntity part) {
        return isControlled() && (part == this || companions.contains(part) && part.isControlled());
    }

    /// 玩家每刻检查一次，即使主球所在的区块暂停更新也能收尾。整组不再占用绳子时返回 true。
    public boolean tickGroup() {
        if (isAlive() && isReturnExpired()) discard();
        if (!isAlive()) {
            for (YoyoEntity part : companions) part.beginReturn();
        }
        companions.removeIf(part -> {
            if (part.isReturnExpired()) part.discard();
            return !part.isAlive() || part.isDetached();
        });
        if (isControlled() && lifetimeTicks > 0) {
            this.spinAge += hasRole(Role.DUPLICATE) ? gloveDrain : 1;
            if (spinAge >= lifetimeTicks) release();
        }
        return (!isAlive() || isDetached()) && companions.isEmpty();
    }

    /// 普通命中消耗三分之一秒，隔墙命中消耗一秒。
    public void consumeSpin(boolean obstructed) {
        if (lifetimeTicks > 0) this.spinAge += obstructed ? 20 : 20.0F / 3;
    }

    /// 每次命中最多增加一个部件，手套副球优先于平衡锤。
    public void spawnNextCompanion(ServerPlayer owner) {
        if (equipment == null) return;
        Role role;
        if (equipment.glove() && !hasRole(Role.DUPLICATE)) role = Role.DUPLICATE;
        else if (equipment.counterweight() != 0 && !hasRole(Role.COUNTERWEIGHT))
            role = Role.COUNTERWEIGHT;
        else if (equipment.glove() && equipment.counterweight() != 0 && !hasRole(Role.SECOND_COUNTERWEIGHT)) {
            role = Role.SECOND_COUNTERWEIGHT;
        } else return;
        YoyoEntity part = spawnCompanion(owner, this, role, equipment);
        if (part == null) return;
        companions.add(part);
        if (role == Role.DUPLICATE) this.gloveDrain = 2 + owner.getRandom().nextFloat() * 2;
    }

    /// 只有正常松手或滞空耗尽才允许魔法球线脱手。
    public void release() {
        if (!isControlled()) return;
        if (equipment != null && equipment.offstring()) {
            for (YoyoEntity part : companions) part.detach();
            companions.removeIf(YoyoEntity::isDetached);
            detach();
        } else beginReturn();
    }

    public void discardGroup() {
        for (YoyoEntity part : companions) part.discard();
        if (!isDetached()) discard();
    }

    /// 开始回收后停止攻击并穿过方块。重复调用不会重置回收期限。
    public void beginReturn() {
        if (isDetached() || isReturning() || isRemoved()) return;
        Entity owner = getOwner();
        if (owner == null) {
            discard();
            return;
        }
        // 只有球所在区块停更时才需要会话兜底。正常回收在抵达玩家时结束。
        entityData.set(RETURN_END, level().getGameTime() + 60);
        for (YoyoEntity part : companions) part.beginReturn();
        this.noPhysics = true;
    }

    /// 按格增减控制距离，最短为 1 格，最长为抛出时计算的绳长。
    public void adjustRange(int amount) {
        YoyoItem item = getYoyoItem();
        if (item == null || amount == 0) {
            return;
        }

        entityData.set(RANGE, Mth.clamp(entityData.get(RANGE) + amount, 1.0F, maximumRange));
    }

    public Role getRole() {return Role.values()[entityData.get(ROLE)];}

    public boolean isCounterweight() {return getRole() == Role.COUNTERWEIGHT || getRole() == Role.SECOND_COUNTERWEIGHT;}

    public boolean isDetached() {return entityData.get(DETACHED);}

    public int counterweightColor() {return entityData.get(COUNTERWEIGHT);}

    public int stringColor() {
        return YoyoEquipment.animatedColor(entityData.get(STRING_COLOR), level().getGameTime() % 120);
    }

    public boolean isReturning() {
        return entityData.get(RETURN_END) != 0;
    }

    public boolean isReturnExpired() {
        return isReturning() && level().getGameTime() >= entityData.get(RETURN_END);
    }

    public void setDamage(float damage) {
        this.damage = damage;
    }

    public float getDamage() {
        return damage;
    }

    public float getCriticalChance() {return criticalChance;}

    public float getKnockback() {return knockback * (isDetached() ? DETACHED_HIT_MULTIPLIER : 1);}

    public ItemStack getWeapon() {
        return entityData.get(WEAPON);
    }

    public boolean belongsTo(Player player) {
        Entity owner = getOwner();
        return owner != null && owner.getUUID().equals(player.getUUID());
    }

    public boolean represents(ItemStack stack) {
        return !stack.isEmpty() && ItemStack.matches(getWeapon(), stack);
    }

    public @Nullable YoyoItem getYoyoItem() {
        return getWeapon().getItem() instanceof YoyoItem item ? item : null;
    }

    /// 客户端按同步的实体 ID 查找绳线另一端的玩家。玩家尚未进入追踪范围时返回 null。
    @Override
    public @Nullable Entity getOwner() {
        if (!level().isClientSide) {
            return super.getOwner();
        }

        int ownerId = entityData.get(OWNER_ID);
        return ownerId < 0 ? null : level().getEntity(ownerId);
    }

    @Override
    public void setOwner(@Nullable Entity owner) {
        super.setOwner(owner);
        if (!level().isClientSide) {
            entityData.set(OWNER_ID, owner == null ? -1 : owner.getId());
        }
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean canChangeDimensions() {
        return false;
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animationCache;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
    }

    @Override
    public Type confluence$getImmunityType() {
        return Type.LOCAL;
    }

    @Override
    public int confluence$getImmunityDuration(DamageSource damageSource) {
        return isDetached() ? DETACHED_HIT_INTERVAL_TICKS : HIT_INTERVAL_TICKS;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(OWNER_ID, -1);
        entityData.define(WEAPON, ItemStack.EMPTY);
        entityData.define(TOP_SPEED, 1.875F);
        entityData.define(RETURN_END, 0L);
        entityData.define(RANGE, 1.0F);
        entityData.define(ROLE, 0);
        entityData.define(PRIMARY_ID, -1);
        entityData.define(DETACHED, false);
        entityData.define(COUNTERWEIGHT, 0);
        entityData.define(STRING_COLOR, 0xFFFFFFFF);
        entityData.define(ORBIT_DIRECTION, 1);
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        if (isCounterweight() && !level().isClientSide)
            entityData.set(ORBIT_DIRECTION, -entityData.get(ORBIT_DIRECTION));
        if (!isReturning()) {
            playSound(SoundEvents.WOOD_PLACE, 0.5F, 1.5F);
            Vec3 normal = Vec3.atLowerCornerOf(result.getDirection().getNormal());
            setDeltaMovement(getDeltaMovement().add(normal.multiply(getDeltaMovement().multiply(normal)).multiply(-1.0, -1.0, -1.0)));
        }

        super.onHitBlock(result);
        if (!level().isClientSide) return;
        BlockPos pos = result.getBlockPos();
        BlockState state = level().getBlockState(pos);
        Vec3 direction = getDeltaMovement().normalize().scale(2.0);
        Vec3 particlePos = Vec3.atCenterOf(pos).add(Vec3.atLowerCornerOf(result.getDirection().getNormal()));
        BlockParticleOption particle = new BlockParticleOption(ParticleTypes.BLOCK, state).setPos(pos);
        level().addParticle(particle, particlePos.x, particlePos.y, particlePos.z, -direction.x, -direction.y, -direction.z);
        level().addParticle(particle, particlePos.x, particlePos.y, particlePos.z, -direction.x, -direction.y, -direction.z);
    }

    private boolean hasRole(Role role) {
        for (YoyoEntity part : companions) {
            if (part.getRole() == role && part.isControlled()) return true;
        }
        return false;
    }

    /// 脱手后使用独立弹道；不会继续跟准星，也不会占用下一组悠悠球。
    private void detach() {
        if (isDetached() || isReturning()) return;
        entityData.set(DETACHED, true);
        this.noPhysics = false;
        this.damage *= DETACHED_HIT_MULTIPLIER;
        this.remainingBounces = isCounterweight() ? 1 : 3 + random.nextInt(4);
        Vec3 motion = getDeltaMovement();
        if (motion.lengthSqr() < 0.04 && getOwner() != null)
            motion = getOwner().getLookAngle().scale(0.7);
        setDeltaMovement(motion);
        hasImpulse = true;
    }

    /// 加入世界前写入角色和主球 ID，避免客户端首帧将伴随球显示为主球。
    private static @Nullable YoyoEntity spawnCompanion(ServerPlayer owner, YoyoEntity primary, Role role, YoyoEquipment equipment) {
        YoyoEntity part = ModEntities.YOYO.get().create(owner.level());
        YoyoItem item = primary.getYoyoItem();
        if (part == null || item == null) {
            return null;
        }
        part.setOwner(owner);
        part.entityData.set(WEAPON, primary.getWeapon().copy());
        part.entityData.set(ROLE, role.ordinal());
        part.entityData.set(PRIMARY_ID, primary.getId());
        part.entityData.set(STRING_COLOR, primary.entityData.get(STRING_COLOR));
        part.entityData.set(COUNTERWEIGHT, primary.entityData.get(COUNTERWEIGHT));
        float speed = primary.entityData.get(TOP_SPEED);
        part.entityData.set(TOP_SPEED, role == Role.DUPLICATE ? speed * item.duplicateSpeedMultiplier() : speed);
        part.maximumRange = primary.maximumRange;
        part.entityData.set(RANGE, primary.entityData.get(RANGE));
        part.damage = primary.damage;
        part.criticalChance = primary.criticalChance;
        part.knockback = primary.knockback;
        part.setPos(primary.position());
        if (part.isCounterweight()) {
            part.knockback = (primary.knockback + 1) / 2;
            int color = primary.entityData.get(COUNTERWEIGHT);
            part.entityData.set(COUNTERWEIGHT, color == 8 ? 1 + owner.getRandom().nextInt(6) : color);
            part.maximumRange = equipment.string() ? 10.4F : 7.8F;
            part.entityData.set(RANGE, part.maximumRange);
        }

        if (!owner.level().addFreshEntity(part)) {
            part.discard();
            return null;
        }

        return part;
    }

    private static @Nullable YoyoEntity create(ServerPlayer owner, ItemStack weapon, YoyoEquipment equipment) {
        if (!(weapon.getItem() instanceof YoyoItem item)) {
            return null;
        }

        YoyoEntity yoyo = ModEntities.YOYO.get().create(owner.level());
        if (yoyo == null) {
            return null;
        }

        yoyo.setOwner(owner);
        yoyo.entityData.set(WEAPON, weapon.copyWithCount(1));
        float meleeSpeed = (float) owner.getAttributeValue(Attributes.ATTACK_SPEED) / 4;
        float speedFactor = 4 * meleeSpeed / (meleeSpeed + 3);
        yoyo.maximumRange = Math.max(1, equipment.range(item.maximumRange()) * speedFactor);
        yoyo.entityData.set(TOP_SPEED, Math.max(0.1875F, item.topSpeed() * speedFactor));
        yoyo.entityData.set(RANGE, yoyo.maximumRange);
        YoyoEquipment.Appearance appearance = YoyoEquipment.appearance(owner,
                equipment.counterweight() == 7 ? 0xFFE2E48E : 0xFFFFFFFF, equipment.counterweight());
        yoyo.entityData.set(STRING_COLOR, appearance.stringColor());
        yoyo.entityData.set(COUNTERWEIGHT, appearance.counterweight());
        yoyo.setDamage((float) owner.getAttributeValue(LibAttributes.getAttackDamage()));
        yoyo.criticalChance = (float) owner.getAttributeValue(LibAttributes.getCriticalChance()) + item.bonusCriticalChance();
        yoyo.knockback = item.knockback() / 6 + (float) owner.getAttributeValue(Attributes.ATTACK_KNOCKBACK);
        yoyo.setPos(owner.getX(), owner.getY(0.5F), owner.getZ());
        return yoyo;
    }

    private void tickMovement(LivingEntity owner, @Nullable ServerPlayer serverOwner, YoyoItem item) {
        xOld = getX();
        yOld = getY();
        zOld = getZ();
        setXRot(0.0F);
        setYRot(0.0F);
        if (isReturning()) {
            tickReturn(owner, serverOwner);
            return;
        }
        Vec3 destination = getRole() == Role.MAIN ? resolveAim(owner) : companionDestination(owner);
        if (destination == null) return;
        Vec3 offset = destination.subtract(position());
        if (isCounterweight()) {
            setDeltaMovement(offset.scale(0.2));
        } else {
            double speed = entityData.get(TOP_SPEED);
            double distance = offset.length();
            boolean taut = position().distanceTo(owner.getBoundingBox().getCenter()) > entityData.get(RANGE);
            Vec3 desired = offset.normalize().scale(Math.min(distance * 0.5, speed));
            if (taut) setDeltaMovement(desired);
            else if (distance <= 0.3125 + speed / 6)
                setDeltaMovement(getDeltaMovement().scale(0.512));
            else setDeltaMovement(getDeltaMovement().lerp(desired, steering(speed, 1)));
        }

        // 实体命中由扫掠判定统一处理，不能让沿途实体遮住后面的方块碰撞。
        BlockHitResult hit = level().clip(new ClipContext(position(), position().add(getDeltaMovement()), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (hit.getType() != HitResult.Type.MISS && !PortProjectileImpactEvent.onProjectileImpact(this, hit)) {
            hitTargetOrDeflectSelf(hit);
        }

        if (isRemoved()) return;
        checkInsideBlocks();
        Vec3 motion = getDeltaMovement();
        ProjectileUtil.rotateTowardsMovement(this, 0.2F);
        if (isInWater()) {
            for (int i = 0; i < 4; ++i) {
                level().addParticle(ParticleTypes.BUBBLE, getX() - motion.x * 0.25, getY() - motion.y * 0.25, getZ() - motion.z * 0.25, motion.x, motion.y, motion.z);
            }
            setDeltaMovement(motion.scale(0.8));
        }

        Vec3 next = position().add(getDeltaMovement());
        if (serverOwner != null)
            damageTouchingTargets(serverOwner, item, serverOwner.getMainHandItem(), position(), next);
        if (isRemoved()) return;
        setPos(next);
    }

    /// 沿当前速度转向玩家中心。剩余距离不超过一步加 0.625 格时收球，防止越过玩家后反复折返。
    private void tickReturn(LivingEntity owner, @Nullable ServerPlayer serverOwner) {
        Vec3 hand = owner.getBoundingBox().getCenter();
        Vec3 offset = hand.subtract(position());
        double distance = offset.length();
        double speed = entityData.get(TOP_SPEED);
        double reelSpeed = speed * 1.5;
        double stretch = Math.max(0, distance - previousReturnDistance);
        if (isReturnExpired() || distance <= stretch + reelSpeed + 0.625) {
            setDeltaMovement(Vec3.ZERO);
            setPos(hand);
            if (serverOwner != null) discard();
            return;
        }

        Vec3 direction = offset.scale(1 / distance);
        Vec3 motion = getDeltaMovement().lerp(direction.scale(reelSpeed), steering(speed, 0.8));
        // 只补偿玩家飞行拉长的绳段。急转时保留球的横向惯性。
        double inward = motion.dot(direction);
        Vec3 lateral = motion.subtract(direction.scale(inward));
        double step = Mth.clamp(inward, stretch + reelSpeed * 0.5, stretch + reelSpeed);
        double limit = distance - step;
        Vec3 next = direction.scale(limit).subtract(lateral).normalize().scale(limit);
        this.previousReturnDistance = limit;
        setDeltaMovement(offset.subtract(next));
        setPos(hand.subtract(next));
    }

    /// 速度越快，转向时保留的惯性越小。
    private static double steering(double speed, double inertia) {
        double retained = 1 - 3 / Math.max(3, (42 - 8 * speed) * inertia);
        return 1 - retained * retained * retained;
    }

    /// 只吸附准星射线实际穿过的实体，不搜索视野外或附近目标。
    private Vec3 resolveAim(LivingEntity owner) {
        float range = entityData.get(RANGE);
        Vec3 from = owner.getEyePosition();
        Vec3 view = owner.getViewVector(1.0F).normalize();
        Vec3 limit = from.add(view.scale(range));
        BlockHitResult blockHit = level().clip(new ClipContext(from, limit, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        Vec3 to = blockHit.getType() == HitResult.Type.MISS ? limit : blockHit.getLocation();
        AABB search = owner.getBoundingBox().inflate(range);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(level(), owner, from, to, search,
                entity -> TARGETING.canAcquire(owner, entity) && LibEntityUtils.canHit(owner, entity), 0.1F);
        this.noPhysics = false;
        if (hit == null || !TARGETING.canKeep(owner, hit.getEntity()) || !LibEntityUtils.canHit(owner, hit.getEntity())) {
            return to;
        }

        Entity target = hit.getEntity();
        return target.position().add(0.0, target.getBbHeight() * 0.5F, 0.0);
    }

    /// 沿本刻位移扫掠球体。同一生物即使有多个部件被扫到，也只结算一次。
    private void damageTouchingTargets(ServerPlayer owner, YoyoItem item, ItemStack liveWeapon, Vec3 from, Vec3 to) {
        if (damage <= 0) return;
        double radius = isCounterweight() ? 0.3 : item.hitRadius();
        List<Entity> nearby = level().getEntities(this, new AABB(from, to).inflate(radius + getBbWidth() * 0.5), entity -> entity != this);
        if (nearby.isEmpty()) return;
        boolean obstructed = !isDetached() && !isCounterweight() && level().clip(new ClipContext(owner.getEyePosition(), position(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() != HitResult.Type.MISS;
        Set<UUID> hitIdentities = new ObjectOpenHashSet<>();
        for (Entity candidate : nearby) {
            if (!LibEntityUtils.canHit(owner, candidate)) continue;
            AABB targetBox = candidate.getBoundingBox().inflate(radius + getBbWidth() * 0.5);
            if (!targetBox.contains(from) && targetBox.clip(from, to).isEmpty()) continue;
            Entity identity = LibEntityUtils.dedupeIdentity(candidate);
            if (!hitIdentities.add(identity.getUUID())) continue;
            Entity damageRecipient = candidate;
            LivingEntity logicalTarget = LibEntityUtils.logicalLivingTarget(candidate);
            if (logicalTarget == null) continue;
            DamageSource source = LibDamageTypes.of(level(), LibDamageTypes.SWORD_PROJECTILE, this, owner);
            float amount = getDamage() * (isCounterweight() ? 1 : item.hitMultiplier(owner));
            if (obstructed) amount *= 0.75F;
            float hitDamage = amount;
            Immunity immunity = isCounterweight() ? YoyoSession.of(owner) : item.hitImmunity(owner);
            if (!Immunity.hurt(immunity, damageRecipient, logicalTarget, source, hitDamage))
                continue;
            if (knockback > 0.0F) {
                Vec3 origin = isDetached() ? from : owner.position();
                logicalTarget.knockback(getKnockback(), origin.x - logicalTarget.getX(), origin.z - logicalTarget.getZ());
                if (isCounterweight() || isDetached())
                    setDeltaMovement(getDeltaMovement().multiply(0.6, 1.0, 0.6));
            }

            if (!isCounterweight() && !isDetached()) {
                Vec3 away = position().subtract(logicalTarget.getBoundingBox().getCenter()).normalize();
                setDeltaMovement(getDeltaMovement().scale(-0.5).add(away.scale(item.reboundSpeed())));
            }
            if (level() instanceof ServerLevel serverLevel) {
                IPortEnchantmentHelperExtension.doPostAttackEffects(serverLevel, logicalTarget, source);
            }

            owner.setLastHurtMob(logicalTarget);
            if (liveWeapon.getItem() == item)
                liveWeapon.hurtAndBreak(1, owner, EquipmentSlot.MAINHAND);
            if (!isCounterweight()) {
                item.applyHitEffect(this, owner, logicalTarget);
                if (!isDetached() && !isReturning()) {
                    YoyoSession.of(owner).onContact(owner, this, obstructed);
                }
            } else entityData.set(ORBIT_DIRECTION, -entityData.get(ORBIT_DIRECTION));
            if (!isDetached() && liveWeapon.isEmpty()) {
                beginReturn();
                break;
            }
            if (isDetached()) {
                if (isCounterweight() || --remainingBounces == 0) {
                    discard();
                    break;
                }

                Vec3 bounce = getDeltaMovement().scale(0.2).add(0,
                        Mth.lerp(random.nextDouble(), DETACHED_HIT_LIFT_MIN, DETACHED_HIT_LIFT_MAX), 0);
                setDeltaMovement(bounce.x, Math.min(DETACHED_MAX_SPEED, bounce.y), bounce.z);
                hasImpulse = true;
            }
        }
    }

    private @Nullable Vec3 companionDestination(LivingEntity owner) {
        Entity primary = level().getEntity(entityData.get(PRIMARY_ID));
        if (!(primary instanceof YoyoEntity main) || main.isRemoved() || main.isReturning() || main.isDetached() || main.getOwner() != owner) {
            if (!level().isClientSide) beginReturn();
            return null;
        }

        this.orbitAngle += (isCounterweight() ? 0.15 : 0.6) * entityData.get(ORBIT_DIRECTION);
        double angle = orbitAngle + (getRole() == Role.SECOND_COUNTERWEIGHT ? Math.PI : 0);
        Vec3 sideways = owner.getLookAngle().cross(new Vec3(0, 1, 0)).normalize();
        if (sideways.lengthSqr() < 0.01) sideways = new Vec3(1, 0, 0);
        Vec3 center = isCounterweight() ? owner.position().add(0, owner.getBbHeight() * 0.5, 0) : main.position();
        double radius = isCounterweight() ? Math.min(entityData.get(RANGE), main.distanceTo(owner)) : 0.8;
        Vec3 destination = isCounterweight()
                ? center.add(Math.cos(angle) * radius, 0.35 * Math.sin(angle * 2), Math.sin(angle) * radius)
                : center.add(sideways.scale(Math.cos(angle) * radius)).add(0, Math.sin(angle) * radius, 0);
        Vec3 offset = destination.subtract(owner.getEyePosition());
        float range = entityData.get(RANGE);
        return offset.lengthSqr() > range * range ? owner.getEyePosition().add(offset.normalize().scale(range)) : destination;
    }

    /// 脱线球使用完整包围盒碰撞：上下表面反弹，低速落地后滚动，侧面碰撞销毁。
    private void tickDetached(LivingEntity owner, @Nullable ServerPlayer serverOwner, YoyoItem item) {
        Vec3 from = position();
        Vec3 motion = getDeltaMovement().add(0, -DETACHED_GRAVITY, 0);
        double speed = motion.length();
        if (speed > DETACHED_MAX_SPEED) {
            motion = motion.scale(DETACHED_MAX_SPEED / speed);
        } else if (motion.y >= -DETACHED_ROLL_FALL_SPEED) {
            Vec3 horizontal = motion.multiply(1, 0, 1);
            if (horizontal.lengthSqr() < 1.0E-8) {
                horizontal = position().subtract(owner.position()).multiply(1, 0, 1);
                if (horizontal.lengthSqr() < 1.0E-8)
                    horizontal = owner.getLookAngle().multiply(1, 0, 1);
                if (horizontal.lengthSqr() < 1.0E-8) horizontal = new Vec3(0, 0, 1);
                horizontal = horizontal.normalize().scale(DETACHED_ROLL_ACCELERATION);
            } else if (horizontal.length() < DETACHED_MAX_SPEED) {
                horizontal = horizontal.normalize().scale(Math.min(DETACHED_MAX_SPEED,
                        horizontal.length() + DETACHED_ROLL_ACCELERATION));
            }
            motion = new Vec3(horizontal.x, motion.y, horizontal.z);
        }
        setDeltaMovement(motion);
        move(MoverType.SELF, motion);
        if (horizontalCollision) {
            if (serverOwner != null) discard();
            return;
        }
        if (verticalCollision) {
            double bounce = Math.abs(motion.y) > DETACHED_BLOCK_BOUNCE_SPEED
                    ? -motion.y * DETACHED_BLOCK_RESTITUTION : 0;
            motion = new Vec3(motion.x, bounce, motion.z);
        }
        setDeltaMovement(motion);
        if (serverOwner != null)
            damageTouchingTargets(serverOwner, item, ItemStack.EMPTY, from, position());
    }

    public enum Role {
        MAIN,
        DUPLICATE,
        COUNTERWEIGHT,
        SECOND_COUNTERWEIGHT
    }
}
