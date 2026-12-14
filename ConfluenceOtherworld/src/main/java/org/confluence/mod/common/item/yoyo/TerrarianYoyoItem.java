package org.confluence.mod.common.item.yoyo;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.item.ItemStack;
import org.confluence.lib.common.component.ModRarity;
import org.confluence.mod.common.entity.yoyo.TerrarianProjectile;
import org.confluence.mod.common.entity.yoyo.YoyoEntity;
import org.confluence.mod.common.init.item.ModItems;
import org.confluence.mod.mixed.Immunity;

public final class TerrarianYoyoItem extends YoyoItem implements Immunity {
    private final int shotInterval;
    private final int immunityTicks;
    private final float bonusCriticalChance;
    private final float projectileDamageMultiplier;
    private final double projectileSpeed;
    private final double projectileTargetRange;

    /// @param rarity                     物品稀有度。
    /// @param damage                     球体的基础接触伤害。
    /// @param range                      基础绳长，单位为格。
    /// @param speed                      追踪速度上限，单位为格/刻。
    /// @param lifetimeTicks              基础滞空时间，单位为刻。0 表示不限时。
    /// @param knockback                  基础击退值，抛出时除以 6 再加上玩家的击退属性。
    /// @param shotInterval               每个球独立计算的弹幕发射间隔，单位为刻。
    /// @param immunityTicks              球体对同一目标的接触伤害间隔，单位为刻。
    /// @param bonusCriticalChance        额外暴击率，0.1 表示增加 10 个百分点。
    /// @param projectileDamageMultiplier 弹幕伤害相对球体伤害的倍率。
    /// @param projectileSpeed            弹幕初速度，单位为格/刻。
    /// @param projectileTargetRange      弹幕索敌范围，单位为格。
    public TerrarianYoyoItem(
            ModRarity rarity, float damage, float range, float speed, int lifetimeTicks, float knockback,
            int shotInterval, int immunityTicks, float bonusCriticalChance,
            float projectileDamageMultiplier, double projectileSpeed, double projectileTargetRange
    ) {
        super(ModItems.unbreakable(), rarity, damage, range, speed, lifetimeTicks, knockback);
        this.shotInterval = shotInterval;
        this.immunityTicks = immunityTicks;
        this.bonusCriticalChance = bonusCriticalChance;
        this.projectileDamageMultiplier = projectileDamageMultiplier;
        this.projectileSpeed = projectileSpeed;
        this.projectileTargetRange = projectileTargetRange;
    }

    /// 主球、副球和脱手球各自按存活刻数计时。
    @Override
    public void tickAttack(YoyoEntity yoyo) {
        if (yoyo.tickCount % shotInterval == 0)
            TerrarianProjectile.shootAtNearest(yoyo, projectileDamageMultiplier, projectileSpeed, projectileTargetRange);
    }

    @Override
    public Immunity hitImmunity(ServerPlayer owner) {return this;}

    @Override
    public Type confluence$getImmunityType() {return Type.STATIC;}

    @Override
    public int confluence$getImmunityDuration(DamageSource source) {return immunityTicks;}

    @Override
    public float bonusCriticalChance() {return bonusCriticalChance;}

    @Override
    public boolean fullBright() {return true;}

    @Override
    public double getTooltipAttackSpeed(ItemStack stack, double attributeValue) {
        return 20.0 / immunityTicks;
    }

    @Override
    protected Component effectTooltip() {return Component.translatable("tooltip.confluence.yoyo.terrarian");}
}
