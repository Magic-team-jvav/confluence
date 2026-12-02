package org.confluence.mod.common.summoner.minion;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.confluence.mod.common.attachment.TargetCache;
import org.confluence.mod.common.init.ModAttachmentEntityTypes;
import org.confluence.mod.common.summoner.LyraStreamCodecs;
import org.confluence.mod.common.summoner.attachmentEntity.AttachmentEntityGoalSelector;
import org.confluence.mod.common.summoner.attachmentEntity.IEntityCollision;
import org.confluence.mod.common.summoner.attachmentEntity.PathNode;
import org.confluence.mod.common.summoner.attachmentEntity.SyncFieldDispatcher;
import org.confluence.mod.common.summoner.minion.goal.enchanted_throwing_knives.EnchantedThrowingKnivesAttackGoal;
import org.confluence.mod.common.summoner.minion.goal.enchanted_throwing_knives.EnchantedThrowingKnivesIdleGoal;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class EnchantedThrowingKnives extends Minion implements IEntityCollision<EnchantedThrowingKnives> {
    private float lastIdleBlend;
    private float idleBlend;

    public EnchantedThrowingKnives() {
        super(ModAttachmentEntityTypes.ENCHANTED_THROWING_KNIVES);
    }

    @Override
    protected void registerSyncFields(SyncFieldDispatcher fields) {
        super.registerSyncFields(fields);
        fields.field(LyraStreamCodecs.FLOAT, () -> lastIdleBlend, value -> lastIdleBlend = value);
        fields.field(LyraStreamCodecs.FLOAT, () -> idleBlend, value -> idleBlend = value);
    }

    @Override
    public void registerGoals(AttachmentEntityGoalSelector goalSelector) {
        goalSelector.addGoal(0, new EnchantedThrowingKnivesAttackGoal(this));
        goalSelector.addGoal(1, new EnchantedThrowingKnivesIdleGoal(this));
    }

    @Override
    public int getSearchDistance() {
        return 32;
    }

    @Override
    public LivingEntity searchTarget() {
        if (owner != null) {
            TargetCache cache = getTargetCache();
            boolean attacking = getGoalSelector().getCurrentGoal() instanceof EnchantedThrowingKnivesAttackGoal;
            List<LivingEntity> targets = cache.getEntitiesInRadius(owner.getBoundingBox().getCenter(), getSearchDistance(),
                    living -> attacking && living == getTarget()
                            ? cache.canKeep(living)
                            : cache.canAcquire(living) && (attacking || cache.isVisibility(this, living)));
            if (!targets.isEmpty()) {
                return cache.getNewTarget(this, targets, 8, false);
            }
        }
        return null;
    }

    @Override
    public @NotNull AABB getHitbox() {
        return new AABB(-0.15, -0.025, -0.25, 0.15, 0.025, 0.25);
    }

    @Override
    public boolean canCollideAttack() {
        return getTarget() != null;
    }

    @Override
    public void onCollisionAttack(List<HitContext> hitContexts) {
        for (HitContext hit : hitContexts) {
            attack(hit.entity(), getDamage(), 2);
        }
    }

    @Override
    public void tick() {
        super.tick();
        lastIdleBlend = idleBlend;
        if (getGoalSelector().getCurrentGoal() instanceof EnchantedThrowingKnivesAttackGoal) {
            idleBlend = Math.max(0.0F, idleBlend - 0.1F);
        } else {
            idleBlend = Math.min(1.0F, idleBlend + 0.05F);
        }
    }

    @Override
    public PathNode getRenderNode(float partialTick) {
        PathNode node = super.getRenderNode(partialTick);
        return node.lerp(getInterpolatedIdleState(partialTick), Mth.lerp(partialTick, lastIdleBlend, idleBlend));
    }

    public PathNode getInterpolatedIdleState(float partialTick) {
        if (owner == null) {
            return getCurrentPathNode();
        }

        int total = Math.max(1, getSameSize());
        float angle = (owner.tickCount + partialTick) * 0.015F + getOrder() * Mth.TWO_PI / total;
        float radius = 0.8F + Math.max(0, total - 4) * 0.005F;
        double x = Math.cos(angle);
        double z = Math.sin(angle);
        Vec3 position = owner.getPosition(partialTick).add(x * radius, owner.getBbHeight() + 1.2, z * radius);
        return getEulerNode(position, new Vec3(0, -1, 0), new Vec3(-x, 0, -z));
    }
}
