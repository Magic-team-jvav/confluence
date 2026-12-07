package org.confluence.mod.common.item.potion;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

public final class LihzahrdElixirItem extends EffectPotionItem {
    private final int tooltipLines;

    public LihzahrdElixirItem(Holder<MobEffect> effect, int tooltipLines) {
        super(effect, 6000);
        this.tooltipLines = tooltipLines;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        for (int line = 0; line < tooltipLines; line++) {
            tooltip.add(Component.translatable("tooltip." + getDescriptionId() + "." + line).withStyle(ChatFormatting.GRAY));
        }
        super.appendHoverText(stack, context, tooltip, flag);
    }
}
