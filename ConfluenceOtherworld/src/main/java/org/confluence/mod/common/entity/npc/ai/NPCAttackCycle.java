package org.confluence.mod.common.entity.npc.ai;

import java.util.List;

/// 同一自卫目标的准备、连续出手与冷却。切换目标只能取消未完成的动作，不能清除已产生的冷却。
final class NPCAttackCycle {
    enum Phase {
        /// 冷却中，或暂时无法瞄准。
        WAIT,
        /// 前摇首刻，触发一次职业动作。
        BEGIN,
        /// 已进入前摇，尚未出手。
        PREPARE,
        /// 本轮第一击或投掷动画起手。
        STRIKE,
        /// 两次连续出手之间保持瞄准。
        HOLD,
        /// 连射或延迟投掷的实际出手帧。
        FOLLOW_UP
    }

    private long nextAttack;
    private long preparedAt = -1;
    private long startedAt;
    private int followUp = -1;

    void interruptPreparation() {
        preparedAt = -1;
        followUp = -1;
    }

    /// 近战职业仅在下一次前摇尚不能开始时后撤。
    boolean isCoolingDown(long now, NPCCombatValues values) {
        return followUp < 0 && now + values.windupTicks() < nextAttack;
    }

    Phase advance(long now, boolean canAim, NPCCombatValues values, List<Integer> offsets) {
        if (!canAim) {
            interruptPreparation();
            return Phase.WAIT;
        }
        if (followUp >= 0) {
            if (now - startedAt < offsets.get(followUp)) return Phase.HOLD;
            if (++followUp == offsets.size()) followUp = -1;
            nextAttack = now + values.attackInterval();
            return Phase.FOLLOW_UP;
        }
        if (isCoolingDown(now, values)) return Phase.WAIT;
        if (preparedAt < 0 && values.windupTicks() > 0) {
            preparedAt = now + values.windupTicks();
            return Phase.BEGIN;
        }
        if (now < preparedAt || now < nextAttack) return Phase.PREPARE;
        preparedAt = -1;
        startedAt = now;
        nextAttack = now + values.attackInterval();
        if (!offsets.isEmpty()) followUp = 0;
        return Phase.STRIKE;
    }
}
