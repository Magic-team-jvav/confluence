package org.confluence.mod.common.item.yoyo;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.confluence.lib.common.component.ModRarity;
import org.confluence.mod.common.attachment.YoyoSession;
import org.confluence.mod.common.entity.yoyo.CascadeFireProjectile;
import org.confluence.mod.common.entity.yoyo.YoyoEntity;
import org.confluence.mod.common.init.entity.ModEntities;
import org.confluence.mod.common.init.item.ModItems;

public final class CascadeYoyoItem extends YoyoItem {
    private final int procDenominator;
    private final int minFireSeconds;
    private final int maxFireSeconds;
    private final int hitInterval;
    private final float projectileDamageMultiplier;
    private final double projectileSpeed;
    private final double projectileTargetRange;

    /// @param rarity                     物品稀有度。
    /// @param damage                     球体的基础接触伤害。
    /// @param range                      基础绳长，单位为格。
    /// @param speed                      追踪速度上限，单位为格/刻。
    /// @param lifetimeTicks              基础滞空时间，单位为刻。0 表示不限时。
    /// @param knockback                  基础击退值，抛出时除以 6 再加上玩家的击退属性。
    /// @param hitInterval                每累计多少次有绳命中发射一次火弹。
    /// @param procDenominator            球体和火弹命中时的点燃概率均为 1 / procDenominator。
    /// @param minFireSeconds             点燃的最短时间，单位为秒。
    /// @param maxFireSeconds             点燃的最长时间，单位为秒，包含上限。
    /// @param projectileDamageMultiplier 弹幕伤害相对球体伤害的倍率。
    /// @param projectileSpeed            弹幕初速度，单位为格/刻。
    /// @param projectileTargetRange      弹幕索敌范围，单位为格。
    public CascadeYoyoItem(
            ModRarity rarity, float damage, float range, float speed, int lifetimeTicks, float knockback,
            int hitInterval, int procDenominator, int minFireSeconds, int maxFireSeconds,
            float projectileDamageMultiplier, double projectileSpeed, double projectileTargetRange
    ) {
        super(ModItems.unbreakable(), rarity, damage, range, speed, lifetimeTicks, knockback);
        this.procDenominator = procDenominator;
        this.minFireSeconds = minFireSeconds;
        this.maxFireSeconds = maxFireSeconds;
        this.hitInterval = hitInterval;
        this.projectileDamageMultiplier = projectileDamageMultiplier;
        this.projectileSpeed = projectileSpeed;
        this.projectileTargetRange = projectileTargetRange;
    }

    @Override
    public boolean fullBright() {return true;}

    @Override
    protected Component effectTooltip() {return Component.translatable("tooltip.confluence.yoyo.cascade");}

    @Override
    protected void onHitTarget(YoyoEntity yoyo, ServerPlayer owner, LivingEntity target) {
        if (owner.getRandom().nextInt(procDenominator) == 0)
            target.igniteForSeconds(minFireSeconds + owner.getRandom().nextInt(maxFireSeconds - minFireSeconds + 1));
        if (!yoyo.isDetached()) {
            YoyoSession session = YoyoSession.of(owner);
            if (session.isSpecialHit(hitInterval))
                new CascadeFireProjectile(ModEntities.CASCADE_FIRE.get(), yoyo.level())
                        .configureIgnition(procDenominator, minFireSeconds, maxFireSeconds)
                        .shootAtNearest(yoyo, target, projectileDamageMultiplier, projectileSpeed, projectileTargetRange);
            session.countSpecialHit();
        }
    }
}
