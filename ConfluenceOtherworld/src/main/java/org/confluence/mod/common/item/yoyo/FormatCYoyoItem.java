package org.confluence.mod.common.item.yoyo;

import net.minecraft.network.chat.Component;
import org.confluence.lib.common.component.ModRarity;
import org.confluence.mod.common.init.item.ModItems;

public final class FormatCYoyoItem extends YoyoItem {
    private final float bonusCriticalChance;
    private final float criticalDamageMultiplier;

    /// @param rarity                   物品稀有度。
    /// @param damage                   球体的基础接触伤害。
    /// @param range                    基础绳长，单位为格。
    /// @param speed                    追踪速度上限，单位为格/刻。
    /// @param lifetimeTicks            基础滞空时间，单位为刻。0 表示不限时。
    /// @param knockback                基础击退值，抛出时除以 6 再加上玩家的击退属性。
    /// @param bonusCriticalChance      额外暴击率，0.1 表示增加 10 个百分点。
    /// @param criticalDamageMultiplier 暴击时的总伤害倍率。
    public FormatCYoyoItem(
            ModRarity rarity, float damage, float range, float speed, int lifetimeTicks, float knockback,
            float bonusCriticalChance, float criticalDamageMultiplier
    ) {
        super(ModItems.unbreakable(), rarity, damage, range, speed, lifetimeTicks, knockback);
        this.bonusCriticalChance = bonusCriticalChance;
        this.criticalDamageMultiplier = criticalDamageMultiplier;
    }

    @Override
    public float bonusCriticalChance() {return bonusCriticalChance;}

    @Override
    public float criticalDamageMultiplier() {return criticalDamageMultiplier;}

    @Override
    protected Component effectTooltip() {return Component.translatable("tooltip.confluence.yoyo.critical");}
}
