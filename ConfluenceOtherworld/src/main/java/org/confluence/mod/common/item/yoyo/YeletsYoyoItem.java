package org.confluence.mod.common.item.yoyo;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import org.confluence.lib.common.component.ModRarity;
import org.confluence.mod.common.entity.yoyo.YoyoEntity;
import org.confluence.mod.common.init.ModEffects;
import org.confluence.mod.common.init.item.ModItems;

public final class YeletsYoyoItem extends YoyoItem {
    private final int effectTicks;

    /// @param rarity        物品稀有度。
    /// @param damage        球体的基础接触伤害。
    /// @param range         基础绳长，单位为格。
    /// @param speed         追踪速度上限，单位为格/刻。
    /// @param lifetimeTicks 基础滞空时间，单位为刻。0 表示不限时。
    /// @param knockback     基础击退值，抛出时除以 6 再加上玩家的击退属性。
    /// @param effectTicks   酸性毒液持续时间，单位为刻。
    public YeletsYoyoItem(
            ModRarity rarity, float damage, float range, float speed, int lifetimeTicks, float knockback,
            int effectTicks
    ) {
        super(ModItems.unbreakable(), rarity, damage, range, speed, lifetimeTicks, knockback);
        this.effectTicks = effectTicks;
    }

    @Override
    protected void onHitTarget(YoyoEntity yoyo, ServerPlayer owner, LivingEntity target) {
        target.addEffect(new MobEffectInstance(ModEffects.ACID_VENOM, effectTicks), owner);
    }

    @Override
    protected Component effectTooltip() {return Component.translatable("tooltip.confluence.yoyo.venom");}
}
