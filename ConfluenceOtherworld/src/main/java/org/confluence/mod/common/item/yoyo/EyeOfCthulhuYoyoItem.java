package org.confluence.mod.common.item.yoyo;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.confluence.lib.common.component.ModRarity;
import org.confluence.mod.common.attachment.YoyoSession;
import org.confluence.mod.common.entity.yoyo.CthulhuEyeProjectile;
import org.confluence.mod.common.entity.yoyo.YoyoEntity;
import org.confluence.mod.common.init.entity.ModEntities;
import org.confluence.mod.common.init.item.ModItems;

public final class EyeOfCthulhuYoyoItem extends YoyoItem {
    private final float specialDamageMultiplier;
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
    /// @param hitInterval                每累计多少次命中触发一次特殊攻击。
    /// @param specialDamageMultiplier    触发特殊攻击时，本次接触伤害的倍率。
    /// @param projectileDamageMultiplier 弹幕伤害相对球体伤害的倍率。
    /// @param projectileSpeed            弹幕初速度，单位为格/刻。
    /// @param projectileTargetRange      弹幕索敌范围，单位为格。
    public EyeOfCthulhuYoyoItem(
            ModRarity rarity, float damage, float range, float speed, int lifetimeTicks, float knockback,
            int hitInterval, float specialDamageMultiplier, float projectileDamageMultiplier,
            double projectileSpeed, double projectileTargetRange
    ) {
        super(ModItems.unbreakable(), rarity, damage, range, speed, lifetimeTicks, knockback);
        this.specialDamageMultiplier = specialDamageMultiplier;
        this.hitInterval = hitInterval;
        this.projectileDamageMultiplier = projectileDamageMultiplier;
        this.projectileSpeed = projectileSpeed;
        this.projectileTargetRange = projectileTargetRange;
    }

    @Override
    protected void onHitTarget(YoyoEntity yoyo, ServerPlayer owner, LivingEntity target) {
        YoyoSession session = YoyoSession.of(owner);
        if (session.isSpecialHit(hitInterval))
            new CthulhuEyeProjectile(ModEntities.CTHULHU_EYE_PROJECTILE.get(), yoyo.level()).shootAtNearest(yoyo, target, projectileDamageMultiplier, projectileSpeed, projectileTargetRange);
        session.countSpecialHit();
    }

    @Override
    public float hitMultiplier(ServerPlayer owner) {return YoyoSession.of(owner).isSpecialHit(hitInterval) ? specialDamageMultiplier : 1;}

    @Override
    protected Component effectTooltip() {return Component.translatable("tooltip.confluence.yoyo.afterimage");}
}
