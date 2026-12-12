package org.confluence.mod.common.entity.boss;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.confluence.mod.common.entity.ai.BossMinionCoordinator;
import org.confluence.mod.common.entity.ai.bt.BTNode;
import org.confluence.mod.common.entity.ai.bt.BTRoot;
import org.confluence.mod.common.entity.ai.bt.composite.ConditionalSwitchNode;
import org.confluence.mod.common.entity.ai.bt.composite.SequenceNode;
import org.confluence.mod.common.entity.ai.bt.condition.HasTargetCondition;
import org.confluence.mod.common.entity.ai.bt.leaf.CircleAroundTargetAction;
import org.confluence.mod.common.entity.ai.bt.leaf.WaitAction;
import org.confluence.mod.common.entity.monster.BaseFlyingMonster;
import org.confluence.mod.common.entity.monster.CreatureAttributeBuilder;
import org.confluence.mod.common.init.ModSoundEvents;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.UUID;

/// 拜月教邪教徒在仪式攻击中生成的可受击幻影。
///
/// 幻影参与目标判断与受击反馈，但其生命周期和战斗归属始终由主体 Boss 管理。
public final class LunaticCultistClone extends BaseFlyingMonster implements BossOwnedEntity {
    private static final String AGE_TAG = "IllusionAge";

    /// 幻影环绕目标的移动速度，单位格/tick。
    private static final double ORBIT_SPEED = 0.45;
    /// 幻影环绕目标的水平半径，单位格。
    private static final double ORBIT_RADIUS = 8.0;
    private static final EntityDataAccessor<Optional<UUID>> OWNER_UUID = SynchedEntityData.defineId(LunaticCultistClone.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Integer> CLONE_INDEX = SynchedEntityData.defineId(LunaticCultistClone.class, EntityDataSerializers.INT);

    private final Balance balance = bossBalance(Balance.class);

    private final BossOwnerTracker<LunaticCultist> ownerTracker = new BossOwnerTracker<>(LunaticCultist.class);
    private int illusionAge;

    public LunaticCultistClone(EntityType<? extends LunaticCultistClone> type, Level level) {
        super(type, level);
        this.xpReward = 0;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(OWNER_UUID, Optional.empty());
        builder.define(CLONE_INDEX, 0);
    }

    public void setMaster(LunaticCultist master, int cloneIndex) {
        ownerTracker.bind(this, master);
        entityData.set(OWNER_UUID, Optional.of(master.getUUID()));
        entityData.set(CLONE_INDEX, Mth.clamp(cloneIndex, 0, LunaticCultist.MAX_CLONE_COUNT - 1));
        setTarget(master.getTarget());
        BossMinionCoordinator.faceTargetImmediately(this, getTarget());
    }

    public @Nullable LunaticCultist getMaster() {
        return ownerTracker.resolve(this);
    }

    @Override
    public @Nullable BaseBoss getBossOwner() {
        return getMaster();
    }

    public @Nullable UUID getMasterUUID() {
        return entityData.get(OWNER_UUID).orElse(null);
    }

    public int getCloneIndex() {
        return entityData.get(CLONE_INDEX);
    }

    @Override
    protected BTRoot createBT() {
        return new BTRoot() {
            @Override
            protected BTNode createTree() {
                return new ConditionalSwitchNode(() -> getMaster() != null && getMaster().isPerformingRitual(),
                        new WaitAction(balance.ritualWaitTicks()),
                        SequenceNode.of(new HasTargetCondition(LunaticCultistClone.this), new CircleAroundTargetAction(LunaticCultistClone.this, ORBIT_SPEED, ORBIT_RADIUS), new WaitAction(balance.orbitRecoveryTicks())));
            }
        };
    }

    @Override
    public void tick() {
        LivingEntity inheritedTarget = null;
        boolean owned = !level().isClientSide && ownerTracker.getOwnerUUID() != null;
        if (owned) {
            ownerTracker.tickDependent(this, true, 100);
            inheritedTarget = getTarget();
            if (isRemoved()) return;
        }
        super.tick();
        if (level().isClientSide) return;
        if (owned && getTarget() != inheritedTarget) {
            setTarget(inheritedTarget);
        }
        if (getMaster() != null && getMaster().isPerformingRitual())
            setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        if (++illusionAge >= balance.lifetime()) discard();
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return !(target instanceof LunaticCultist)
                && !(target instanceof LunaticCultistClone)
                && !(target instanceof PhantasmDragon)
                && super.canAttack(target);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide) return true;
        LunaticCultist master = getMaster();
        if (master != null && !master.isPerformingRitual() && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY))
            return false;
        if (master != null && source.getEntity() instanceof LivingEntity attacker && master.canAttack(attacker)) {
            master.onEncounterHurt(source);
            master.onCloneHit(this);
        }
        discard();
        return true;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        ownerTracker.save(tag);
        tag.putInt(AGE_TAG, illusionAge);
        tag.putInt("CloneIndex", getCloneIndex());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        ownerTracker.load(tag);
        entityData.set(OWNER_UUID, Optional.ofNullable(ownerTracker.getOwnerUUID()));
        entityData.set(CLONE_INDEX, Mth.clamp(tag.getInt("CloneIndex"), 0, LunaticCultist.MAX_CLONE_COUNT - 1));
        illusionAge = Mth.clamp(tag.getInt(AGE_TAG), 0, balance.lifetime() - 1);
    }

    @Override
    public void remove(RemovalReason reason) {
        ownerTracker.unbind(this);
        super.remove(reason);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSoundEvents.LUNATIC_CULTIST_FREE.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSoundEvents.LUNATIC_CULTIST_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSoundEvents.LUNATIC_CULTIST_DEATH.get();
    }

    /// @param lifetime           分身存在的最长时间，单位 tick。
    /// @param ritualWaitTicks    仪式期间幻影每轮等待的时间，单位 tick。
    /// @param orbitRecoveryTicks 完成一次环绕动作后的等待时间，单位 tick。
    public record Balance(int lifetime, int ritualWaitTicks, int orbitRecoveryTicks)
            implements CreatureAttributeBuilder.BossBalance {}
}
