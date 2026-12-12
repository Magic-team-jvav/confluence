package org.confluence.mod.common.entity.boss;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.confluence.lib.util.LibEntityUtils;
import org.confluence.lib.util.LibUtils;
import org.confluence.mod.common.entity.monster.CreatureAttributeBuilder;
import org.confluence.mod.common.entity.monster.Shark;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;

import java.util.EnumSet;
import java.util.UUID;

public class Sharkron extends Shark implements BossOwnedEntity {
    /// 寻找起跳点时距目标的水平偏移，单位格。
    private static final int APPROACH_DISTANCE = 5;
    /// 从水面向下寻找可达起跳点的最大深度，单位格。
    private static final int APPROACH_DEPTH = 3;
    /// 允许鲨鱼龙起跳的最小朝向余弦。
    private static final double LEAP_ALIGNMENT = Math.cos(Math.toRadians(10));

    private static final RawAnimation SWIM = RawAnimation.begin().thenLoop("swimming");
    /// 生成后保持无重力飞行的时间上限，单位刻。
    private static final int INITIAL_FLIGHT = 11;
    /// 查找起跳点失败后重试的间隔，单位刻。
    private static final int PATH_RETRY_TICKS = 10;
    private final Balance balance = bossBalance(Balance.class);

    private DukeFishron owner;
    private UUID ownerId;
    private boolean launched;
    private int nextLeap;
    private boolean enteredWater;
    private int remainingLife = balance.lifetimeTicks();

    public Sharkron(EntityType<? extends Sharkron> type, Level level) {
        super(type, level);
    }

    void launch(DukeFishron owner, Vec3 position, Vec3 direction) {
        this.owner = owner;
        ownerId = owner.getUUID();
        launched = true;
        setPos(position);
        setNoGravity(true);
        setDeltaMovement(direction.scale(balance.launchSpeed()));
        LibEntityUtils.turnEntityTowards(this, direction, 180, 180);
    }

    @Override
    public DukeFishron getBossOwner() {
        return owner != null && owner.isAlive() ? owner : null;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(-1, new BreachGoal());
    }

    @Override
    protected boolean isValidAquaticTarget(LivingEntity target) {
        return owner != null && target == owner.getAuthoritativeLivingTarget()
                || target.isInWaterOrBubble() || !isInWaterOrBubble();
    }

    @Override
    protected boolean flopsOnLand() {
        return !isInWater() && getTarget() == null && (owner == null || owner.getTarget() == null);
    }

    @Override
    public void tick() {
        if (level() instanceof ServerLevel server) {
            if (remainingLife-- <= 0) {
                discard();
                return;
            }
            if (owner != null && !owner.isAlive()) {
                if (!owner.isRemoved() || owner.getRemovalReason().shouldDestroy()) {
                    discard();
                    return;
                }
                owner = null;
            }
            if (owner == null && ownerId != null && tickCount % 20 == 0 && server.getEntity(ownerId) instanceof DukeFishron duke && duke.isAlive()) {
                if (duke.trackShark(this)) owner = duke;
                else {
                    discard();
                    return;
                }
            }
            enteredWater |= isInWater();
            setNoGravity(launched && !enteredWater && tickCount < INITIAL_FLIGHT);
            if (ownerId != null) {
                LivingEntity target = owner == null ? null : owner.getAuthoritativeLivingTarget();
                if (getTarget() != target) setTarget(target);
            }
            if (!isInWater() && getDeltaMovement().lengthSqr() > 0.001)
                LibEntityUtils.turnEntityTowards(this, getDeltaMovement(), 15, 10);
        }
        super.tick();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("RemainingLife", remainingLife);
        if (ownerId != null) tag.putUUID("FishronOwner", ownerId);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        remainingLife = tag.contains("RemainingLife") ? tag.getInt("RemainingLife") : balance.lifetimeTicks();
        ownerId = tag.hasUUID("FishronOwner") ? tag.getUUID("FishronOwner") : null;
        setNoGravity(false);
    }

    @Override
    protected boolean hasEntityContactAttack() {
        return !isInWater();
    }

    private final class BreachGoal extends Goal {
        private BlockPos launchPoint;
        private Path approach;
        private LivingEntity prey;
        private int retryAt;

        private boolean hasSwimmingTarget() {
            LivingEntity target = getTarget();
            return target != null && target.isAlive() && target.isInWaterOrBubble();
        }

        private BreachGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (hasSwimmingTarget() || tickCount < nextLeap || tickCount < retryAt) return false;
            LivingEntity target = getTarget();
            if (target == null && ownerId == null)
                target = level().getNearestPlayer(getX(), getY(), getZ(), getAttributeValue(Attributes.FOLLOW_RANGE), true);
            if (target == null || !target.isAlive() || target.isInWaterOrBubble()
                    || target instanceof Player player && (player.isSpectator() || player.isCreative()
                    && (owner == null || !owner.isDeveloperTarget(player)))) return false;
            prey = target;
            if (onGround() && !isInWater()) return true;
            if (!isInWater()) return false;
            retryAt = tickCount + PATH_RETRY_TICKS;
            Vec3 side = position().subtract(target.position()).multiply(1, 0, 1).normalize();
            Vec3 staging = target.position().add(side.scale(APPROACH_DISTANCE));
            BlockPos column = BlockPos.containing(staging);
            if (!LibUtils.hasChunkAt(level(), column)) return false;
            BlockPos surface = level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, column).below();
            if (!level().getFluidState(surface).is(FluidTags.WATER)
                    || target.getY() > surface.getY() + 1 + balance.leapReachAboveWater())
                return false;
            launchPoint = surface;
            for (int depth = 1; depth < APPROACH_DEPTH && level().getFluidState(launchPoint.below()).is(FluidTags.WATER); depth++)
                launchPoint = launchPoint.below();
            approach = getNavigation().createPath(launchPoint, 0);
            return approach != null && approach.canReach();
        }

        @Override
        public void start() {
            if (approach != null) getNavigation().moveTo(approach, 1.2);
        }

        @Override
        public boolean canContinueToUse() {
            LivingEntity target = prey;
            return target != null && (ownerId == null || target == getTarget()) && target.isAlive() && !hasSwimmingTarget() && !target.isInWaterOrBubble() && tickCount >= nextLeap && (onGround() && !isInWater() || launchPoint != null
                    && isInWater() && (!getNavigation().isDone() || launchPoint.distToCenterSqr(position()) <= 2.25)
                    && launchPoint.distToCenterSqr(target.getX(), launchPoint.getY(), target.getZ()) < 144);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity target = prey;
            if (target == null || tickCount < nextLeap) return;
            if ((isInWater() || !onGround()) && (launchPoint == null || launchPoint.distToCenterSqr(position()) > 2.25))
                return;
            getNavigation().stop();
            Vec3 horizontal = target.position().subtract(position()).multiply(1, 0, 1).normalize();
            if (horizontal.lengthSqr() > 0) {
                boolean aligned = Vec3.directionFromRotation(0, yBodyRot).dot(horizontal) >= LEAP_ALIGNMENT;
                faceCombatDirection(horizontal, 20, 0);
                if (!aligned) return;
            }
            setDeltaMovement(horizontal.scale(balance.leapSpeed()).add(0, balance.leapLift(), 0));
            hasImpulse = true;
            nextLeap = tickCount + balance.leapCooldown();
        }

        @Override
        public void stop() {
            getNavigation().stop();
            prey = null;
            approach = null;
            launchPoint = null;
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "swim", 0, state -> state.setAndContinue(SWIM)));
    }

    /// @param lifetimeTicks       鲨鱼龙的最大存续时间，单位刻。
    /// @param leapReachAboveWater 超过可跃击的水面高度时继续水下巡游，避免为碰不到的目标停在起跳点。
    /// @param leapCooldown        两次扑击之间的冷却时间，单位刻。
    /// @param leapSpeed           扑击的水平初速度，单位格/刻。
    /// @param leapLift            扑击的竖直初速度，单位格/刻。
    /// @param launchSpeed         从龙卷发射时的初速度，单位格/刻。
    public record Balance(
            int lifetimeTicks, double leapReachAboveWater, int leapCooldown, double leapSpeed,
            double leapLift,
            double launchSpeed
    ) implements CreatureAttributeBuilder.BossBalance {}
}
