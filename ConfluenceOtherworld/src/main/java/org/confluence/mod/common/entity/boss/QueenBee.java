package org.confluence.mod.common.entity.boss;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.ByIdMap;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.confluence.lib.util.LibEntityUtils;
import org.confluence.mod.common.data.saved.KillBoard;
import org.confluence.mod.common.entity.ai.bt.BTNode;
import org.confluence.mod.common.entity.ai.bt.BTRoot;
import org.confluence.mod.common.entity.ai.bt.leaf.WaitAction;
import org.confluence.mod.common.entity.monster.CreatureAttributeBuilder;
import org.confluence.mod.common.entity.monster.LittleHornet;
import org.confluence.mod.common.entity.projectile.HornetStingerProjectile;
import org.confluence.mod.common.init.ModDynamicBiomes;
import org.confluence.mod.common.init.ModSoundEvents;
import org.confluence.mod.common.init.entity.ModEntities;
import org.confluence.mod.common.init.entity.MonsterEntities;
import org.confluence.mod.common.item.common.TreasureBagItem;
import org.confluence.mod.util.OverworldUtils;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;

import java.util.function.IntFunction;

public class QueenBee extends BaseBoss {
    private static final EntityDataAccessor<Integer> DATA_COMBAT_STATE = SynchedEntityData.defineId(QueenBee.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_ANGRY = SynchedEntityData.defineId(QueenBee.class, EntityDataSerializers.BOOLEAN);

    private static final RawAnimation INITIALIZATION = RawAnimation.begin().thenPlay("initialization");
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation SUMMON = RawAnimation.begin().thenLoop("summon");
    private static final RawAnimation PRE_DASH = RawAnimation.begin().thenPlayAndHold("pre_dash");
    private static final RawAnimation DASH = RawAnimation.begin().thenLoop("dash");
    private static final RawAnimation WING = RawAnimation.begin().thenLoop("wing");

    private static final double IDLE_MOMENTUM = 0.75;

    private final Balance balance = bossBalance(Balance.class);
    private int stateTicks;
    private int completedDashCycles;
    private int attackTicks;
    private CombatState nextAttack = CombatState.PRE_DASH_IDLE;
    private Vec3 dashVelocity = Vec3.ZERO;
    private int strafeSign = 1;

    public QueenBee(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.moveControl = new FlyingMoveControl(this, 10, false);
        setNoGravity(true);
        this.noPhysics = true;
        this.xpReward = 1500;
    }

    @Override
    public boolean isNoGravity() {
        return true;
    }

    @Override
    public void tick() {
        super.tick();
        if (!isAlive() || level().isClientSide) {
            return;
        }

        setAngry(enrageStrength() > 0);
        LivingEntity target = getTarget();
        if (target == null) {
            resetCombatCycle();
            return;
        }

        switch (getCombatState()) {
            case INITIALIZING -> enterState(CombatState.PRE_DASH_IDLE);
            case IDLE -> {
                setDeltaMovement(getDeltaMovement().scale(IDLE_MOMENTUM));
                faceCombatPosition(target.getEyePosition(), 25.0F, 25.0F);
                if (++this.stateTicks >= stateParameters(CombatState.IDLE).duration())
                    enterState(nextAttack);
            }
            case SUMMONING_BEES -> tickSummoningBees(target);
            case SUMMONING_STINGERS -> tickSummoningStingers(target);
            case PRE_DASH_IDLE -> tickPreDashIdle(target);
            case PRE_DASH -> tickPreDash(target);
            case DASHING -> tickDashing(target);
        }
    }

    public int getDashCount() {
        float health = getHealth() / getMaxHealth();
        return 3 + (isExpert() && health < 0.5F ? 1 : 0)
                + (isExpert() && health < 1.0F / 3.0F ? 1 : 0)
                + (isExpert() && health < 0.2F ? 1 : 0) + (int) enrageStrength();
    }

    public CombatState getCombatState() {
        int ordinal = entityData.get(DATA_COMBAT_STATE);
        return CombatState.fromOrdinal(ordinal);
    }

    public boolean isAngry() {
        return entityData.get(DATA_ANGRY);
    }

    public double enrageStrength() {
        LivingEntity target = getTarget();
        if (target == null) return 0;
        return (ModDynamicBiomes.JUNGLE.matches(target.level(), target.blockPosition()) ? 0 : 1)
                + (OverworldUtils.aboveSurface(target.getY()) ? 1 : 0) + (isFtw() ? 0.5 : 0);
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return super.canAttack(target) && !(target instanceof LittleHornet);
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(
                new AnimationController<>(this, "action", 5, state -> state.setAndContinue(animationForCurrentState())),
                new AnimationController<>(this, "wing", 0, state -> state.setAndContinue(WING))
        );
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("QueenCombatState", getCombatState().ordinal());
        tag.putInt("QueenStateTicks", stateTicks);
        tag.putInt("QueenCompletedDashes", completedDashCycles);
        tag.putBoolean("QueenAngry", isAngry());
        tag.putInt("QueenNextAttack", nextAttack.ordinal());
        tag.putInt("QueenAttackTicks", attackTicks);
        tag.putInt("QueenStrafe", strafeSign);
        saveVector(tag, "QueenDash", dashVelocity);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(DATA_COMBAT_STATE, tag.getInt("QueenCombatState"));
        this.stateTicks = tag.getInt("QueenStateTicks");
        this.completedDashCycles = tag.getInt("QueenCompletedDashes");
        this.nextAttack = CombatState.fromOrdinal(tag.getInt("QueenNextAttack"));
        this.attackTicks = tag.getInt("QueenAttackTicks");
        this.strafeSign = tag.getInt("QueenStrafe");
        this.dashVelocity = loadVector(tag, "QueenDash");
        setAngry(tag.getBoolean("QueenAngry"));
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

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_COMBAT_STATE, CombatState.INITIALIZING.ordinal());
        builder.define(DATA_ANGRY, false);
    }

    @Override
    protected BossEvent.BossBarColor getBossBarColor() {
        return BossEvent.BossBarColor.YELLOW;
    }

    @Override
    protected BTRoot createBT() {
        return new BTRoot() {
            @Override
            protected BTNode createTree() {
                return new WaitAction(Integer.MAX_VALUE);
            }
        };
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSoundEvents.QUEEN_BEE_FREE.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSoundEvents.QUEEN_BEE_DEATH.get();
    }

    // 连续横冲算一组，整组结束后才重新选择攻击。
    private void finishAttack() {
        boolean canSummon = countOwnedHornets() < balance.maxOwnedHornets();
        this.nextAttack = switch (getCombatState()) {
            case DASHING, PRE_DASH_IDLE ->
                    canSummon && random.nextBoolean() ? CombatState.SUMMONING_BEES : CombatState.SUMMONING_STINGERS;
            case SUMMONING_BEES ->
                    random.nextBoolean() ? CombatState.PRE_DASH_IDLE : CombatState.SUMMONING_STINGERS;
            default ->
                    canSummon && random.nextBoolean() ? CombatState.SUMMONING_BEES : CombatState.PRE_DASH_IDLE;
        };
        this.completedDashCycles = 0;
        enterState(CombatState.IDLE);
    }

    private void tickSummoningBees(LivingEntity target) {
        hover(target, 5.0, 4.0, 0.0);
        if (countOwnedHornets() >= balance.maxOwnedHornets()) {
            finishAttack();
            return;
        }
        if (++this.attackTicks >= attackInterval()) {
            this.attackTicks = 0;
            spawnOneBee();
        }
        if (++this.stateTicks >= stateParameters(CombatState.SUMMONING_BEES).duration())
            finishAttack();
    }

    private void tickSummoningStingers(LivingEntity target) {
        hover(target, 7.0, 6.0, strafeSign * 0.38);
        if (++this.attackTicks >= attackInterval() && hasLineOfSight(target)) {
            this.attackTicks = 0;
            spawnStinger(target);
        }
        if (++this.stateTicks >= stateParameters(CombatState.SUMMONING_STINGERS).duration())
            finishAttack();
    }

    private void tickPreDashIdle(LivingEntity target) {
        hover(target, balance.alignDistance(), 0.0, 0.0);
        this.stateTicks++;
        Vec3 offset = target.getBoundingBox().getCenter().subtract(getBoundingBox().getCenter());
        double distance = offset.horizontalDistance();
        if (Math.abs(offset.y) <= 1.0 && Math.abs(distance - balance.alignDistance()) <= 3.0) {
            enterState(CombatState.PRE_DASH);
        } else if (stateTicks >= stateParameters(CombatState.PRE_DASH_IDLE).duration()) {
            finishAttack();
        }
    }

    private void tickPreDash(LivingEntity target) {
        setDeltaMovement(getDeltaMovement().scale(0.65));
        faceCombatPosition(target.getEyePosition(), 30.0F, 30.0F);
        if (++this.stateTicks < stateParameters(CombatState.PRE_DASH).duration()) return;

        Vec3 offset = target.position().subtract(position()).multiply(1, 0, 1);
        Vec3 movement = target.getKnownMovement().multiply(1, 0, 1);
        Vec3 lead = movement.normalize().scale(Math.min(2.5, movement.length() * 4.0));
        Vec3 direction = offset.add(lead).normalize();
        if (direction.lengthSqr() == 0) {
            enterState(CombatState.PRE_DASH_IDLE);
            return;
        }
        this.dashVelocity = direction.scale(dashSpeed());
        enterState(CombatState.DASHING);
        faceCombatDirection(direction, 180.0F, 180.0F);
        setDeltaMovement(dashVelocity);
    }

    private double dashSpeed() {
        double speed = stateParameters(CombatState.DASHING).behavior().chargeSpeed();
        float health = getHealth() / getMaxHealth();
        int steps = !isExpert() ? 0 : health < 0.1F ? 4 : health < 0.25F ? 3 : health < 0.5F ? 2 : health < 0.75F ? 1 : 0;
        // AI 43 以专家基础 16 为基准，激怒每级加 7，残血每档加 2。
        return speed + (7 * enrageStrength() + 2 * steps) / 16.0;
    }

    private void tickDashing(LivingEntity target) {
        this.stateTicks++;
        Vec3 direction = dashVelocity.normalize();
        double passed = position().subtract(target.position()).dot(direction);
        if (passed < balance.passDistance() && stateTicks < stateParameters(CombatState.DASHING).duration()) {
            setDeltaMovement(dashVelocity);
            faceCombatDirection(direction, 180.0F, 180.0F);
            return;
        }

        setDeltaMovement(dashVelocity.scale(0.45));
        if (++this.completedDashCycles >= stateParameters(CombatState.DASHING).attackCount()) {
            finishAttack();
        } else {
            enterState(CombatState.PRE_DASH_IDLE);
        }
    }

    private void hover(LivingEntity target, double radius, double height, double strafe) {
        Vec3 away = getBoundingBox().getCenter().subtract(target.getBoundingBox().getCenter());
        Vec3 radial = away.multiply(1, 0, 1).normalize();
        if (radial.lengthSqr() == 0) radial = new Vec3(1, 0, 0);
        Vec3 offset = radial.scale(radius).add(0, height, 0).subtract(away);
        double speed = stateParameters(getCombatState()).behavior().moveSpeed();
        // 追位和绕行共用飞行速度上限，发射毒刺时也不能叠出额外移速。
        Vec3 desired = offset.scale(0.22).add(-radial.z * strafe, 0, radial.x * strafe);
        if (desired.lengthSqr() > speed * speed) desired = desired.normalize().scale(speed);
        setDeltaMovement(getDeltaMovement().lerp(desired, 0.32));
        faceCombatPosition(target.getEyePosition(), 30.0F, 30.0F);
    }

    private void spawnOneBee() {
        if (!(level() instanceof ServerLevel serverLevel)) return;
        LittleHornet hornet = MonsterEntities.LITTLE_HORNET.get().create(level());
        if (hornet == null) return;
        hornet.setPos(position());
        LibEntityUtils.setEntityYaw(hornet, getYRot());
        hornet.setMaster(this);
        if (!serverLevel.addFreshEntity(hornet)) hornet.discard();
    }

    private int countOwnedHornets() {
        int count = 0;
        for (var entity : getSubEntities()) {
            if (entity instanceof LittleHornet hornet && hornet.isAlive() && getUUID().equals(hornet.getMasterUUID())) {
                count++;
            }
        }
        return count;
    }

    private void spawnStinger(LivingEntity target) {
        if (!(level() instanceof ServerLevel serverLevel)) return;
        HornetStingerProjectile projectile = ModEntities.HORNET_STINGER.get().create(level());
        if (projectile == null) return;
        projectile.configure(this, target, (float) getAttributeValue(Attributes.ATTACK_DAMAGE), isAngry() ? 1 : 0);
        if (!serverLevel.addFreshEntity(projectile)) projectile.discard();
    }

    private void resetCombatCycle() {
        this.completedDashCycles = 0;
        this.nextAttack = CombatState.PRE_DASH_IDLE;
        enterState(CombatState.IDLE);
        setDeltaMovement(getDeltaMovement().scale(IDLE_MOMENTUM));
    }

    private void enterState(CombatState state) {
        this.stateTicks = 0;
        this.attackTicks = 0;
        if (state == CombatState.SUMMONING_STINGERS)
            this.strafeSign = random.nextBoolean() ? 1 : -1;
        entityData.set(DATA_COMBAT_STATE, state.ordinal());
    }

    private int attackInterval() {
        return stateParameters(isAngry() ? Temperament.ENRAGED : Temperament.CALM).attackInterval();
    }

    private void setAngry(boolean angry) {
        if (isAngry() != angry) {
            setSpecialState(isAngry() ? Temperament.ENRAGED : Temperament.CALM, false);
        }
        entityData.set(DATA_ANGRY, angry);
        setSpecialState(angry ? Temperament.ENRAGED : Temperament.CALM, true);
    }

    private RawAnimation animationForCurrentState() {
        return switch (getCombatState()) {
            case INITIALIZING -> INITIALIZATION;
            case SUMMONING_BEES, SUMMONING_STINGERS -> SUMMON;
            case PRE_DASH -> PRE_DASH;
            case DASHING -> DASH;
            case IDLE, PRE_DASH_IDLE -> IDLE;
        };
    }

    public enum Temperament {
        // 未激怒的常态，使用普通战斗参数。
        CALM,
        // 激怒状态，使用激怒后的战斗参数。
        ENRAGED
    }

    public enum CombatState {
        // 初始化战斗并准备首轮攻击。
        INITIALIZING,
        // 上一组攻击结束后减速转身，衔接已选中的下一招。
        IDLE,
        // 在目标侧上方召蜂，达到随从上限后提前收招。
        SUMMONING_BEES,
        // 在目标上方横移，有视线时连续发射毒刺。
        SUMMONING_STINGERS,
        // 拉开水平距离并对齐高度，超时后改用其他攻击。
        PRE_DASH_IDLE,
        // 减速蓄力，结束时锁定水平冲刺方向。
        PRE_DASH,
        // 直冲越过目标，重新对齐或结束本组攻击。
        DASHING;

        private static final IntFunction<CombatState> BY_ID = ByIdMap.sparse(Enum::ordinal, values(), IDLE);

        private static CombatState fromOrdinal(int ordinal) {
            return BY_ID.apply(ordinal);
        }
    }

    /// @param alignDistance   冲刺前与目标保持的水平距离，单位为格。
    /// @param passDistance    沿冲刺方向越过目标后开始减速的距离，单位为格。
    /// @param maxOwnedHornets 同时存活的直属小黄蜂数量上限。
    public record Balance(double alignDistance, double passDistance,
                          int maxOwnedHornets) implements CreatureAttributeBuilder.BossBalance {}
}
