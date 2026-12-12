package org.confluence.mod.api.event.soulcerer;

import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import org.confluence.mod.common.soulcerer.skill.SoulSkillStack;

/**
 * 技能伤害与武器伤害合并后触发。修改后的数值用于本次伤害计算。
 */
public class SoulSkillDamageEvent extends PlayerEvent {
    private final SoulSkillStack skillStack;
    private final float skillDamage;
    private final float weaponDamage;
    private float amount;

    public SoulSkillDamageEvent(Player player, SoulSkillStack skillStack, float skillDamage, float weaponDamage) {
        super(player);
        this.skillStack = skillStack;
        this.skillDamage = skillDamage;
        this.weaponDamage = weaponDamage;
        this.amount = skillDamage + weaponDamage;
    }

    public SoulSkillStack getSkillStack() {
        return skillStack;
    }

    public float getSkillDamage() {
        return skillDamage;
    }

    public float getWeaponDamage() {
        return weaponDamage;
    }

    public float getAmount() {
        return amount;
    }

    /** 设置本次魂技进入伤害结算前的伤害值。 */
    public void setAmount(float amount) {
        this.amount = amount;
    }
}
