package org.confluence.mod.common.entity.monster;

import net.minecraft.core.BlockPos;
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

public abstract class CrimsonHoverMonster extends BaseFlyingMonster {
    protected CrimsonHoverMonster(EntityType<? extends CrimsonHoverMonster> type, Level level) {
        super(type, level);
    }

    /// 探测前方两格的地形，贴近地面时抬升，越过空处后下沉。
    protected abstract int hoverHeight(LivingEntity target);

    protected void attackWhileHovering(LivingEntity target) {}

    @Override
    protected BTRoot createBT() {
        return new BTRoot() {
            @Override
            protected BTNode createTree() {
                return SelectorNode.of(
                        SequenceNode.of(new HasTargetCondition(CrimsonHoverMonster.this), new BTNode() {
                            @Override
                            public BTStatus execute() {
                                LivingEntity target = getTarget();
                                if (target == null || !target.isAlive()) return BTStatus.FAILURE;
                                hover(target);
                                attackWhileHovering(target);
                                return BTStatus.RUNNING;
                            }
                        }),
                        new LookForwardWanderFlyAction(CrimsonHoverMonster.this, 0.18, 0.0F)
                );
            }
        };
    }

    /// 返回水平追击方向，远程生物可根据射程主动拉开距离。
    protected Vec3 hoverDirection(LivingEntity target) {
        return target.position().subtract(position()).multiply(1, 0, 1).normalize();
    }

    private void hover(LivingEntity target) {
        Vec3 heading = hoverDirection(target);
        Vec3 ahead = position().add(heading.scale(2));
        int clearance = hoverHeight(target);
        boolean rise = false;
        for (int depth = 0; depth < clearance; depth++) {
            BlockPos pos = BlockPos.containing(ahead.x, ahead.y - depth, ahead.z);
            var state = level().getBlockState(pos);
            if (!state.getFluidState().isEmpty() || !state.getCollisionShape(level(), pos).isEmpty()) {
                rise = true;
                break;
            }
        }
        Vec3 speed = getDeltaMovement();
        Vec3 horizontal = speed.multiply(1, 0, 1).add(heading.scale(0.055));
        if (horizontalCollision) horizontal = heading.scale(-0.2);
        if (horizontal.lengthSqr() > 0.14) horizontal = horizontal.normalize().scale(0.37);
        double vertical = speed.y + (rise ? 0.045 : -0.045);
        if (verticalCollision) vertical = onGround() ? 0.22 : -0.22;
        setDeltaMovement(horizontal.add(0, net.minecraft.util.Mth.clamp(vertical, -0.48, 0.48), 0));
        faceCombatDirection(target.position().subtract(position()).multiply(1, 0, 1), 20, 0);
    }
}
