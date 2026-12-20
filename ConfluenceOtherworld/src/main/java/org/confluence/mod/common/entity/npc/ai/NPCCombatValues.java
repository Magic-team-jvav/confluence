package org.confluence.mod.common.entity.npc.ai;

import net.minecraft.world.entity.ai.attributes.Attributes;
import org.confluence.mod.common.data.map.CreatureDefinition;
import org.confluence.mod.common.entity.npc.BaseNPC;

/// 出手时的数值快照。伤害已含进度加成，射程以格计，时间以刻计，速度以格/刻计。
public record NPCCombatValues(float damage, double attackRange, double retreatRange,
                              int windupTicks, int attackInterval, double projectileSpeed) {
    /// 合并实体当前属性、注册默认值和数据包覆盖，生成一次 AI 决策使用的数值快照。
    public static NPCCombatValues resolve(BaseNPC npc) {
        var behavior = npc.npcStats();
        CreatureDefinition.BehaviorOverrides overrides = npc.creatureDefinition().behavior();
        NPCCombatProgression progression = NPCCombatProgression.current();
        float damage = (float) (npc.getAttributeValue(Attributes.ATTACK_DAMAGE) * progression.damageScale(npc));
        int attackInterval = overrides.shotCooldownOr(behavior.attackInterval());
        return new NPCCombatValues(
                damage,
                overrides.attackRangeOr(behavior.attackRange()),
                overrides.retreatRangeOr(behavior.retreatRange()),
                overrides.windupTicksOr(behavior.windupTicks()),
                progression.intervalTicks(attackInterval),
                overrides.projectileSpeedOr(behavior.projectileSpeed())
        );
    }
}
