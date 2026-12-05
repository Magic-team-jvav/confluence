package org.confluence.mod.common.entity.npc.ai;

/// 出手间隔从上次出手算起。失去射程或视线时重新准备，已经产生的冷却继续计时。
final class NPCAttackCycle {
    enum Phase {WAIT, PREPARE, STRIKE}

    private long nextAttack;
    private long preparedAt = -1;

    void interruptPreparation() {
        preparedAt = -1;
    }

    Phase advance(long now, boolean canAim, int windup, int interval) {
        if (!canAim || now + windup < nextAttack) {
            interruptPreparation();
            return Phase.WAIT;
        }
        if (preparedAt < 0) preparedAt = now + windup;
        if (now < preparedAt || now < nextAttack) return Phase.PREPARE;
        nextAttack = now + interval;
        interruptPreparation();
        return Phase.STRIKE;
    }
}
