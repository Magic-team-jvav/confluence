package org.confluence.mod.common.item.yoyo;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import org.confluence.lib.common.component.ModRarity;
import org.confluence.mod.common.entity.yoyo.YoyoEntity;
import org.confluence.mod.common.init.ModEffects;
import org.confluence.mod.common.init.item.ModItems;

public final class HelFireYoyoItem extends YoyoItem {
    private final int minEffectTicks;
    private final int maxEffectTicks;

    /// @param rarity         物品稀有度。
    /// @param damage         球体的基础接触伤害。
    /// @param range          基础绳长，单位为格。
    /// @param speed          追踪速度上限，单位为格/刻。
    /// @param lifetimeTicks  基础滞空时间，单位为刻。0 表示不限时。
    /// @param knockback      基础击退值，抛出时除以 6 再加上玩家的击退属性。
    /// @param minEffectTicks 效果最短持续时间，单位为刻。
    /// @param maxEffectTicks 效果最长持续时间，单位为刻，包含上限。
    public HelFireYoyoItem(
            ModRarity rarity, float damage, float range, float speed, int lifetimeTicks, float knockback,
            int minEffectTicks, int maxEffectTicks
    ) {
        super(ModItems.unbreakable(), rarity, damage, range, speed, lifetimeTicks, knockback);
        this.minEffectTicks = minEffectTicks;
        this.maxEffectTicks = maxEffectTicks;
    }

    @Override
    protected void onHitTarget(YoyoEntity yoyo, ServerPlayer owner, LivingEntity target) {
        target.addEffect(new MobEffectInstance(ModEffects.HELLFIRE, minEffectTicks + owner.getRandom().nextInt(maxEffectTicks - minEffectTicks + 1)), owner);
    }

    @Override
    public boolean fullBright() {return true;}

    @Override
    protected Component effectTooltip() {return Component.translatable("tooltip.confluence.yoyo.hellfire");}
}
