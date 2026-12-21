package org.confluence.mod.common.entity.ai.bt.leaf;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.phys.Vec3;
import org.confluence.lib.util.LibUtils;
import org.confluence.mod.common.entity.ai.bt.BTNode;
import org.confluence.mod.common.entity.ai.bt.BTStatus;
import org.confluence.mod.common.entity.monster.BaseMonster;

/// 持弓敌怪的完整远程作战周期。
///
/// 该节点统一处理可见性、转向、拉弓、射击冷却和射后走位。状态集中在同一个节点中，
/// 避免行为树每刻重启拉弓过程；具体箭实体仍由
/// {@link SpawnArrowAction} 创建。
///
/// 节点只在目标有效且实体仍持有弓时运行。失去弓后返回失败，由实体行为树切换到近战分支。
public final class BowCombatAction extends BTNode {
    private static final int REQUIRED_VISIBLE_TICKS = 5;

    private final BaseMonster mob;
    private final double movementSpeed;
    private final int normalAttackInterval;
    private final int hardAttackInterval;
    private final double attackRadiusSqr;
    private final int drawDuration;
    private final float arrowVelocity;

    private int visibleTicks;
    private int lostSightTicks;
    private final GameTickCooldown cooldown = new GameTickCooldown();
    private int repositionTicks;
    private boolean active;

    public BowCombatAction(BaseMonster mob, double movementSpeed, int normalAttackInterval, int hardAttackInterval, double attackRadius, int drawDuration, float arrowVelocity) {
        if (movementSpeed <= 0.0 || normalAttackInterval <= 0 || hardAttackInterval <= 0
                || attackRadius <= 0.0 || drawDuration <= 0 || arrowVelocity <= 0.0F) {
            throw new IllegalArgumentException("Bow combat timing and radius must be positive");
        }
        this.mob = mob;
        this.movementSpeed = movementSpeed;
        this.normalAttackInterval = normalAttackInterval;
        this.hardAttackInterval = hardAttackInterval;
        this.attackRadiusSqr = attackRadius * attackRadius;
        this.drawDuration = drawDuration;
        this.arrowVelocity = arrowVelocity;
    }

    @Override
    public boolean canStart() {
        return hasCombatTarget();
    }

    @Override
    public void start() {
        active = hasCombatTarget();
        visibleTicks = 0;
        lostSightTicks = 0;
        repositionTicks = 0;
    }

    @Override
    public BTStatus execute() {
        LivingEntity target = mob.getTarget();
        if (!hasCombatTarget()) {
            return BTStatus.FAILURE;
        }

        mob.setAggressive(true);
        boolean canSee = mob.getSensing().hasLineOfSight(target);
        if (canSee) {
            visibleTicks++;
            lostSightTicks = 0;
        } else {
            visibleTicks = 0;
            lostSightTicks++;
        }
        double distanceSqr = mob.distanceToSqr(target);

        if (distanceSqr > attackRadiusSqr || visibleTicks < REQUIRED_VISIBLE_TICKS) {
            repositionTicks = 0;
            mob.getNavigation().moveTo(target, movementSpeed);
        } else if (repositionTicks > 0) {
            repositionTicks--;
        } else if (!mob.getNavigation().isDone()) {
            mob.getNavigation().stop();
        }
        if (canSee) mob.aimAt(target, 30, 30);

        if (mob.isUsingItem()) {
            if (!canSee && lostSightTicks > 60) {
                mob.stopUsingItem();
                cooldown.restart(mob.level().getGameTime(), 10);
                return BTStatus.RUNNING;
            }
            if (canSee && mob.getTicksUsingItem() >= drawDuration && mob.isAimingAt(target))
                fire(target, distanceSqr);
            return BTStatus.RUNNING;
        }

        if (cooldown.isReady(mob.level().getGameTime()) && canSee) {
            InteractionHand bowHand = ProjectileUtil.getWeaponHoldingHand(mob, item -> item instanceof BowItem);
            mob.startUsingItem(bowHand);
        }
        return BTStatus.RUNNING;
    }

    @Override
    public void stop() {
        if (!active) return;
        stopCombat();
        mob.getNavigation().stop();
        active = false;
    }

    private boolean hasCombatTarget() {
        LivingEntity target = mob.getTarget();
        return target != null && target.isAlive() && mob.canAttack(target) && isHoldingBow();
    }

    private boolean isHoldingBow() {
        return mob.isHolding(stack -> stack.getItem() instanceof BowItem);
    }

    private void fire(LivingEntity target, double distanceSqr) {
        int chargeTicks = mob.getTicksUsingItem();
        mob.stopUsingItem();
        SpawnArrowAction shot = SpawnArrowAction.mobBowShot(mob, BowItem.getPowerForTime(chargeTicks), arrowVelocity);
        shot.start();
        if (shot.execute() == BTStatus.SUCCESS) {
            cooldown.restart(mob.level().getGameTime(), LibUtils.isMaster(mob.level()) ? hardAttackInterval : normalAttackInterval);
            choosePostShotMovement(target, distanceSqr);
        } else {
            cooldown.restart(mob.level().getGameTime(), 1);
        }
    }

    private void choosePostShotMovement(LivingEntity target, double distanceSqr) {
        Vec3 destination;
        double speed;
        if (distanceSqr < 25.0) {
            destination = LandRandomPos.getPosAway(mob, 5, 5, target.position());
            speed = movementSpeed * 1.2;
        } else if (distanceSqr > 49.0) {
            destination = LandRandomPos.getPosTowards(mob, 7, 5, target.position());
            speed = movementSpeed;
        } else {
            destination = LandRandomPos.getPos(mob, 3, 2);
            speed = movementSpeed * 0.9;
        }
        if (destination != null) {
            mob.getNavigation().moveTo(destination.x, destination.y, destination.z, speed);
            repositionTicks = 20;
        }
    }

    private void stopCombat() {
        if (mob.isUsingItem()) {
            mob.stopUsingItem();
        }
        mob.setAggressive(false);
        visibleTicks = 0;
        lostSightTicks = 0;
        repositionTicks = 0;
    }
}
