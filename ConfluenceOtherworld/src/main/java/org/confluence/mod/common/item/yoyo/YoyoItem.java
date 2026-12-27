package org.confluence.mod.common.item.yoyo;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.confluence.lib.common.LibAttributes;
import org.confluence.lib.common.component.ModRarity;
import org.confluence.lib.common.item.CustomRarityItem;
import org.confluence.mod.api.item.IWeaponTooltip;
import org.confluence.mod.common.attachment.YoyoSession;
import org.confluence.mod.common.entity.yoyo.YoyoEntity;
import org.confluence.mod.common.init.item.ModItems;
import org.confluence.mod.mixed.Immunity;
import org.jetbrains.annotations.Nullable;
import org.mesdag.portlib.wrapper.world.entity.PortEquipmentSlotGroup;
import org.mesdag.portlib.wrapper.world.entity.ai.attributes.PortAttributeModifier;

import java.math.BigDecimal;
import java.util.List;

/// 主球、副球和脱手球共用物品的基础属性与命中特效。平衡锤不触发物品特效。
public class YoyoItem extends CustomRarityItem implements IWeaponTooltip {
    private final float attackDamage;
    private final float maximumRange;
    private final float topSpeed;
    private final int lifetimeTicks;
    private final float knockback;

    /// @param properties    物品属性。
    /// @param rarity        物品稀有度。
    /// @param attackDamage  球体的基础接触伤害。
    /// @param maximumRange  基础绳长，单位为格。
    /// @param topSpeed      追踪速度上限，单位为格/刻。
    /// @param lifetimeTicks 基础滞空时间，单位为刻。0 表示不限时。
    /// @param knockback     基础击退值，抛出时除以 6 再加上玩家的击退属性。
    public YoyoItem(
            Properties properties, ModRarity rarity,
            float attackDamage, float maximumRange, float topSpeed, int lifetimeTicks, float knockback
    ) {
        super(properties.stacksTo(1), rarity);
        this.attackDamage = attackDamage;
        this.maximumRange = maximumRange;
        this.topSpeed = topSpeed;
        this.lifetimeTicks = lifetimeTicks;
        this.knockback = knockback;
        addAttributeModifiers(builder -> builder.add(
                LibAttributes.getAttackDamage(),
                new PortAttributeModifier(ModItems.BASE_ATTACK_DAMAGE_ID, attackDamage - 1.0, PortAttributeModifier.Operation.ADD_VALUE),
                PortEquipmentSlotGroup.MAINHAND
        ));
    }

    /// 服务端确认接触伤害生效后调用。多部件实体传入所属生物，平衡锤不触发。
    public final void applyHitEffect(YoyoEntity yoyo, ServerPlayer owner, LivingEntity target) {
        onHitTarget(yoyo, owner, target);
    }

    /// 本次接触伤害的倍率。连击计数在 onHitTarget 中递增，这里按递增前的次数判断。
    public float hitMultiplier(ServerPlayer owner) {return 1;}

    /// 服务端持续攻击逻辑，仅对未收回的主球、副球和脱手球调用。
    public void tickAttack(YoyoEntity yoyo) {}

    /// 客户端外观更新，不参与伤害结算。
    public void tickVisual(YoyoEntity yoyo) {}

    /// 同一玩家的普通悠悠球共用命中间隔，特殊悠悠球可提供自己的来源。
    public Immunity hitImmunity(ServerPlayer owner) {return YoyoSession.of(owner);}

    /// 扫掠判定在球体半宽之外额外扩大的距离，单位为格。
    public double hitRadius() {return 0.3;}

    /// 手套副球相对主球的速度倍率，同时影响追踪和收回。
    public float duplicateSpeedMultiplier() {return 1;}

    /// 是否使用满亮度渲染球体，不改变世界照明。
    public boolean fullBright() {return false;}

    /// 额外暴击概率，0.2 表示增加 20 个百分点。
    public float bonusCriticalChance() {return 0;}

    /// 暴击时使用的总伤害倍率。
    public float criticalDamageMultiplier() {return 2;}

    /// 主动作由悠悠球控制，不允许左键配置时同时进入原版挖掘状态。
    @Override
    public boolean canAttackBlock(BlockState state, Level level, BlockPos pos, Player player) {
        return false;
    }

    /// 使用注册时的基础值，避免把滞空时间误作两次抛出之间的冷却。
    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(stat("max_range", maximumRange, "blocks"));
        tooltip.add(stat("speed", topSpeed * 20.0, "blocks_per_second"));
        if (lifetimeTicks == 0) {
            tooltip.add(Component.translatable("tooltip.confluence.yoyo.unlimited").withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(stat("exist_time", lifetimeTicks / 20.0, "seconds"));
        }
        Component effect = effectTooltip();
        if (effect != null)
            tooltip.add(effect.copy().withStyle(ChatFormatting.GRAY));
    }

    /// 注册时的基础接触伤害，包含玩家默认的 1 点攻击力。
    public final float attackDamage() {
        return attackDamage;
    }

    /// 基础追踪速度，单位为格/刻。
    public final float topSpeed() {return topSpeed;}

    /// 命中后沿远离目标方向叠加的速度，单位为格/刻。脱手球单独计算弹跳。
    public float reboundSpeed() {return 3;}

    /// 基础绳长，单位为格。抛出时先计算球线加成，再按攻速调整。
    public final float maximumRange() {
        return maximumRange;
    }

    /// 基础滞空时间，单位为刻。0 表示不限时，仍可松手或超距收回。
    public final int lifetimeTicks() {
        return lifetimeTicks;
    }

    /// 基础击退值。抛出时除以 6，再加上玩家的击退属性。
    public final float knockback() {return knockback;}

    @Override
    public double getTooltipCriticalChance(ItemStack stack, double attributeValue) {
        return bonusCriticalChance() + attributeValue;
    }

    /// 攻速显示球体对同一目标每秒可造成的接触伤害次数。
    @Override
    public double getTooltipAttackSpeed(ItemStack stack, double attributeValue) {
        return 20.0 / YoyoEntity.HIT_INTERVAL_TICKS;
    }

    /// 脱手球命中也会调用此方法。仅限有绳球的效果需检查 yoyo.isDetached()。
    protected void onHitTarget(YoyoEntity yoyo, ServerPlayer owner, LivingEntity target) {}

    /// 返回 null 时，提示框不追加特殊效果说明。
    protected @Nullable Component effectTooltip() {return null;}

    private static Component stat(String name, double value, String unit) {
        String number = BigDecimal.valueOf(value).stripTrailingZeros().toPlainString();
        return Component.translatable("tooltip.confluence.yoyo." + name)
                .append(" " + number + " ")
                .append(Component.translatable("tooltip.confluence.yoyo." + unit))
                .withStyle(ChatFormatting.GRAY);
    }
}
