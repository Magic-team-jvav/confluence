package org.confluence.mod.common.item.yoyo;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.confluence.lib.common.component.ModRarity;
import org.confluence.mod.common.attachment.YoyoSession;
import org.confluence.mod.common.entity.yoyo.ChikCrystalProjectile;
import org.confluence.mod.common.entity.yoyo.YoyoEntity;
import org.confluence.mod.common.init.entity.ModEntities;
import org.confluence.mod.common.init.item.ModItems;

public final class ChikYoyoItem extends YoyoItem {
    private final float specialDamageMultiplier;
    private final int hitInterval;
    private final int shardCount;
    private final float projectileDamageMultiplier;
    private final double projectileSpeed;
    private final int projectileImmunityTicks;

    /// @param rarity                     物品稀有度。
    /// @param damage                     球体的基础接触伤害。
    /// @param range                      基础绳长，单位为格。
    /// @param speed                      追踪速度上限，单位为格/刻。
    /// @param lifetimeTicks              基础滞空时间，单位为刻。0 表示不限时。
    /// @param knockback                  基础击退值，抛出时除以 6 再加上玩家的击退属性。
    /// @param hitInterval                每累计多少次命中触发一次特殊攻击。
    /// @param shardCount                 每次特殊攻击发射的碎片数量。
    /// @param specialDamageMultiplier    触发特殊攻击时，本次接触伤害的倍率。
    /// @param projectileDamageMultiplier 弹幕伤害相对球体伤害的倍率。
    /// @param projectileSpeed            弹幕初速度，单位为格/刻。
    /// @param projectileImmunityTicks    碎片对同一目标的伤害间隔，单位为刻。
    public ChikYoyoItem(
            ModRarity rarity, float damage, float range, float speed, int lifetimeTicks, float knockback,
            int hitInterval, int shardCount, float specialDamageMultiplier,
            float projectileDamageMultiplier, double projectileSpeed, int projectileImmunityTicks
    ) {
        super(ModItems.unbreakable(), rarity, damage, range, speed, lifetimeTicks, knockback);
        this.specialDamageMultiplier = specialDamageMultiplier;
        this.hitInterval = hitInterval;
        this.shardCount = shardCount;
        this.projectileDamageMultiplier = projectileDamageMultiplier;
        this.projectileSpeed = projectileSpeed;
        this.projectileImmunityTicks = projectileImmunityTicks;
    }

    @Override
    protected void onHitTarget(YoyoEntity yoyo, ServerPlayer owner, LivingEntity target) {
        YoyoSession session = YoyoSession.of(owner);
        if (session.isSpecialHit(hitInterval)) {
            for (int i = 0; i < shardCount; i++) {
                Vec3 direction = new Vec3(owner.getRandom().nextGaussian(), owner.getRandom().nextGaussian() * 0.4, owner.getRandom().nextGaussian());
                new ChikCrystalProjectile(ModEntities.CHIK_CRYSTAL.get(), yoyo.level())
                        .configureImmunity(projectileImmunityTicks)
                        .shoot(yoyo, direction, target, projectileDamageMultiplier, projectileSpeed);
            }
        }
        session.countSpecialHit();
    }

    @Override
    public float hitMultiplier(ServerPlayer owner) {return YoyoSession.of(owner).isSpecialHit(hitInterval) ? specialDamageMultiplier : 1;}

    @Override
    public boolean fullBright() {return true;}

    @Override
    protected Component effectTooltip() {return Component.translatable("tooltip.confluence.yoyo.crystals");}
}
