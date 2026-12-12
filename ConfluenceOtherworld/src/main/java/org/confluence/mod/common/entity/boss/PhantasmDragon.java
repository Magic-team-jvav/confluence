package org.confluence.mod.common.entity.boss;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.confluence.mod.common.entity.EnemyTargeting;
import org.confluence.mod.common.entity.ai.BossMinionCoordinator;
import org.confluence.mod.common.entity.ai.bt.BTNode;
import org.confluence.mod.common.entity.ai.bt.BTRoot;
import org.confluence.mod.common.entity.ai.bt.composite.SelectorNode;
import org.confluence.mod.common.entity.ai.bt.composite.SequenceNode;
import org.confluence.mod.common.entity.ai.bt.condition.HasTargetCondition;
import org.confluence.mod.common.entity.ai.bt.leaf.DashAction;
import org.confluence.mod.common.entity.ai.bt.leaf.FlyWanderAction;
import org.confluence.mod.common.entity.ai.bt.leaf.WaitAction;
import org.confluence.mod.common.entity.monster.BaseFlyingMonster;
import org.confluence.mod.common.entity.monster.CreatureAttributeBuilder;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.UUID;

/// 幻影龙——拜月教邪教徒召唤的飞龙仆从。
public class PhantasmDragon extends BaseFlyingMonster implements BossOwnedEntity {

    private static final EntityDataAccessor<Optional<UUID>> OWNER_UUID = SynchedEntityData.defineId(PhantasmDragon.class, EntityDataSerializers.OPTIONAL_UUID);
    private final Balance balance = bossBalance(Balance.class);

    private final BossOwnerTracker<LunaticCultist> ownerTracker = new BossOwnerTracker<>(LunaticCultist.class);

    public PhantasmDragon(EntityType<? extends BaseFlyingMonster> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(OWNER_UUID, Optional.empty());
    }

    public void setMaster(LunaticCultist master) {
        ownerTracker.bind(this, master);
        entityData.set(OWNER_UUID, Optional.of(master.getUUID()));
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

    @Override
    protected double contactAttackInflation() {
        return 0.3D;
    }

    @Override
    protected BTRoot createBT() {
        return new BTRoot() {
            @Override
            protected BTNode createTree() {
                return SelectorNode.of(
                        SequenceNode.of(new HasTargetCondition(PhantasmDragon.this),
                                new DashAction(PhantasmDragon.this, balance.dashSpeed(), balance.dashTicks())),
                        SequenceNode.of(new WaitAction(balance.wanderWaitTicks()),
                                new FlyWanderAction(PhantasmDragon.this, balance.wanderSpeed(), balance.wanderTicks()))
                );
            }
        };
    }

    @Override
    protected void registerGoals() {
        this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(
                this, Player.class, 1, false, false, this::canTargetPlayer
        ));
    }

    @Override
    protected boolean canTargetPlayer(LivingEntity target) {
        return getMasterUUID() == null && isLegalIndependentTarget(target);
    }

    @Override
    public void tick() {
        LivingEntity inheritedTarget = null;
        boolean hasOwnerIdentity = !level().isClientSide && getMasterUUID() != null;
        if (hasOwnerIdentity) {
            ownerTracker.tickDependent(this, true, 100);
            inheritedTarget = getTarget();
            if (isRemoved()) return;
        } else if (!level().isClientSide && !isLegalIndependentTarget(getTarget())) {
            setTarget(null);
        }

        super.tick();
        if (!level().isClientSide && hasOwnerIdentity && getTarget() != inheritedTarget) {
            setTarget(inheritedTarget);
        }
    }

    private boolean isLegalIndependentTarget(@Nullable LivingEntity target) {
        return EnemyTargeting.valid(this, target);
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return !(target instanceof LunaticCultist)
                && !(target instanceof PhantasmDragon)
                && super.canAttack(target);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        LunaticCultist master = getMaster();
        if (master != null && source.getEntity() == master) return false;
        return super.hurt(source, amount);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        ownerTracker.save(tag);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        ownerTracker.load(tag);
        entityData.set(OWNER_UUID, Optional.ofNullable(ownerTracker.getOwnerUUID()));
    }

    @Override
    public void remove(RemovalReason reason) {
        ownerTracker.unbind(this);
        super.remove(reason);
    }

    /// @param dashSpeed       幻影龙冲刺移动速度，单位格/tick。
    /// @param dashTicks       幻影龙每次冲刺持续时间，单位 tick。
    /// @param wanderWaitTicks 幻影龙两次游走之间的等待时间，单位 tick。
    /// @param wanderSpeed     幻影龙游走速度，单位格/tick。
    /// @param wanderTicks     幻影龙每轮游走的持续时间，单位 tick。
    public record Balance(double dashSpeed, int dashTicks, int wanderWaitTicks, double wanderSpeed,
                          int wanderTicks)
            implements CreatureAttributeBuilder.BossBalance {}
}
