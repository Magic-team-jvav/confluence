package org.confluence.mod.common.entity.boss;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.confluence.lib.util.LibDateUtils;
import org.confluence.mod.common.data.saved.KillBoard;
import org.confluence.mod.common.entity.ai.bt.BTNode;
import org.confluence.mod.common.entity.ai.bt.BTRoot;
import org.confluence.mod.common.entity.ai.bt.leaf.WaitAction;
import org.confluence.mod.common.entity.monster.CreatureAttributeBuilder;
import org.confluence.mod.common.entity.projectile.SkeletronSkullProjectile;
import org.confluence.mod.common.init.ModSoundEvents;
import org.confluence.mod.common.init.entity.BossEntities;
import org.confluence.mod.common.init.entity.ModEntities;
import org.confluence.mod.common.item.common.TreasureBagItem;
import org.confluence.mod.network.s2c.BossBarSyncPacketS2C.Health;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.List;

/// 双手按槽位重建，头部记录每只手的剩余生命和摧毁状态。
public class Skeletron extends BaseBoss {
    /// 非旋转阶段相对目标脚部的悬浮高度，单位格。
    private static final double FLOAT_HEIGHT_ABOVE_TARGET = 7.0D;
    /// 悬停站位相对目标的水平偏移，单位格。
    private static final double FLOAT_HORIZONTAL_DISTANCE = 6.0D;
    /// 两个低位分别代表左、右手；两位均置一表示双手都已被摧毁。
    private static final int ALL_HANDS_DESTROYED = 0b11;

    /// 丢失目标后每刻保留的速度比例。
    private static final double CHASE_MOMENTUM = 0.85D;
    private static final String DESTROYED_HANDS_TAG = "DestroyedHands";
    private static final String PHASE_TWO_TAG = "PhaseTwo";
    private static final String HAND_HEALTH_TAG = "HandHealth";
    private static final String HAND_MAX_HEALTH_TAG = "HandMaxHealth";
    private static final String INITIAL_ROAR_PLAYED_TAG = "InitialRoarPlayed";
    private static final EntityDataAccessor<Boolean> DATA_SPINNING = SynchedEntityData.defineId(Skeletron.class, EntityDataSerializers.BOOLEAN);

    private final Balance balance = bossBalance(Balance.class);
    private final float[] handHealth = new float[2];
    private CombatState appliedCombatState;

    private SkeletronHand leftHand;
    private SkeletronHand rightHand;
    private boolean phase2;
    private int destroyedHands;
    private int stateTicks;
    private int skullTicks;
    private float handMaxHealth;
    private boolean initialRoarPlayed;
    private boolean restoringSavedState;
    private int lastRoarTick = Integer.MIN_VALUE;

    public Skeletron(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        setDiscardFriction(true);
        setNoGravity(true);
        this.noPhysics = true;
        this.xpReward = 2000;
        this.handMaxHealth = registeredHandMaxHealth();
        Arrays.fill(handHealth, handMaxHealth);
    }

    private void updateStateAttributes(CombatState state) {
        if (appliedCombatState != null && appliedCombatState != state) {
            setSpecialState(appliedCombatState, false);
        }
        this.appliedCombatState = state;
        setSpecialState(state, true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_SPINNING, false);
    }

    @Override
    protected BossEvent.BossBarColor getBossBarColor() {
        return BossEvent.BossBarColor.WHITE;
    }

    // === BT ===
    @Override
    protected BTRoot createBT() {
        return new BTRoot() {
            @Override
            protected BTNode createTree() {
                return new WaitAction(20);
            }
        };
    }

    @Override
    public void tick() {
        if (!level().isClientSide) {
            synchronizeHandStats();
        }
        super.tick();
        if (!isAlive() || level().isClientSide) {
            return;
        }

        if (!initialRoarPlayed) {
            this.initialRoarPlayed = true;
            playRoarOnce();
        }

        LivingEntity target = getTarget();

        ensureHands();
        updatePhaseTwo();

        if (target == null || !target.isAlive()) {
            this.stateTicks = 0;
            this.skullTicks = 0;
            setSpinning(false);
            updateStateAttributes(CombatState.FLOATING);
            setDeltaMovement(getDeltaMovement().scale(CHASE_MOMENTUM));
            LivingEntity observer = findVisualObserver();
            if (observer != null) faceCombatPosition(observer.getEyePosition(), 30.0F, 30.0F);
            this.restoringSavedState = false;
            return;
        }

        boolean enraged = LibDateUtils.isDay(level());
        CombatState state = isSpinning() ? CombatState.SPINNING : CombatState.FLOATING;
        if (enraged) {
            state = CombatState.ENRAGED;
            this.stateTicks = 0;
        } else if (stateTicks >= stateParameters(state).duration()) {
            state = isSpinning() ? CombatState.FLOATING : CombatState.SPINNING;
            this.stateTicks = 0;
        }
        setSpinning(state != CombatState.FLOATING);
        updateStateAttributes(state);
        if (isSpinning()) {
            this.skullTicks = 0;
            updateSpinningMovement(target, enraged);
            faceCombatMovement(30.0F, 30.0F);
        } else {
            updateFloatingMovement(target);
            faceCombatPosition(target.getEyePosition(), 30.0F, 30.0F);
            updateSkullAttack(target);
        }
        this.stateTicks++;
        this.restoringSavedState = false;
    }

    public float getFacingYaw(float partialTick) {
        return Mth.rotLerp(partialTick, yRotO, getYRot());
    }

    private void updateFloatingMovement(LivingEntity target) {
        Vec3 away = position().subtract(target.position()).multiply(1, 0, 1);
        if (away.lengthSqr() < 1.0E-7) {
            float yaw = getYRot() * Mth.DEG_TO_RAD;
            away = new Vec3(Mth.sin(yaw), 0, -Mth.cos(yaw));
        }
        Vec3 anchor = target.position().add(away.normalize().scale(FLOAT_HORIZONTAL_DISTANCE)).add(0, FLOAT_HEIGHT_ABOVE_TARGET, 0);
        Vec3 offset = anchor.subtract(position());
        double speed = Math.min(offset.length() * 0.15, isFtw() ? 1.5 : isExpert() ? 1.0 : 0.75);
        setDeltaMovement(getDeltaMovement().lerp(offset.normalize().scale(speed), 0.22));
    }

    private void updateSpinningMovement(LivingEntity target, boolean enraged) {
        Vec3 offset = target.getBoundingBox().getCenter().subtract(getBoundingBox().getCenter());
        double distance = offset.length();
        double speed = balance.enragedSpeed();
        if (!enraged) {
            double catchUp = Mth.clamp((distance - 4.0) / 20.0, 0.0, 1.0);
            double base = isExpert() ? balance.expertSpinSpeed() : balance.classicSpinSpeed();
            speed = Mth.lerp(catchUp, base, balance.catchUpSpeed());
            speed *= 1.0 + (2 - getRemainingHandCount()) * 0.05;
            if (isFtw()) speed *= 1.3;
        }
        Vec3 desired = offset.normalize().scale(Math.min(speed, distance));
        setDeltaMovement(getDeltaMovement().lerp(desired, enraged ? 0.65 : 0.35));
    }

    private void setSpinning(boolean spinning) {
        boolean previous = entityData.get(DATA_SPINNING);
        if (previous == spinning) {
            return;
        }
        entityData.set(DATA_SPINNING, spinning);
        if (spinning && !restoringSavedState) {
            playRoarOnce();
        }
    }

    private void playRoarOnce() {
        if (lastRoarTick == tickCount) {
            return;
        }
        this.lastRoarTick = tickCount;
        playSound(ModSoundEvents.ROAR.get());
    }

    public boolean isSpinning() {
        return entityData.get(DATA_SPINNING);
    }

    /// 骷髅王在悬浮和旋转阶段始终由自身速度公式控制高度。
    @Override
    public boolean isNoGravity() {
        return true;
    }

    private void updateSkullAttack(LivingEntity target) {
        if (!isExpert() || getRemainingHandCount() == 2 && getHealth() >= getMaxHealth() * 0.75F)
            return;
        int interval = phase2 ? balance.baseSkullCooldown() / 2 : balance.baseSkullCooldown();
        if (isFtw()) interval = Math.round(interval * 0.8F);
        if (++this.skullTicks < interval || !hasLineOfSight(target)) return;

        SkeletronSkullProjectile projectile = ModEntities.SKELETRON_SKULL.get().create(level());
        if (projectile == null) return;
        projectile.configure(this, target, (float) getAttributeValue(Attributes.ATTACK_DAMAGE));
        if (level().addFreshEntity(projectile)) this.skullTicks = 0;
    }

    private void synchronizeHandStats() {
        float scaledMaximum = calculateScaledHandMaxHealth();
        if (Math.abs(scaledMaximum - handMaxHealth) <= 1.0E-3F) {
            return;
        }

        float previousMaximum = handMaxHealth > 0.0F ? handMaxHealth : registeredHandMaxHealth();
        float[] healthRatios = new float[handHealth.length];
        for (int index = 0; index < handHealth.length; index++) {
            healthRatios[index] = Mth.clamp(handHealth[index] / previousMaximum, 0.0F, 1.0F);
        }
        this.handMaxHealth = scaledMaximum;
        for (int index = 0; index < handHealth.length; index++) {
            if ((destroyedHands & 1 << index) != 0) {
                handHealth[index] = 0.0F;
                continue;
            }
            handHealth[index] = scaledMaximum * healthRatios[index];
            SkeletronHand hand = getHand(index);
            if (hand != null && hand.isAlive()) {
                hand.setPartHealth(handHealth[index]);
            }
        }
    }

    private float calculateScaledHandMaxHealth() {
        var maxHealthAttribute = getAttribute(Attributes.MAX_HEALTH);
        if (maxHealthAttribute == null || maxHealthAttribute.getBaseValue() <= 0.0D) {
            return registeredHandMaxHealth();
        }
        double multiplier = maxHealthAttribute.getValue() / maxHealthAttribute.getBaseValue();
        return (float) (registeredHandMaxHealth() * multiplier);
    }

    private static float registeredHandMaxHealth() {
        return (float) DefaultAttributes.getSupplier(BossEntities.SKELETRON_HAND.get())
                .getBaseValue(Attributes.MAX_HEALTH);
    }

    private void ensureHands() {
        if (!(level() instanceof ServerLevel serverLevel)) {
            return;
        }
        if ((destroyedHands & 1) == 0 && (leftHand == null || !leftHand.isAlive())) {
            this.leftHand = spawnHand(serverLevel, 0);
        }
        if ((destroyedHands & 2) == 0 && (rightHand == null || !rightHand.isAlive())) {
            this.rightHand = spawnHand(serverLevel, 1);
        }
    }

    private @Nullable SkeletronHand spawnHand(ServerLevel serverLevel, int index) {
        SkeletronHand hand = BossEntities.SKELETRON_HAND.get().create(level());
        if (hand == null) {
            return null;
        }
        hand.setPos(position());
        hand.setMaster(this, index);
        if (handHealth[index] > 0.0F) {
            hand.setPartHealth(handHealth[index]);
        } else {
            handHealth[index] = hand.getPartHealth();
        }
        if (!serverLevel.addFreshEntity(hand)) {
            hand.discard();
            return null;
        }
        return hand;
    }

    int remainingHoverTicks() {
        return stateParameters(CombatState.FLOATING).duration() - stateTicks;
    }

    void onHandHealthChanged(int index, float remainingHealth) {
        if (index >= 0 && index < handHealth.length) {
            handHealth[index] = remainingHealth;
        }
    }

    void onHandDestroyed(int index, SkeletronHand hand) {
        if (index < 0 || index > 1) {
            return;
        }
        this.destroyedHands |= 1 << index;
        handHealth[index] = 0.0F;
        if (index == 0 && leftHand == hand) {
            this.leftHand = null;
        }
        if (index == 1 && rightHand == hand) {
            this.rightHand = null;
        }
        updatePhaseTwo();
    }

    private void updatePhaseTwo() {
        if (!phase2 && destroyedHands == ALL_HANDS_DESTROYED) {
            this.phase2 = true;
            broadcastPhaseTransition();
        }
    }

    public int getRemainingHandCount() {
        return 2 - Integer.bitCount(destroyedHands & ALL_HANDS_DESTROYED);
    }

    public @Nullable SkeletronHand getHand(int index) {
        return index == 0 ? leftHand : index == 1 ? rightHand : null;
    }

    public boolean isPhase2() {
        return phase2;
    }

    /// 返回头部与两只手共同组成的遭遇血量比例。
    ///
    /// 分母始终包含两只手的最大生命值；已摧毁手的当前生命为零，因此 Boss 条
    /// 不会在部件死亡时突然扩张或缩短。
    protected float getEncounterProgress() {
        float current = getHealth();
        for (float health : handHealth) {
            current += Math.max(0.0F, health);
        }
        float maximum = getMaxHealth() + handMaxHealth * 2.0F;
        return Mth.clamp(current / maximum, 0.0F, 1.0F);
    }

    @Override
    protected float getBossBarProgress() {
        return getEncounterProgress();
    }

    @Override
    protected float getBossBarMaximumHealth() {
        return getMaxHealth() + handMaxHealth * 2.0F;
    }

    @Override
    protected List<Health> getBossBarHealth(float health, float maximumHealth) {
        return List.of(new Health(getHealth(), getMaxHealth()),
                new Health(handHealth[0], handMaxHealth),
                new Health(handHealth[1], handMaxHealth));
    }

    @Override
    public boolean canAttack(LivingEntity entity) {
        return !(entity instanceof Skeletron) && super.canAttack(entity);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            int remainingHands = getRemainingHandCount();
            if (remainingHands != 0) {
                amount *= 1.0F - remainingHands * 0.45F;
            }
        }
        return super.hurt(source, amount);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt(DESTROYED_HANDS_TAG, destroyedHands);
        tag.putBoolean(PHASE_TWO_TAG, phase2);
        tag.putInt("StateTicks", stateTicks);
        tag.putInt("SkullTicks", skullTicks);
        tag.putBoolean("Spinning", isSpinning());
        tag.putFloat(HAND_MAX_HEALTH_TAG, handMaxHealth);
        tag.putBoolean(INITIAL_ROAR_PLAYED_TAG, initialRoarPlayed);
        for (int index = 0; index < handHealth.length; index++) {
            tag.putFloat(HAND_HEALTH_TAG + index, handHealth[index]);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.destroyedHands = tag.getInt(DESTROYED_HANDS_TAG) & ALL_HANDS_DESTROYED;
        this.phase2 = tag.getBoolean(PHASE_TWO_TAG)
                || destroyedHands == ALL_HANDS_DESTROYED;
        this.stateTicks = tag.getInt("StateTicks");
        this.skullTicks = tag.getInt("SkullTicks");
        this.handMaxHealth = tag.contains(HAND_MAX_HEALTH_TAG)
                ? tag.getFloat(HAND_MAX_HEALTH_TAG) : registeredHandMaxHealth();
        if (handMaxHealth <= 0.0F) {
            this.handMaxHealth = registeredHandMaxHealth();
        }
        this.initialRoarPlayed = tag.getBoolean(INITIAL_ROAR_PLAYED_TAG);
        this.restoringSavedState = true;
        if (phase2) {
            this.destroyedHands = ALL_HANDS_DESTROYED;
        }
        for (int index = 0; index < handHealth.length; index++) {
            String key = HAND_HEALTH_TAG + index;
            float savedHealth = (destroyedHands & 1 << index) != 0
                    ? 0.0F
                    : tag.contains(key) ? tag.getFloat(key) : handMaxHealth;
            handHealth[index] = Mth.clamp(savedHealth, 0.0F, handMaxHealth);
        }
        this.leftHand = null;
        this.rightHand = null;
        setSpinning(tag.getBoolean("Spinning"));
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSoundEvents.TR_SKELETON_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSoundEvents.TR_ZOMBIE_DEATH.get();
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel serverLevel && !isAlive() && shouldShowMessage()) {
            if (serverLevel.getDifficulty() != Difficulty.PEACEFUL && tryBeginDeathRewardSettlement()) {
                KillBoard.INSTANCE.defeat(getType());
                for (var player : getOnlineCombatParticipants()) {
                    TreasureBagItem.createItemEntity(this, player);
                }
            }
        }
    }

    public enum CombatState {
        // 在目标上方悬浮，双手独立拍击，断手后缩短悬浮时间。
        FLOATING,
        // 收臂并旋转追击，结束后重新升至目标上方。
        SPINNING,
        // 白天持续旋转追击，停止拍击和发射骷髅弹。
        ENRAGED
    }

    /// @param baseSkullCooldown 悬浮期间两发骷髅弹的间隔，单位为刻，双手摧毁后减半。
    /// @param classicSpinSpeed  经典模式近身旋转速度，单位为格/刻。
    /// @param expertSpinSpeed   专家及以上难度的近身旋转速度，单位为格/刻。
    /// @param catchUpSpeed      远距离追击的基础速度上限，单位为格/刻。
    /// @param enragedSpeed      白天狂暴追击速度，单位为格/刻。
    public record Balance(
            int baseSkullCooldown, double classicSpinSpeed, double expertSpinSpeed,
            double catchUpSpeed, double enragedSpeed
    ) implements CreatureAttributeBuilder.BossBalance {}
}
