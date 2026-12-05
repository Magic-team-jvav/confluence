package org.confluence.mod.common.entity.npc.ai;

import org.confluence.lib.util.LibUtils;
import org.confluence.mod.common.data.saved.KillBoard;
import org.confluence.mod.common.data.spawner.NPCSpawner;
import org.confluence.mod.common.entity.npc.BaseNPC;

import java.util.List;
import java.util.function.Predicate;

/// 一次战斗决策使用同一份世界进度，伤害、防御和攻击周期按相同的击败记录结算。
public record NPCCombatProgression(int defense, double damageBonus, double intervalMultiplier) {
    private record Milestone(Predicate<KillBoard> reached, int defense, double damage) {}

    private static final List<Milestone> MILESTONES = List.of(
            // 困难模式前
            new Milestone(KillBoard::isKingSlimeDefeated, 2, 0.05),
            new Milestone(KillBoard::isEyeOfCthulhuDefeated, 2, 0.05),
            new Milestone(KillBoard::isEvilDefeated, 3, 0.10),
            new Milestone(KillBoard::isQueenBeeDefeated, 3, 0.10),
            new Milestone(KillBoard::isSkeletronDefeated, 3, 0.10),
            new Milestone(KillBoard::isDeerclopsDefeated, 3, 0.10),

            // 进入困难模式
            new Milestone(KillBoard::isFleshDefeated, 12, 0.40),
            new Milestone(KillBoard::isQueenSlimeDefeated, 6, 0.15),

            // 机械三王
            new Milestone(KillBoard::isDestroyerDefeated, 6, 0.15),
            new Milestone(KillBoard::isTwinsDefeated, 6, 0.15),
            new Milestone(KillBoard::isSkeletronPrimeDefeated, 6, 0.15),

            // 机械三王之后
            new Milestone(KillBoard::isPlanteraDefeated, 8, 0.15),
            new Milestone(KillBoard::isDukeFishronDefeated, 8, 0.15),
            new Milestone(KillBoard::isLunaticCultistDefeated, 20, 0.15)
    );

    public static NPCCombatProgression current() {
        NPCSpawner spawner = NPCSpawner.INSTANCE;
        int books = (spawner.isAdvancedCombatTechniquesUsed() ? 1 : 0)
                + (spawner.isAdvancedCombatTechniquesVolumeTwoUsed() ? 1 : 0);
        int defense = 0;
        double damage = books * 0.25;
        double interval = Math.pow(0.8, books);
        for (Milestone milestone : MILESTONES) {
            if (milestone.reached.test(KillBoard.INSTANCE)) {
                defense += milestone.defense;
                damage += milestone.damage;
                interval *= 0.985;
            }
        }
        return new NPCCombatProgression(defense, damage, interval);
    }

    public double damageScale(BaseNPC npc) {
        double difficulty = LibUtils.switchByDifficulty(npc.level(), 1.0, 1.5, 1.75, 2.0);
        return difficulty * (1.0 + damageBonus);
    }

    public int intervalTicks(int baseInterval) {
        return Math.max(1, (int) Math.round(baseInterval * intervalMultiplier));
    }
}
