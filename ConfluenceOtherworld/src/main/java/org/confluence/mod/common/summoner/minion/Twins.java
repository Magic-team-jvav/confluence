package org.confluence.mod.common.summoner.minion;

import net.minecraft.world.phys.AABB;
import org.confluence.mod.common.init.ModAttachmentEntityTypes;
import org.confluence.mod.common.summoner.LyraStreamCodecs;
import org.confluence.mod.common.summoner.attachmentEntity.AttachmentEntityGoalSelector;
import org.confluence.mod.common.summoner.attachmentEntity.IBlockCollision;
import org.confluence.mod.common.summoner.attachmentEntity.IEntityCollision;
import org.confluence.mod.common.summoner.attachmentEntity.SyncFieldDispatcher;
import org.confluence.mod.common.summoner.minion.goal.twins.TwinsCursedFlameAttackGoal;
import org.confluence.mod.common.summoner.minion.goal.twins.TwinsIdleGoal;
import org.confluence.mod.common.summoner.minion.goal.twins.TwinsLaserAttackGoal;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/// 双子魔眼的单只仆从，与另一只配对存活。
public class Twins extends MomentumMinion implements IEntityCollision<Twins>, IBlockCollision<Twins> {

    private boolean laserEye = true;
    private Twins other;
    private int trailTimer;

    public Twins() {
        super(ModAttachmentEntityTypes.TWINS);
        setGravity(0);
    }

    @Override
    protected void registerSyncFields(SyncFieldDispatcher fields) {
        super.registerSyncFields(fields);
        fields.field(LyraStreamCodecs.BOOL, this::isLaserEye, this::setLaserEye);
        fields.field(LyraStreamCodecs.INT, this::getTrailTimer, this::setTrailTimer);
    }

    @Override
    public void registerGoals(AttachmentEntityGoalSelector goalSelector) {
        goalSelector.addGoal(0, new TwinsLaserAttackGoal(this));
        goalSelector.addGoal(1, new TwinsCursedFlameAttackGoal(this));
        goalSelector.addGoal(2, new TwinsIdleGoal(this));
    }

    @Override
    public @NotNull AABB getBlockCollisionBox() {
        return getHitbox();
    }

    @Override
    public @NotNull AABB getHitbox() {
        return new AABB(-0.25, -0.25, -0.25, 0.25, 0.25, 0.25);
    }

    @Override
    public boolean canCollideAttack() {
        return isFlameEye() && getTarget() != null;
    }

    @Override
    public boolean renderHitbox() {
        return !isLaserEye();
    }

    @Override
    public void onCollisionAttack(List<HitContext> hitContexts) {
        for (HitContext hit : hitContexts) {
            attack(hit.entity(), getDamage(), 4);
        }
    }

    @Override
    public boolean isAlive() {
        return super.isAlive() && other != null && !other.isRemove();
    }

    @Override
    public void tick() {
        super.tick();

        if (trailTimer > 0) {
            trailTimer--;
        }
    }

    @Override
    public int getSearchDistance() {
        return 32;
    }

    public void setOther(Twins twins) {
        this.other = twins;
        twins.other = this;
    }

    public boolean isLaserEye() {
        return laserEye;
    }

    public boolean isFlameEye() {
        return !laserEye;
    }

    public void setLaserEye(boolean laserEye) {
        this.laserEye = laserEye;
    }

    public int getTrailTimer() {
        return trailTimer;
    }

    public void setTrailTimer(int trailTimer) {
        this.trailTimer = trailTimer;
    }
}
