package org.confluence.mod.common.entity.npc.ai;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.confluence.lib.util.LibEntityUtils;
import org.confluence.mod.common.entity.npc.BaseNPC;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

/// 城镇 NPC 只在附近存在敌人时自卫，并在敌人贴身时后撤；不会主动追击目标。
public final class NPCDefenseGoal extends Goal {
    /// 敌人短暂被遮挡时保留目标的时间，单位 tick；遮挡期间不发动攻击。
    private static final int LOST_SIGHT_TICKS = 20;
    /// 最近五秒内的攻击者在自卫范围内且可见时优先成为目标。
    private static final int RECENT_ATTACKER_TICKS = 100;
    /// 后撤路径最短重算间隔，单位 tick。
    private static final int RETREAT_REPATH_TICKS = 10;
    private static final int RETARGET_INTERVAL = 5;

    private final BaseNPC npc;
    private final NPCAttackCycle attackCycle = new NPCAttackCycle();
    private @Nullable NPCCombatTarget target;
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
        if (!npc.canDefendSelf()) return false;
        NPCCombatValues values = npc.combatValues();
        if (detectionRange(values) <= 0) return false;
        this.target = findTarget(values);
        return target != null;
    }

    /// 目标仍有效、未长期失去视线时持续执行。
    @Override
    public boolean canContinueToUse() {
        if (
                !npc.canDefendSelf() || target == null ||
                        !isValid(target.owner()) || lostSightTicks >= LOST_SIGHT_TICKS
        ) {
            return false;
        }
        double range = detectionRange(npc.combatValues());
        if (target.distanceSqr(npc) <= range * range && LibEntityUtils.canHit(npc, target.hitbox())) {
            return true;
        }
        return retarget(npc.combatValues());
    }

    /// 记录本轮敌人并进入注册项指定的攻击准备阶段。
    @Override
    public void start() {
        if (target != null) engage(target);
    }

    /// 清理本目标拥有的路径和战斗目标，不影响其他系统后来设置的新目标。
    @Override
    public void stop() {
        npc.getNavigation().stop();
        npc.stopUsingItem();
        if (target != null && npc.getTarget() == target.owner()) {
            npc.setTarget(null);
        }
        npc.setAggressive(false);
        this.target = null;
        attackCycle.interruptPreparation();
        this.retreatRepath = 0;
        this.lostSightTicks = 0;
    }

    /// 后撤、朝向和攻击冷却均需要逐 tick 更新。
    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    /// 每刻跟踪受击部位，首发和连射共用同一套出手条件。
    @Override
    public void tick() {
        if (target == null) return;
        NPCCombatValues values = npc.combatValues();
        boolean visible = target.visible(npc);
        if (!visible && lostSightTicks % RETARGET_INTERVAL == 0) {
            visible = retarget(values);
        }
        this.lostSightTicks = visible ? 0 : lostSightTicks + 1;
        boolean aimed = npc.aimAt(target.aim(npc));
        double distanceSqr = target.distanceSqr(npc);
        boolean inRange = distanceSqr <= values.attackRange() * values.attackRange();
        boolean canAttack = visible && inRange && aimed && npc.getTarget() == target.owner() && target.owner().isAlive() && LibEntityUtils.canMobHit(npc, target.hitbox());
        NPCAttackCycle.Phase phase = attackCycle.advance(npc.tickCount, canAttack, values, npc.npcStats().followUpTicks());
        npc.setAggressive(phase != NPCAttackCycle.Phase.WAIT);
        boolean preparingMelee = npc.holdsGround() && phase != NPCAttackCycle.Phase.WAIT;
        if (!preparingMelee && npc.getInteractingPlayer() == null && distanceSqr < values.retreatRange() * values.retreatRange()) {
            retreatFromTarget();
        } else {
            npc.getNavigation().stop();
        }

        if (phase == NPCAttackCycle.Phase.BEGIN) npc.beginAttack();
        if (phase == NPCAttackCycle.Phase.BEGIN || phase == NPCAttackCycle.Phase.PREPARE) {
            if (npc.getMainHandItem().getItem() instanceof BowItem && !npc.isUsingItem()) {
                npc.startUsingItem(InteractionHand.MAIN_HAND);
            }
        } else {
            npc.stopUsingItem();
            if (phase == NPCAttackCycle.Phase.STRIKE) {
                npc.performAttack(target, values);
            } else if (phase == NPCAttackCycle.Phase.FOLLOW_UP) {
                npc.performFollowUp(target, values);
            }
        }
    }

    /// 换目标时重新瞄准，上一击的冷却仍然有效。
    private void engage(NPCCombatTarget enemy) {
        this.target = enemy;
        this.lostSightTicks = 0;
        this.retreatRepath = 0;
        npc.getNavigation().stop();
        npc.stopUsingItem();
        npc.setTarget(enemy.owner());
        attackCycle.interruptPreparation();
    }

    private boolean retarget(NPCCombatValues values) {
        NPCCombatTarget next = findTarget(values);
        if (next == null) return false;
        // 相邻体节经过时延续同一次攻击。
        if (target != null && next.owner() == target.owner()) {
            this.target = next;
        } else {
            engage(next);
        }
        return true;
    }

    private @Nullable NPCCombatTarget findTarget(NPCCombatValues values) {
        double range = detectionRange(values);
        AABB area = npc.getBoundingBox().inflate(range);
        LivingEntity attacker = npc.tickCount - npc.getLastHurtByMobTimestamp() < RECENT_ATTACKER_TICKS ? npc.getLastHurtByMob() : null;
        NPCCombatTarget best = null;
        double nearest = range * range;
        for (Entity hitbox : LibEntityUtils.queryHitCandidates(npc.level(), npc, area, LibEntityUtils::acceptsDirectHit)) {
            LivingEntity owner = LibEntityUtils.logicalLivingTarget(hitbox);
            if (!isValid(owner) || !LibEntityUtils.canHit(npc, hitbox)) {
                continue;
            }
            NPCCombatTarget candidate = new NPCCombatTarget(owner, hitbox);
            double distance = candidate.distanceSqr(npc);
            if (distance > range * range) continue;
            boolean preferred = owner == attacker;
            boolean defending = best != null && best.owner() == attacker;
            if (defending && !preferred) continue;
            if (preferred == defending && distance > nearest) continue;
            if (!candidate.visible(npc)) continue;
            best = candidate;
            nearest = distance;
        }
        return best;
    }

    /// NPC 只把仍存活的敌对生物作为自卫目标，不攻击玩家或其他城镇 NPC。
    private boolean isValid(@Nullable LivingEntity candidate) {
        return candidate != null && candidate.isAlive() && candidate instanceof Enemy && npc.canAttack(candidate);
    }

    /// 自卫时不会追击，射程外的敌人不应占用攻击目标。
    private double detectionRange(NPCCombatValues values) {
        double range = values.attackRange() > 0 ? values.attackRange() : values.retreatRange();
        return Math.min(npc.getAttributeValue(Attributes.FOLLOW_RANGE), range);
    }

    /// 每十 tick 重新寻找一次远离目标的可达位置，不主动计算接近敌人的路径。
    private void retreatFromTarget() {
        if (--retreatRepath > 0 || target == null) return;
        this.retreatRepath = RETREAT_REPATH_TICKS;
        if (!npc.getNavigation().isDone()) return;
        Vec3 destination = DefaultRandomPos.getPosAway(npc, 8, 4, target.aim(npc));
        if (destination != null) {
            npc.getNavigation().moveTo(destination.x, destination.y, destination.z, 1.1);
        }
    }
}
