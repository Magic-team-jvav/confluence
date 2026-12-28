package org.confluence.mod.common.entity.flail;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;
import org.confluence.lib.common.LibAttributes;
import org.confluence.lib.common.LibDamageTypes;
import org.confluence.lib.common.LibEffects;
import org.confluence.lib.util.LibEntityUtils;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.attachment.FlailSession;
import org.confluence.mod.common.enchantment.TurbineEnchantment;
import org.confluence.mod.common.init.item.FlailItems;
import org.confluence.mod.common.item.flail.BaseFlailItem;
import org.confluence.mod.common.item.flail.BaseFlailItem.Parameters;
import org.confluence.mod.mixed.Immunity;
import org.confluence.mod.util.HandPositionUtils;
import org.confluence.mod.util.PlayerUtils;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4x3f;
import org.joml.Vector3f;
import org.mesdag.particlestorm.ParticleStorm;
import org.mesdag.particlestorm.data.molang.MolangExp;
import org.mesdag.particlestorm.network.EmitterCreationPacketS2C;
import org.mesdag.particlestorm.particle.MolangParticleEngine;
import org.mesdag.particlestorm.particle.ParticleEmitter;
import org.mesdag.portlib.wrapper.common.extensions.IPortEnchantmentHelperExtension;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.Comparator;

/// 链球有旋转、投出、停留和收回四个阶段。怪物持球动作由子类处理。
public class BaseFlailEntity extends Projectile implements Immunity, GeoEntity {
    public static final int PHASE_SPIN = 0;
    public static final int PHASE_THROWN = 1;
    public static final int PHASE_STAY = 2;
    public static final int PHASE_RETRACT = 3;

    private static final float SUNFURY_EXPLOSION_RADIUS = 2.5F;

    private static final EntityDataAccessor<Integer> DATA_PHASE =
            SynchedEntityData.defineId(BaseFlailEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_SPIN_ANGLE =
            SynchedEntityData.defineId(BaseFlailEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DATA_LAUNCH_MODE =
            SynchedEntityData.defineId(BaseFlailEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_HIT_EFFECT_ENABLED =
            SynchedEntityData.defineId(BaseFlailEntity.class, EntityDataSerializers.BOOLEAN);

    private static final EntityDataAccessor<ItemStack> DATA_WEAPON =
            SynchedEntityData.defineId(BaseFlailEntity.class, EntityDataSerializers.ITEM_STACK);

    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
    public float spinAngle;
    private float previousSpinAngle;
    private int lastSunfuryImpactTick = -3;
    private boolean playerDropped;
    private int spinTickCounter;
    private @Nullable ParticleEmitter flameEmitter;

    public BaseFlailEntity(EntityType<? extends BaseFlailEntity> entityType, Level level) {
        super(entityType, level);
        setNoGravity(true);
    }

    public int getSpinTickCounter() {
        return spinTickCounter;
    }

    public float getSpinAngle(float partialTick) {
        return Mth.lerp(partialTick, previousSpinAngle, spinAngle);
    }

    /// 保存这次投出的武器和模式，客户端无需从持有人的当前装备反推链球外观。
    public void init(Player owner, ItemStack stack, BaseFlailItem item) {
        setOwner(owner);
        entityData.set(DATA_WEAPON, stack.copyWithCount(1));
        setLaunchMode(item.parameters().behavior().launchMode() || item.isProjectileMode(stack));
        if (startsLaunched()) {
            launch(owner);
        } else {
            Vec3 palm = HandPositionUtils.getPalmPosition(owner, 1.0F);
            setPos(palm.x, palm.y - getBbHeight() * 0.5, palm.z);
        }
    }

    public ItemStack getWeapon() {
        return entityData.get(DATA_WEAPON);
    }

    /// 每个实体独立保存命中效果开关，新创建的链锤默认开启。
    public boolean isHitEffectEnabled() {
        return entityData.get(DATA_HIT_EFFECT_ENABLED);
    }

    /// 火焰粒子和链条受热颜色共用同步后的熄灭状态。
    public boolean isBurningFlail() {
        ItemStack weapon = getWeapon();
        return isHitEffectEnabled() && (weapon.is(FlailItems.FLAMING_MACE.get()) || weapon.is(FlailItems.SUNFURY.get()));
    }

    public void setHitEffectEnabled(boolean enabled) {
        entityData.set(DATA_HIT_EFFECT_ENABLED, enabled);
    }

    public @Nullable ResourceLocation getBallTexture() {
        if (getWeapon().getItem() instanceof BaseFlailItem item) {
            return item.getFlailTexture(this);
        }
        Parameters parameters = parameters();
        return parameters == null ? null : parameters.ballTexture();
    }

    public int getPhase() {
        return entityData.get(DATA_PHASE);
    }

    public void setPhase(int phase) {
        int previous = entityData.get(DATA_PHASE);
        entityData.set(DATA_PHASE, phase);
        if (phase == PHASE_THROWN) {
            this.playerDropped = false;
        }
        if (!level().isClientSide() && previous == PHASE_THROWN && phase == PHASE_RETRACT && getOwner() instanceof Player player) {
            Parameters parameters = parameters();
            if (parameters != null) {
                onThrownToRetract(player, parameters);
            }
        }
    }

    public float getSyncedSpinAngle() {
        return entityData.get(DATA_SPIN_ANGLE);
    }

    public boolean isLaunchMode() {
        return entityData.get(DATA_LAUNCH_MODE);
    }

    public void setLaunchMode(boolean launchMode) {
        entityData.set(DATA_LAUNCH_MODE, launchMode);
    }

    @Nullable
    public Parameters parameters() {
        return getWeapon().getItem() instanceof BaseFlailItem item ? item.parameters() : null;
    }

    /// 链球绕持有者的横向轴旋转。
    public Vector3f getSpinAxis() {
        Entity owner = getOwner();
        if (owner == null) {
            return new Vector3f(0, 0, 1);
        }
        float yawRad = (float) Math.toRadians(owner.getYRot());
        return new Vector3f(-(float) Math.sin(yawRad), 0, (float) Math.cos(yawRad));
    }

    @Override
    public void tick() {
        Entity owner = getOwner();
        if (!level().isClientSide() && (owner == null || owner.isRemoved() || !validOwner(owner))) {
            discard();
            return;
        }
        super.tick();
        if (isRemoved() || !(owner instanceof LivingEntity wielder)) {
            return;
        }
        Parameters parameters = parameters();
        if (parameters == null) {
            return;
        }
        double limit = parameters.maxDistance();
        // 换维度或远距离传送后，在位移和命中之前清理，给正常收回保留余量。
        if (!level().isClientSide() && distanceToSqr(wielder) > Mth.square(Math.max(40.0, limit + 16.0))) {
            discard();
            return;
        }
        int phase = getPhase();
        this.previousSpinAngle = spinAngle;
        if (phase != PHASE_SPIN) {
            this.spinTickCounter = 0;
        }
        if (wielder instanceof Player player) {
            tickItemBehavior(player);
        }

        Vec3 from = getBoundingBox().getCenter();
        this.noPhysics = false;
        BlockHitResult blockHit = tickMotion(wielder, parameters, phase);
        if (isRemoved()) {
            return;
        }
        if (level().isClientSide()) {
            if (phase == PHASE_SPIN && wielder instanceof Player player) {
                FlailSession.of(player).trackClient(this);
            }
            tickBurningParticles();
            return;
        }

        entityData.set(DATA_SPIN_ANGLE, spinAngle);
        if (wielder instanceof ServerPlayer player) {
            tickItemBehavior(player);
            // 只结算实际走过的这一段。贴身收回、低速换阶段和回收卡墙后的纠偏不造成额外命中。
            boolean corrected = phase == PHASE_RETRACT && (horizontalCollision || verticalCollision);
            if (phase == getPhase() && !corrected) {
                doCollisionCheck(player, phase, parameters, from);
            }
        } else if (wielder instanceof Mob mob) {
            checkMobHit(mob);
        }
        // 先命中敌怪就收回的链球不能再触发它身后的方块冲击。
        if (blockHit != null && getPhase() == PHASE_THROWN) {
            hitWall(wielder, parameters, blockHit);
        }
        if (getPhase() != PHASE_RETRACT && distanceToSqr(wielder) > limit * limit) {
            finishThrow(false);
        }
        if (wielder instanceof ServerPlayer player) {
            tickSpecialBehavior(player, parameters, getPhase());
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        if (level().isClientSide()) {
            removeBurningParticles();
        }
        if (getOwner() instanceof Player player) {
            FlailSession.of(player).onRemoved(this);
        }
        super.remove(reason);
    }

    /// 旋转中心、回收终点和链条渲染共用持握点。
    public Vec3 handPosition(LivingEntity wielder, float partialTick, @Nullable Vec3 offset) {
        return wielder instanceof Player player ? HandPositionUtils.getPalmPosition(player, partialTick, offset) : wielder.getEyePosition(partialTick);
    }

    /// 返回链锤头部是否按泰拉瑞亚原始平面精灵绘制。
    public boolean usesSpriteHead() {
        return false;
    }

    /// 从手掌位置沿视线投出，投出速度使用本次旋转积累的涡轮加成。
    public void launch(Player player) {
        Parameters parameters = parameters();
        if (parameters == null) {
            return;
        }

        setPhase(PHASE_THROWN);

        Vec3 look = player.getViewVector(1.0F);
        Vec3 palm = HandPositionUtils.getPalmPosition(player, 1.0F);
        setPos(palm.x, palm.y - getBbHeight() * 0.5, palm.z);
        Vec3 eye = player.getEyePosition(1.0F);
        Vec3 launchDirection = look.scale(parameters.maxDistance()).add(eye.subtract(palm)).normalize();
        faceDirection(launchDirection);

        // 涡轮附魔：旋转越久投出越快
        float velocity = parameters.getVelocity(player) * (1.0F + TurbineEnchantment.getBonus(player, spinTickCounter));
        setDeltaMovement(launchDirection.scale(velocity));

        // 物品扩展点：投出瞬间的附属效果（如风锚在链球位置召唤痛苦飓风）
        if (getWeapon().getItem() instanceof BaseFlailItem flailItem) {
            flailItem.onFlailLaunch(player, this);
        }
    }

    /// 再按主动作键，普通链球停留至松手，直接发射型立即收回。
    public void playerDrop() {
        if (startsLaunched()) {
            forceRetract();
            return;
        }
        finishThrow(true);
        Vec3 motion = getDeltaMovement();
        setDeltaMovement(motion.scale(0.15));
        this.playerDropped = true;
    }

    public void forceRetract() {
        setPhase(PHASE_RETRACT);
        this.playerDropped = false;
    }

    @Override
    public Type confluence$getImmunityType() {
        return Type.LOCAL;
    }

    @Override
    public int confluence$getImmunityDuration(DamageSource damageSource) {
        if (getPhase() == PHASE_THROWN) {
            return 3;
        }
        float bonus = getOwner() instanceof Player player ? TurbineEnchantment.getBonus(player, spinTickCounter) : 0;
        return (int) Math.max(4, 8 / (1.0F + bonus));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animationCache;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_PHASE, PHASE_SPIN);
        this.entityData.define(DATA_WEAPON, ItemStack.EMPTY);
        this.entityData.define(DATA_SPIN_ANGLE, 0.0F);
        this.entityData.define(DATA_LAUNCH_MODE, false);
        this.entityData.define(DATA_HIT_EFFECT_ENABLED, true);
    }

    /// 位移先截断到障碍物，返回投出途中命中的方块，其他阶段或未撞墙时返回 null。
    protected @Nullable BlockHitResult tickMotion(LivingEntity wielder, Parameters parameters, int phase) {
        switch (phase) {
            case PHASE_SPIN -> tickSpin(wielder, parameters);
            case PHASE_THROWN -> {
                return tickThrown();
            }
            case PHASE_STAY -> tickStay(parameters);
            case PHASE_RETRACT -> tickRetract(wielder, parameters);
        }
        return null;
    }

    protected boolean validOwner(Entity owner) {
        return owner instanceof Player player && PlayerUtils.canControlWeapon(player) && FlailSession.of(player).owns(player, this);
    }

    protected void checkMobHit(Mob owner) {
    }

    protected double spinRadius(Parameters parameters) {
        return parameters.spinRadius();
    }

    protected void finishRetraction(LivingEntity wielder) {
        discard();
    }

    /// 直接发射型创建时跳过旋转阶段。
    protected boolean startsLaunched() {
        return isLaunchMode();
    }

    /// 返回投出阶段每 tick 额外施加的重力。
    protected double getThrownGravity() {
        return 0.0;
    }

    /// 按指定方向同步实体朝向。
    ///
    /// 渲染器会根据实体朝向决定球体姿态。旋转、投出和收回阶段都维护朝向后，
    /// 连枷不会再因为服务端位置变化而出现球体横躺、正反面乱跳或链条接到模型侧面的错觉。
    protected final void faceDirection(Vec3 direction) {
        if (direction.lengthSqr() < 1.0E-7) {
            return;
        }
        double horizontal = Math.sqrt(direction.x * direction.x + direction.z * direction.z);
        setYRot((float) Math.toDegrees(Math.atan2(-direction.x, direction.z)));
        setXRot((float) Math.toDegrees(Math.atan2(-direction.y, horizontal)));
    }

    /// 在共享移动、碰撞和状态转换完成后执行具体武器行为。
    ///
    /// 特殊链锤只需覆盖此扩展点发射附属弹幕；普通链锤保持空实现。
    protected void tickSpecialBehavior(Player player, Parameters parameters, int phase) {
    }

    /// 直接发射型链锤撞击方块时的扩展点。
    protected void onLaunchedBlockImpact(Player player, Parameters parameters, BlockHitResult hit) {
        if (getWeapon().is(FlailItems.GOLEM_FIST.get())) {
            triggerGolemFistShockwave(player, parameters, null);
        }
    }

    /// 直接发射型链锤命中实体时的扩展点。
    protected void onLaunchedEntityImpact(Player player, Parameters parameters, Entity target) {
        if (!getWeapon().is(FlailItems.GOLEM_FIST.get())) {
            return;
        }
        applyGolemFistConfusion(target);
        triggerGolemFistShockwave(player, parameters, target);
    }

    /// 服务端仅在投出达到射程或玩家主动垂落时调用，保留转换前的速度。
    protected void onThrowFinished(Player player, boolean dropped) {
    }

    /// 投出阶段首次进入收回阶段时的扩展点。
    protected void onThrownToRetract(Player player, Parameters parameters) {
    }

    private void tickItemBehavior(Player player) {
        if (!level().isClientSide() && getWeapon().getItem() instanceof BaseFlailItem item) {
            item.onFlailTick(player, this);
        }
    }

    private void tickBurningParticles() {
        if (!isBurningFlail()) {
            removeBurningParticles();
            return;
        }
        if (flameEmitter == null || flameEmitter.isRemoved()) {
            float radius = Math.max(getBbWidth(), getBbHeight()) * 0.55F;
            this.flameEmitter = new ParticleEmitter(level(), getBoundingBox().getCenter(), Confluence.asResource("ball_of_fire_trail"),
                    new MolangExp("variable.flail_head_radius", radius));
            flameEmitter.attachEntity(this);
            flameEmitter.setLocalSpace(new Matrix4x3f().setTranslation(0, getBbHeight() * 0.5F, 0));
            MolangParticleEngine.INSTANCE.addEmitter(flameEmitter);
        }
    }

    private void removeBurningParticles() {
        if (flameEmitter != null) {
            flameEmitter.remove();
            this.flameEmitter = null;
        }
    }

    /// 同步爆炸视听效果，并独立结算面板三分之一伤害，避免与链球直击共用无敌帧。
    private void triggerSunfuryExplosion(Vec3 position) {
        if (!(level() instanceof ServerLevel server) || !isHitEffectEnabled()
                || !(getOwner() instanceof Player player)
                || !getWeapon().is(FlailItems.SUNFURY.get())
                || tickCount - lastSunfuryImpactTick < 3
        ) {
            return;
        }
        this.lastSunfuryImpactTick = tickCount;
        EmitterCreationPacketS2C packet = new EmitterCreationPacketS2C(
                Confluence.asResource("bomb_spark"), position.toVector3f(),
                new MolangExp("variable.radius", SUNFURY_EXPLOSION_RADIUS), -1);
        ParticleStorm.CHANNEL.send(PacketDistributor.TRACKING_CHUNK.with(() -> server.getChunkAt(blockPosition())), packet);
        server.playSound(null, position.x, position.y, position.z,
                SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 0.6F, 1.2F);

        float damage = (float) player.getAttributeValue(LibAttributes.getAttackDamage()) / 3.0F;
        DamageSource source = LibDamageTypes.of(server, LibDamageTypes.SWORD_PROJECTILE, this, player);
        Immunity explosionHit = new Immunity() {
            @Override
            public Type confluence$getImmunityType() {
                return Type.LOCAL;
            }

            @Override
            public int confluence$getImmunityDuration(DamageSource source) {
                return 0;
            }
        };
        AABB area = new AABB(position, position).inflate(SUNFURY_EXPLOSION_RADIUS);
        for (Entity target : LibEntityUtils.areaTargets(server, this, area,
                entity -> LibEntityUtils.canHit(player, entity)
                        && entity.getBoundingBox().distanceToSqr(position) <= SUNFURY_EXPLOSION_RADIUS * SUNFURY_EXPLOSION_RADIUS)) {
            LivingEntity living = LibEntityUtils.logicalLivingTarget(target);
            if (living != null) {
                // 只结算爆炸伤害，不再次调用链球命中回调。
                Immunity.hurt(explosionHit, target, living, source, damage);
            }
        }
    }

    private void tickSpin(LivingEntity wielder, Parameters parameters) {
        this.noPhysics = true;
        setNoGravity(true);
        // 默认 SPIN：绕玩家肩部，在玩家面朝方向的竖直平面内圆周运动
        this.spinTickCounter++;
        if (level().isClientSide()) {
            this.spinAngle = getSyncedSpinAngle();
        } else {
            float turbineBonus = wielder instanceof Player user ? TurbineEnchantment.getBonus(user, spinTickCounter) : 0;
            this.spinAngle += parameters.getSpinSpeed(wielder) * (1.0F + turbineBonus);
        }
        Vec3 pivot = handPosition(wielder, 1.0F, new Vec3(0.25, 0.25, -0.2));
        float yawRad = (float) Math.toRadians(wielder.yBodyRot);
        float cosYaw = (float) Math.cos(yawRad);
        float sinYaw = (float) Math.sin(yawRad);
        double r = spinRadius(parameters);
        double localY = r * Math.sin(spinAngle);
        double localZ = r * Math.cos(spinAngle);
        // MC 坐标系：forward = (-sin(yaw), 0, cos(yaw))
        double x = pivot.x - localZ * sinYaw;
        double y = pivot.y + localY;
        double z = pivot.z + localZ * cosYaw;
        Vec3 targetPos = new Vec3(x, y - getBbHeight() * 0.5, z);
        Vec3 toTarget = targetPos.subtract(position());
        double distance = toTarget.length();
        if (distance > 1.0E-7) {
            double maxOrbitalSpeed = r * parameters.getSpinSpeed(wielder) * 1.5;
            double speed = Math.min(distance * 0.8, maxOrbitalSpeed + 0.5);
            setDeltaMovement(toTarget.normalize().scale(speed));
            move(MoverType.SELF, getDeltaMovement());
        }
        setDeltaMovement(Vec3.ZERO);
        faceDirection(new Vec3(sinYaw * Math.sin(spinAngle), Math.cos(spinAngle), -cosYaw * Math.sin(spinAngle)));
    }

    private void finishThrow(boolean dropped) {
        if (!level().isClientSide() && getPhase() == PHASE_THROWN && getOwner() instanceof Player player) {
            onThrowFinished(player, dropped);
        }
        setPhase(dropped ? PHASE_STAY : PHASE_RETRACT);
    }

    private @Nullable BlockHitResult tickThrown() {
        Vec3 motion = getDeltaMovement().add(0.0, -getThrownGravity(), 0.0);
        if (motion.lengthSqr() < 0.1) {
            if (!level().isClientSide()) {
                setPhase(PHASE_RETRACT);
            }
            return null;
        }

        faceDirection(motion);
        Vec3 from = getBoundingBox().getCenter();
        Vec3 to = from.add(motion);
        BlockHitResult hit = level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        boolean clipped = hit.getType() == HitResult.Type.BLOCK;
        move(MoverType.SELF, clipped ? hit.getLocation().subtract(from) : motion);
        // move 会清掉受阻轴的速度，反弹要用入射速度。
        setDeltaMovement(motion);
        if (clipped) {
            return hit;
        }
        if (horizontalCollision || verticalCollision) {
            // 球头边缘擦到方块而中心射线没有命中时，按实际受阻方向计算碰撞面。
            Vec3 center = getBoundingBox().getCenter();
            Vec3 blocked = center.subtract(to);
            Direction face = Direction.getNearest(blocked.x, blocked.y, blocked.z);
            Vec3 contact = center.subtract(Vec3.atLowerCornerOf(face.getNormal()).scale(getBbWidth() * 0.5));
            return new BlockHitResult(contact, face, BlockPos.containing(contact.relative(face.getOpposite(), 1.0E-5)), false);
        }
        return null;
    }

    private void hitWall(LivingEntity wielder, Parameters parameters, BlockHitResult hit) {
        triggerSunfuryExplosion(hit.getLocation());
        if (startsLaunched()) {
            if (wielder instanceof Player player) {
                onLaunchedBlockImpact(player, parameters, hit);
            }
            setPhase(PHASE_RETRACT);
            return;
        }

        // 普通链球只反弹一次，保留登记的速度比例，余速不足时直接收回。
        Vec3 normal = Vec3.atLowerCornerOf(hit.getDirection().getNormal());
        Vec3 motion = getDeltaMovement();
        double dot = motion.dot(normal);
        if (dot < 0) {
            motion = motion.subtract(normal.scale(2.0 * dot));
        }
        motion = motion.scale(parameters.bounceFactor());
        setDeltaMovement(motion);
        setPhase(motion.lengthSqr() < 0.1 ? PHASE_RETRACT : PHASE_STAY);
    }

    private void tickStay(Parameters parameters) {
        setNoGravity(true);
        // 手动施加重力并使用 move() 进行碰撞位移
        Vec3 motion = getDeltaMovement().add(0, -parameters.gravity(), 0);
        setDeltaMovement(motion);

        // 速度过低 收回（仅服务端判断，玩家主动丢出时不收回）
        if (!level().isClientSide() && !playerDropped && getDeltaMovement().lengthSqr() < 0.1) {
            setPhase(PHASE_RETRACT);
            return;
        }
        boolean wasHorizontalCollision = horizontalCollision;
        boolean wasVerticalCollision = verticalCollision;
        move(MoverType.SELF, motion);
        if ((horizontalCollision && !wasHorizontalCollision) || (verticalCollision && !wasVerticalCollision)) {
            triggerSunfuryExplosion(getBoundingBox().getCenter());
        }

        // 着地时清零垂直速度 + 施加水平摩擦，防止重力累积导致永不收回
        if (onGround()) {
            Vec3 vel = getDeltaMovement();
            setDeltaMovement(new Vec3(vel.x * 0.5, 0.0, vel.z * 0.5));
        }
    }

    private void tickRetract(LivingEntity wielder, Parameters parameters) {
        setNoGravity(true);
        Vec3 target = handPosition(wielder, 1.0F, null);
        Vec3 toOwner = target.subtract(position());
        double distance = toOwner.length();
        if (distance < 1.0) {
            if (!level().isClientSide()) {
                finishRetraction(wielder);
            }
            return;
        }
        Vec3 dir = toOwner.scale(1.0 / distance);
        Vec3 motion = dir.scale(Math.min(parameters.retractSpeed(), distance));
        faceDirection(motion);
        setDeltaMovement(motion);
        move(MoverType.SELF, motion);

        // 卡墙时瞬移绕过方块，同时避免高速回收跨过玩家后往返振荡。
        if (horizontalCollision || verticalCollision) {
            triggerSunfuryExplosion(getBoundingBox().getCenter());
            setPos(position().add(dir.scale(Math.min(parameters.retractSpeed() * 2.0, distance))));
        }
    }

    private void doCollisionCheck(ServerPlayer player, int phase, Parameters parameters, Vec3 from) {
        float multiplier = switch (phase) {
            case PHASE_SPIN -> 0.6F;
            case PHASE_THROWN, PHASE_RETRACT -> 1.0F;
            case PHASE_STAY -> 0.5F;
            default -> 0.0F;
        };
        if (multiplier <= 0 || !(getWeapon().getItem() instanceof BaseFlailItem item)) {
            return;
        }

        // 先筛出这一刻实际掠过的部件，再由 areaTargets 对同一生物去重。
        Vec3 to = getBoundingBox().getCenter();
        double radius = getBbWidth() * 0.5 + 0.5;
        var targets = LibEntityUtils.areaTargets(level(), this, new AABB(from, to).inflate(radius), target ->
                LibEntityUtils.canHit(player, target) && contactDistance(target, from, to, radius) < Double.POSITIVE_INFINITY
        );
        if (targets.isEmpty()) {
            return;
        }
        if (targets.size() > 1) {
            targets.sort(Comparator.comparingDouble(target -> contactDistance(target, from, to, radius)));
        }

        float damage = (float) player.getAttributeValue(LibAttributes.getAttackDamage()) * multiplier;
        damage *= 1.0F + TurbineEnchantment.getBonus(player, spinTickCounter);
        if (isLaunchMode()) {
            damage *= item.getLaunchDamageRatio(getWeapon());
        }
        DamageSource source = LibDamageTypes.of(level(), LibDamageTypes.SWORD_PROJECTILE, this, player);
        boolean hit = false;
        LivingEntity firstHit = null;
        for (Entity target : targets) {
            LivingEntity immunityTarget = LibEntityUtils.logicalLivingTarget(target);
            if (immunityTarget == null || !Immunity.hurt(this, target, immunityTarget, source, damage)) {
                continue;
            }
            LivingEntity living = LibEntityUtils.effectTarget(target);
            if (firstHit == null) {
                firstHit = living;
            }
            hit = true;
            LibEntityUtils.knockBackA2B(this, LibEntityUtils.encounterOwner(target), parameters.behavior().knockback(), 0.15F);
            if (living != null && isHitEffectEnabled()) {
                item.onFlailHit(player, living, this);
            }
            IPortEnchantmentHelperExtension.doPostAttackEffects(player.serverLevel(), immunityTarget, source);
            if (phase == PHASE_THROWN && startsLaunched()) {
                onLaunchedEntityImpact(player, parameters, target);
                if (parameters.behavior().retractOnHitEntity()) {
                    setPhase(PHASE_RETRACT);
                    break;
                }
            }
        }
        if (hit) {
            triggerSunfuryExplosion(to);
        }
        if (firstHit != null) {
            FlailSession.of(player).tryWindBurst(player, firstHit, source);
        }
    }

    private static double contactDistance(Entity target, Vec3 from, Vec3 to, double radius) {
        AABB box = target.getBoundingBox().inflate(radius);
        if (box.contains(from)) {
            return 0;
        }
        Vec3 hit = box.clip(from, to).orElse(null);
        return hit == null ? Double.POSITIVE_INFINITY : from.distanceToSqr(hit);
    }

    private void triggerGolemFistShockwave(Player player, Parameters parameters, @Nullable Entity excluded) {
        if (position().distanceTo(player.position()) <= 9.375) {
            return;
        }

        float damage = (float) player.getAttributeValue(LibAttributes.getAttackDamage());
        DamageSource source = LibDamageTypes.of(level(), LibDamageTypes.SWORD_PROJECTILE, this, player);
        double inflate = Math.max(0.5, (12.5 - getBbWidth()) * 0.5);
        AABB area = getBoundingBox().inflate(inflate);
        for (Entity target : LibEntityUtils.areaTargets(level(), this, area,
                entity -> LibEntityUtils.canHit(player, entity)
                        && (excluded == null || LibEntityUtils.dedupeIdentity(entity) != LibEntityUtils.dedupeIdentity(excluded)))) {
            if (target.hurt(source, damage)) {
                LibEntityUtils.knockBackA2B(this, LibEntityUtils.encounterOwner(target), parameters.behavior().knockback(), 0.15F);
                applyGolemFistConfusion(target);
            }
        }

        level().playSound(null, blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.0F, 1.25F);
        if (level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(
                    new BlockParticleOption(ParticleTypes.BLOCK, Blocks.COBBLESTONE.defaultBlockState()),
                    getX(), getY() + 0.5, getZ(), 60, 4.0, 0.5, 4.0, 0.2);
        }
    }

    private void applyGolemFistConfusion(Entity rawTarget) {
        LivingEntity target = LibEntityUtils.effectTarget(rawTarget);
        if (target != null && target.getRandom1211().nextFloat() < 1.0F / 3.0F) {
            target.addEffect(new MobEffectInstance(LibEffects.CONFUSED.get(), 40));
        }
    }
}
