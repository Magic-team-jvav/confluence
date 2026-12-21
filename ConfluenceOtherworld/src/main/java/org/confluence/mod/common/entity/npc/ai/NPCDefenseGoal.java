package org.confluence.mod.common.entity.npc.ai;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.confluence.lib.util.LibEntityUtils;
import org.confluence.mod.common.entity.ai.CombatLookControl;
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
    /// 只保留命中部位。攻击对象以 Mob.getTarget() 为准。
    private @Nullable Entity hitbox;
    private int lastHurtTimestamp;
    private int nextRetreatCheck;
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
        NPCCombatTarget candidate = findTarget(values);
        hitbox = candidate == null ? null : candidate.hitbox();
        return hitbox != null;
    }

    @Override
    public boolean canContinueToUse() {
        return hitbox != null && npc.canDefendSelf() && isValid(npc.getTarget()) && lostSightTicks < LOST_SIGHT_TICKS;
    }

    @Override
    public void start() {
        if (hitbox != null) engage(LibEntityUtils.logicalLivingTarget(hitbox));
    }

    @Override
    public void stop() {
        if (hitbox != null) disengage();
    }

    private void disengage() {
        npc.getNavigation().stop();
        npc.stopUsingItem();
        if (hitbox != null && npc.getTarget() == LibEntityUtils.logicalLivingTarget(hitbox))
            npc.setTarget(null);
        npc.setAggressive(false);
        npc.setDefending(false);
        hitbox = null;
        attackCycle.interruptPreparation();
        nextRetreatCheck = 0;
        lostSightTicks = 0;
    }

    /// 后撤、朝向和攻击冷却均需要逐 tick 更新。
    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    /// 每刻跟踪受击部位，首发和连射共用同一套出手条件。
    @Override
    public void tick() {
        NPCCombatValues values = npc.combatValues();
        NPCCombatTarget target = resolveTarget(values);
        if (target == null) {
            disengage();
            return;
        }
        if ((!npc.holdsGround() || attackCycle.isCoolingDown(npc.tickCount, values))
                && target.distanceSqr(npc) < values.retreatRange() * values.retreatRange()) {
            retreatFromTarget(target);
        } else {
            npc.getNavigation().stop();
        }
        npc.getLookControl().aimAt(target.aim(npc), 30, () -> attackAfterTurn(target, values));
    }

    /// 目标在本刻移动后仍须可见且处于实际视线内。换目标时不把前一个目标的动作转给新目标。
    private void attackAfterTurn(NPCCombatTarget target, NPCCombatValues values) {
        if (npc.getTarget() != target.owner() || hitbox != target.hitbox()) return;
        boolean visible = target.visible(npc);
        lostSightTicks = visible ? 0 : lostSightTicks + 1;
        boolean canAttack = visible && target.distanceSqr(npc) <= values.attackRange() * values.attackRange()
                && CombatLookControl.faces(npc, target.hitbox().getBoundingBox());
        NPCAttackCycle.Phase phase = attackCycle.advance(npc.tickCount, canAttack, values, npc.npcStats().followUpTicks());
        npc.setAggressive(phase != NPCAttackCycle.Phase.WAIT);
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

    /// 更换本体才取消前摇与连射，原有冷却继续计算。
    private void engage(@Nullable LivingEntity owner) {
        npc.getNavigation().stop();
        npc.stopUsingItem();
        npc.setAggressive(false);
        attackCycle.interruptPreparation();
        lostSightTicks = 0;
        nextRetreatCheck = 0;
        lastHurtTimestamp = npc.getLastHurtByMobTimestamp();
        if (npc.getTarget() != owner) npc.setTarget(owner);
        npc.setDefending(owner != null && npc.getTarget() == owner);
    }

    /// 每刻核对实体目标与部位归属。仅在受击、部位失效、离开范围或视线中断时重新搜索。
    private @Nullable NPCCombatTarget resolveTarget(NPCCombatValues values) {
        LivingEntity owner = npc.getTarget();
        if (!isValid(owner) || hitbox == null) return null;
        boolean switched = LibEntityUtils.logicalLivingTarget(hitbox) != owner;
        NPCCombatTarget current = switched ? null : new NPCCombatTarget(owner, hitbox);
        double range = detectionRange(values);
        if (current != null && (!LibEntityUtils.canHit(npc, hitbox) || current.distanceSqr(npc) > range * range)) {
            current = null;
        }
        int hurtTimestamp = npc.getLastHurtByMobTimestamp();
        if (current != null && lastHurtTimestamp == hurtTimestamp
                && (lostSightTicks == 0 || lostSightTicks % RETARGET_INTERVAL != 0)) return current;
        lastHurtTimestamp = hurtTimestamp;
        NPCCombatTarget next = findTarget(values);
        if (next == null) return current;
        if (switched || next.owner() != owner) engage(next.owner());
        if (npc.getTarget() != next.owner()) return null;
        hitbox = next.hitbox();
        return next;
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
        return candidate != null && candidate.level() == npc.level() && candidate.isAlive() && candidate instanceof Enemy && npc.canAttack(candidate);
    }

    /// 自卫时不会追击，射程外的敌人不应占用攻击目标。
    private double detectionRange(NPCCombatValues values) {
        double range = values.attackRange() > 0 ? values.attackRange() : values.retreatRange();
        return Math.min(npc.getAttributeValue(Attributes.FOLLOW_RANGE), range);
    }

    /// 每十 tick 重新寻找一次远离目标的可达位置，不主动计算接近敌人的路径。
    private void retreatFromTarget(NPCCombatTarget target) {
        if (npc.tickCount < nextRetreatCheck) return;
        nextRetreatCheck = npc.tickCount + RETREAT_REPATH_TICKS;
        Vec3 threat = target.aim(npc);
        if (npc.isRetreatingFrom(threat)) return;
        npc.getNavigation().stop();
        var path = npc.findRetreatPath(threat);
        if (path != null) npc.getNavigation().moveTo(path, 1.1);
    }
}
