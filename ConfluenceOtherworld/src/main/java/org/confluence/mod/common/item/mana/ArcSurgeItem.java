package org.confluence.mod.common.item.mana;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import org.confluence.lib.common.LibAttributes;
import org.confluence.lib.common.component.ModRarity;
import org.confluence.lib.common.item.CustomRarityItem;
import org.confluence.mod.Confluence;
import org.confluence.mod.api.item.IWeaponTooltip;
import org.confluence.mod.common.attachment.ArcSurgeData;
import org.confluence.mod.common.init.ModAttachmentTypes;
import org.confluence.mod.mixed.Immunity;
import org.jetbrains.annotations.Nullable;
import org.mesdag.portlib.wrapper.world.entity.PortEquipmentSlotGroup;
import org.mesdag.portlib.wrapper.world.entity.ai.attributes.PortAttributeModifier;

import java.util.List;

/// Server-authoritative sustained mage weapon; visual assets are intentionally left for later.
public final class ArcSurgeItem extends CustomRarityItem implements IWeaponTooltip, Immunity {
    public static final float BASE_DAMAGE = 92;
    public static final int MANA_COST = 18;
    /// 右键按住时的最大持续时间（约 1 小时，靠松手结束）
    private static final int MAX_USE_DURATION = 72000;

    public ArcSurgeItem() {
        super(new Properties().stacksTo(1), ModRarity.LIGHT_RED);
        addAttributeModifiers(builder -> builder.add(
                LibAttributes.getCriticalChance(),
                new PortAttributeModifier(Confluence.asResource("arc_surge"), 0.04, PortAttributeModifier.Operation.ADD_VALUE),
                PortEquipmentSlotGroup.MAINHAND
        ));
    }

    /// 右键按住持续放电；松开或切走由 {@link ArcSurgeData#tick()} 的 isUsingItem 校验收尾。
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            player.getData(ModAttachmentTypes.ARC_SURGE_DATA).press(stack);
        }
        // 与原版弓/弩一致：在 use 内自行进入“使用中”，松手后由 releaseUsing / tick 校验结束
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return MAX_USE_DURATION;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BOW;
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity living, int timeLeft) {
        if (living instanceof Player player && !level.isClientSide) {
            player.getData(ModAttachmentTypes.ARC_SURGE_DATA).reset();
        }
    }

    @Override
    public Attribute getTooltipDamageAttribute() {return LibAttributes.getMagicDamage().value();}

    @Override
    public double getTooltipDamage(ItemStack stack, double attributeValue) {return BASE_DAMAGE * attributeValue;}

    @Override
    public double getTooltipAttackSpeed(ItemStack stack, double attributeValue) {return 20.0 / ArcSurgePattern.CAST_TICKS;}

    @Override
    public int getEnchantmentValue(ItemStack stack) {return 20;}

    @Override
    public boolean isEnchantable(ItemStack stack) {return true;}

    @Override
    public Type confluence$getImmunityType() {return Type.STATIC;}

    /// 不写入局部无敌帧：仍是 Immunity 实现（借用其清零原版受伤帧的结算），但每次放电都独立造成伤害。
    @Override
    public int confluence$getImmunityDuration(DamageSource source) {return 0;}

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, level, lines, flag);
        // 效果、风味与操作说明都由 DataTip 挂载，这里只保留动态的魔力消耗
        lines.add(Component.translatable("tooltip.confluence.mana_cost", MANA_COST).withStyle(ChatFormatting.GRAY));
    }
}
