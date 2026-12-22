package org.confluence.mod.common.entity.monster;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.confluence.lib.util.LibDateUtils;
import org.confluence.mod.common.entity.ai.bt.BTNode;
import org.confluence.mod.common.entity.ai.bt.BTRoot;
import org.confluence.mod.common.entity.ai.bt.BTStatus;
import org.confluence.mod.common.entity.ai.bt.composite.ConditionalSwitchNode;
import org.confluence.mod.common.entity.ai.bt.leaf.LookForwardWanderFlyAction;

/// 半血后张口并加速，保留恶魔眼一族按碰撞轴反弹的移动方式。
public final class WanderingEye extends ReboundingFlyingMonster {
    public WanderingEye(EntityType<? extends WanderingEye> type, Level level) {
        super(type, level);
    }

    public boolean isOpen() {
        return getHealth() < getMaxHealth() * 0.5F;
    }

    @Override
    protected Vec3 reboundVelocity(Vec3 requested, Vec3 allowed) {
        return new Vec3(requested.x == allowed.x ? requested.x : -requested.x,
                requested.y == allowed.y ? requested.y : -requested.y,
                requested.z == allowed.z ? requested.z : -requested.z);
    }

    @Override
    protected BTRoot createBT() {
        return new BTRoot() {
            @Override
            protected BTNode createTree() {
                BTNode chaseOrRetreat = new BTNode() {
                    @Override
                    public BTStatus execute() {
                        LivingEntity target = getTarget();
                        if (LibDateUtils.isDay(level()) && canSeeSkyAbove()) {
                            setDeltaMovement(getDeltaMovement().lerp(new Vec3(0, 0.45, 0), 0.1));
                        } else if (target != null) {
                            Vec3 delta = target.getBoundingBox().getCenter().subtract(getBoundingBox().getCenter());
                            setDeltaMovement(getDeltaMovement().lerp(delta.normalize().scale(isOpen() ? 0.62 : 0.37), 0.14));
                        }
                        faceCombatMovement(25, 20);
                        return BTStatus.RUNNING;
                    }
                };
                return new ConditionalSwitchNode(() -> getTarget() != null || LibDateUtils.isDay(level()) && canSeeSkyAbove(),
                        chaseOrRetreat, new LookForwardWanderFlyAction(WanderingEye.this, 0.18, 0.0F));
            }
        };
    }

    private boolean canSeeSkyAbove() {
        return level().canSeeSky(blockPosition());
    }
}
