package org.confluence.mod.common.item.boomerang;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/// 副手持斧时可砍伐原木的回旋镖。
public abstract class LogBreakingBoomerangItem extends BoomerangItem {
    protected LogBreakingBoomerangItem(Settings settings) {
        super(settings);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.confluence.boomerang.log_breaking").withStyle(ChatFormatting.GRAY));
    }
}
