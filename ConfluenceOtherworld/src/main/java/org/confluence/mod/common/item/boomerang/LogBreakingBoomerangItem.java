package org.confluence.mod.common.item.boomerang;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/// 可在潜行右键时切换“投掷后能否破坏原木”的回旋镖基类。
public abstract class LogBreakingBoomerangItem extends BoomerangItem {
    private static final String TAG_BREAK_LOGS = "confluence:log_breaking";

    protected LogBreakingBoomerangItem(Settings settings) {
        super(settings);
    }

    @Override
    public boolean breaksLogs(ItemStack stack) {
        return stack.getOrCreateTag().getBoolean(TAG_BREAK_LOGS);
    }

    private void setBreaksLogs(ItemStack stack, boolean breaksLogs) {
        stack.getOrCreateTag().putBoolean(TAG_BREAK_LOGS, breaksLogs);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (player.isShiftKeyDown()) {
            ItemStack stack = player.getItemInHand(hand);
            if (hand == InteractionHand.OFF_HAND) return InteractionResultHolder.fail(stack);
            if (player instanceof ServerPlayer) {
                boolean enabled = !breaksLogs(stack);
                setBreaksLogs(stack, enabled);
                player.displayClientMessage(Component.translatable(enabled
                        ? "message.confluence.boomerang.log_breaking.enabled"
                        : "message.confluence.boomerang.log_breaking.disabled"), true);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        return super.use(level, player, hand);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.confluence.boomerang.log_breaking").withStyle(ChatFormatting.GRAY));
    }
}
