package org.confluence.mod.common.entity.monster;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.confluence.lib.util.LibEntityUtils;
import org.confluence.mod.common.entity.ai.bt.BTNode;
import org.confluence.mod.common.entity.ai.bt.BTStatus;
import org.confluence.mod.common.entity.ai.bt.composite.SelectorNode;
import org.confluence.mod.common.entity.ai.bt.leaf.VanillaGoalAction;

public final class SnowFlinx extends BaseWarriorMonster {
    private static final EntityDataAccessor<Boolean> TUMBLING = SynchedEntityData.defineId(SnowFlinx.class, EntityDataSerializers.BOOLEAN);
    private static final int TUMBLE_ROTATION_TICKS = 8;
    private static final double MINIMUM_TUMBLE_LIFT = 0.42;
    private int tumbleTicks;
    private float tumbleYaw;

    public SnowFlinx(EntityType<? extends SnowFlinx> type, Level level) {
        super(type, level, 0, LandAnimationProfile.WALK_IDLE, LandSoundProfile.ROUTINE, 0.8, false);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(TUMBLING, false);
    }

    @Override
    protected BTNode createLandBehavior() {
        return SelectorNode.of(new BTNode() {
            @Override
            public boolean canStart() {
                return entityData.get(TUMBLING);
            }

            @Override
            public BTStatus execute() {
                if (!entityData.get(TUMBLING)) return BTStatus.FAILURE;
                getNavigation().stop();
                return BTStatus.RUNNING;
            }
        }, super.createLandBehavior());
    }

    @Override
    protected BTNode createDefaultIdleNode() {
        return new VanillaGoalAction(new WaterAvoidingRandomStrollGoal(this, 1.0));
    }

    @Override
    public void knockback(double strength, double x, double z) {
        Vec3 previous = getDeltaMovement();
        boolean grounded = onGround();
        super.knockback(strength, x, z);
        Vec3 motion = getDeltaMovement();
        if (!level().isClientSide && !motion.equals(previous)) {
            if (grounded) {
                setDeltaMovement(motion.x, Math.max(motion.y, MINIMUM_TUMBLE_LIFT), motion.z);
            }
            if (motion.horizontalDistanceSqr() > 1.0E-7) {
                faceCombatDirection(motion.reverse(), 180, 0);
            }
            tumbleYaw = getYRot();
            getNavigation().stop();
            entityData.set(TUMBLING, true);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) {
            if (entityData.get(TUMBLING)) {
                if (onGround()) entityData.set(TUMBLING, false);
                else LibEntityUtils.setEntityYaw(this, tumbleYaw);
            }
            return;
        }
        tumbleTicks = entityData.get(TUMBLING) ? Math.min(tumbleTicks + 1, TUMBLE_ROTATION_TICKS) : 0;
    }

    @Override
    protected boolean hasEntityContactAttack() {
        return entityData.get(TUMBLING);
    }

    public float tumbleAngle(float partialTick) {
        return entityData.get(TUMBLING)
                ? 360.0F * Mth.clamp((tumbleTicks - 1 + partialTick) / TUMBLE_ROTATION_TICKS, 0.0F, 1.0F)
                : 0.0F;
    }
}
