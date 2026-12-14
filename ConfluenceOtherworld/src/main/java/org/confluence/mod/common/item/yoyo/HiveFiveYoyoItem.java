package org.confluence.mod.common.item.yoyo;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.confluence.lib.common.component.ModRarity;
import org.confluence.mod.common.entity.projectile.sword.BeeKeeperProjectile;
import org.confluence.mod.common.entity.yoyo.YoyoEntity;
import org.confluence.mod.common.init.entity.ModEntities;
import org.confluence.mod.common.init.item.ModItems;
import org.confluence.terra_curio.common.init.TCItems;
import org.confluence.terra_curio.util.CuriosUtils;

public final class HiveFiveYoyoItem extends YoyoItem {
    private final int procDenominator;
    private final float beeDamageMultiplier;

    /// @param rarity              物品稀有度。
    /// @param damage              球体的基础接触伤害。
    /// @param range               基础绳长，单位为格。
    /// @param speed               追踪速度上限，单位为格/刻。
    /// @param lifetimeTicks       基础滞空时间，单位为刻。0 表示不限时。
    /// @param knockback           基础击退值，抛出时除以 6 再加上玩家的击退属性。
    /// @param procDenominator     每次命中生成蜜蜂的概率为 1 / procDenominator。
    /// @param beeDamageMultiplier 蜜蜂伤害相对球体伤害的倍率。
    public HiveFiveYoyoItem(
            ModRarity rarity, float damage, float range, float speed, int lifetimeTicks, float knockback,
            int procDenominator, float beeDamageMultiplier
    ) {
        super(ModItems.unbreakable(), rarity, damage, range, speed, lifetimeTicks, knockback);
        this.procDenominator = procDenominator;
        this.beeDamageMultiplier = beeDamageMultiplier;
    }

    @Override
    protected Component effectTooltip() {return Component.translatable("tooltip.confluence.yoyo.bees");}

    @Override
    protected void onHitTarget(YoyoEntity yoyo, ServerPlayer owner, LivingEntity target) {
        if (owner.getRandom().nextInt(procDenominator) != 0) return;
        BeeKeeperProjectile bee = ModEntities.BEE_KEEPER.get().create(owner.level());
        if (bee == null) return;
        boolean giant = CuriosUtils.hasCurio(owner, TCItems.HIVE_PACK.get()) && owner.getRandom().nextBoolean();
        bee.configure(owner, yoyo.getDamage() * beeDamageMultiplier, yoyo.getCriticalChance(), yoyo.getKnockback(), giant);
        bee.setPos(yoyo.position().add(0, yoyo.getBbHeight() * 0.5, 0));
        owner.level().addFreshEntity(bee);
    }
}
