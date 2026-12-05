package org.confluence.mod.common.entity.npc.ai;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.confluence.mod.common.entity.npc.BaseNPC;

import java.util.Comparator;
import java.util.EnumSet;

/// 城镇 NPC 只在附近存在敌人时自卫，并在敌人贴身时后撤；不会主动追击目标。
public final class NPCDefenseGoal extends Goal {
    /// 敌人短暂被遮挡时保留目标的时间，单位 tick；遮挡期间不发动攻击。
    private static final int LOST_SIGHT_TICKS = 20;
    /// 最近五秒内的攻击者在自卫范围内且可见时优先成为目标。
    private static final int RECENT_ATTACKER_TICKS = 100;
    /// 后撤路径最短重算间隔，单位 tick。
    private static final int RETREAT_REPATH_TICKS = 10;
    private final BaseNPC npc;
    private LivingEntity target;
    private final NPCAttackCycle attackCycle = new NPCAttackCycle();
    private int retreatRepath;
    private int lostSightTicks;

    /// 创建同时占用移动和视线控制的自卫目标，防止闲逛目标覆盖后撤路径。
    public NPCDefenseGoal(BaseNPC npc) {
        this.npc = npc;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    /// 附近存在合法目标且允许自卫时启动。
    @Override
    public boolean canUse() {
        if (!npc.getCombatProfile().reactsToEnemies(npc) || !npc.canDefendSelf()) return false;
        target = findTarget();
        return target != null;
    }

    /// 目标仍有效、未长期失去视线时持续执行。
    @Override
    public boolean canContinueToUse() {
        if (!npc.canDefendSelf() || !isValid(target)
                || lostSightTicks >= LOST_SIGHT_TICKS)
            return false;
        NPCCombatProfile.Values values = npc.getCombatProfile().values(npc);
        double range = detectionRange(values);
        return npc.distanceToSqr(target) <= range * range;
    }

    /// 记录本轮敌人并进入注册项指定的攻击准备阶段。
    @Override
    public void start() {
        npc.setTarget(target);
        attackCycle.interruptPreparation();
        lostSightTicks = 0;
    }

    /// 清理本目标拥有的路径和战斗目标，不影响其他系统后来设置的新目标。
    @Override
    public void stop() {
        npc.getNavigation().stop();
        npc.stopUsingItem();
        if (npc.getTarget() == target) npc.setTarget(null);
        target = null;
        attackCycle.interruptPreparation();
        retreatRepath = 0;
        lostSightTicks = 0;
    }

    /// 后撤、朝向和攻击冷却均需要逐 tick 更新。
    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    /// 面向敌人、在贴身时后撤，并仅在射程和视线均满足时执行配置动作。
    @Override
    public void tick() {
        if (target == null) return;
        NPCCombatProfile profile = npc.getCombatProfile();
        NPCCombatProfile.Values values = profile.values(npc);
        npc.getLookControl().setLookAt(target, 30, 30);

        double distanceSqr = npc.distanceToSqr(target);
        boolean visible = npc.getSensing().hasLineOfSight(target);
        lostSightTicks = visible ? 0 : lostSightTicks + 1;
        boolean inRange = distanceSqr <= values.attackRange() * values.attackRange();
        NPCAttackCycle.Phase phase = attackCycle.advance(npc.tickCount, visible && inRange,
                values.prepareTime(), values.attackInterval());
        boolean preparingMelee = profile.attack().holdsGround() && phase != NPCAttackCycle.Phase.WAIT;
        if (!preparingMelee && npc.getInteractingPlayer() == null
                && distanceSqr < values.retreatRange() * values.retreatRange()) {
            retreatFromTarget();
        } else {
            npc.getNavigation().stop();
        }

        if (phase == NPCAttackCycle.Phase.PREPARE) {
            if (npc.getMainHandItem().getItem() instanceof BowItem && !npc.isUsingItem()) {
                npc.startUsingItem(InteractionHand.MAIN_HAND);
            }
        } else {
            npc.stopUsingItem();
            if (phase == NPCAttackCycle.Phase.STRIKE) profile.attack().perform(npc, target, values);
        }
    }

    /// 在属性索敌上限和实际战斗距离的较小值内选择最近敌人，避免远处敌人冻结 NPC 闲逛。
    private LivingEntity findTarget() {
        NPCCombatProfile.Values values = npc.getCombatProfile().values(npc);
        double range = detectionRange(values);
        LivingEntity attacker = npc.getLastHurtByMob();
        if (npc.tickCount - npc.getLastHurtByMobTimestamp() < RECENT_ATTACKER_TICKS
                && isValid(attacker) && npc.distanceToSqr(attacker) <= range * range
                && npc.getSensing().hasLineOfSight(attacker)) return attacker;
        AABB area = npc.getBoundingBox().inflate(range, range * 0.5, range);
        return npc.level().getEntitiesOfClass(LivingEntity.class, area, candidate -> isValid(candidate)
                        && npc.distanceToSqr(candidate) <= range * range
                        && npc.getSensing().hasLineOfSight(candidate)).stream()
                .min(Comparator.comparingDouble(npc::distanceToSqr)).orElse(null);
    }

    /// NPC 只把仍存活的敌对生物作为自卫目标，不攻击玩家或其他城镇 NPC。
    private boolean isValid(LivingEntity candidate) {
        return candidate != null && candidate.isAlive() && candidate instanceof Enemy && npc.canAttack(candidate);
    }

    /// 取属性索敌上限和实际战斗距离的较小值，作为目标的启动与持续范围。
    private double detectionRange(NPCCombatProfile.Values values) {
        return Math.min(npc.getAttributeValue(Attributes.FOLLOW_RANGE),
                Math.max(values.attackRange(), values.retreatRange()) + 2);
    }

    /// 每十 tick 重新寻找一次远离目标的可达位置，不主动计算接近敌人的路径。
    private void retreatFromTarget() {
        if (--retreatRepath > 0 || target == null) return;
        retreatRepath = RETREAT_REPATH_TICKS;
        if (!npc.getNavigation().isDone()) return;
        Vec3 destination = DefaultRandomPos.getPosAway(npc, 8, 4, target.position());
        if (destination != null)
            npc.getNavigation().moveTo(destination.x, destination.y, destination.z, 1.1);
    }

}
