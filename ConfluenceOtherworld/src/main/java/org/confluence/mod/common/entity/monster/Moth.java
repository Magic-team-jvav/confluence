package org.confluence.mod.common.entity.monster;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.confluence.mod.common.entity.ai.bt.BTNode;
import org.confluence.mod.common.entity.ai.bt.BTRoot;
import org.confluence.mod.common.entity.ai.bt.BTStatus;
import org.confluence.mod.common.entity.ai.bt.composite.SelectorNode;
import org.confluence.mod.common.entity.ai.bt.composite.SequenceNode;
import org.confluence.mod.common.entity.ai.bt.condition.HasTargetCondition;
import org.confluence.mod.common.entity.ai.bt.leaf.LookForwardWanderFlyAction;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;

public final class Moth extends BaseFlyingMonster {
    public Moth(EntityType<? extends Moth> type, Level level) {
        super(type, level);
    }

    @Override
    protected boolean mustSeePlayerTarget() {
        return true;
    }

    @Override
    protected BTRoot createBT() {
        return new BTRoot() {
            @Override
            protected BTNode createTree() {
                return SelectorNode.of(
                        SequenceNode.of(new HasTargetCondition(Moth.this), new BTNode() {
                            @Override
                            public BTStatus execute() {
                                LivingEntity target = getTarget();
                                if (target == null || !target.isAlive() || !hasLineOfSight(target))
                                    return BTStatus.FAILURE;
                                Vec3 direction = target.getBoundingBox().getCenter().subtract(getBoundingBox().getCenter()).normalize();
                                Vec3 velocity = getDeltaMovement().add(direction.scale(0.045));
                                if (velocity.lengthSqr() > 0.36)
                                    velocity = velocity.normalize().scale(0.6);
                                if (horizontalCollision)
                                    velocity = direction.multiply(-0.35, 0, -0.35);
                                if (isInWater()) velocity = velocity.add(0, 0.2, 0);
                                setDeltaMovement(velocity);
                                faceCombatMovement(12, 10);
                                return BTStatus.RUNNING;
                            }
                        }),
                        new LookForwardWanderFlyAction(Moth.this, 0.12, 0.0F)
                );
            }
        };
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        RawAnimation fly = RawAnimation.begin().thenLoop("move.fly");
        controllers.add(new AnimationController<>(this, state -> state.setAndContinue(fly)));
    }
}
