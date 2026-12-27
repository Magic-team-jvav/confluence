package org.confluence.mod.common.component;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.confluence.mod.common.entity.npc.trade.NPCTradeMenu;
import org.confluence.mod.common.init.ModDataComponentTypes;
import org.confluence.mod.common.init.ModDataMaps;
import org.confluence.mod.util.ClientUtils;
import org.jetbrains.annotations.Nullable;
import org.mesdag.portlib.component.PortDataComponentType;
import org.mesdag.portlib.network.codec.PortByteBufCodecs;
import org.mesdag.portlib.network.codec.PortStreamCodec;

import java.util.List;

public record ValueComponent(int value) {
    public static final Codec<ValueComponent> CODEC = Codec.INT.xmap(ValueComponent::new, ValueComponent::value);
    public static final PortStreamCodec<ByteBuf, ValueComponent> STREAM_CODEC = PortByteBufCodecs.INT.map(ValueComponent::new, ValueComponent::value);

    @Override
    public boolean equals(Object o) {
        return o == this || (o instanceof ValueComponent that && that.value == value);
    }

    @Override
    public int hashCode() {
        return value;
    }

    public static int getValue(ItemStack stack, int defaultValue, boolean prototype) {
        long value = getValueLong(stack, defaultValue, prototype);
        return (int) Math.max(Integer.MIN_VALUE, Math.min(Integer.MAX_VALUE, value));
    }

    /// 读取整组物品的价值。
    public static long getValueLong(ItemStack stack, int defaultValue, boolean prototype) {
        PortDataComponentType<ValueComponent> type = ModDataComponentTypes.VALUE.get();
        ValueComponent value = prototype ? stack.getPrototype().get(type) : stack.get(type);
        if (value == null) {
            value = stack.getItemHolder().getData(ModDataMaps.VALUE);
            return (long) (value == null ? defaultValue : value.value()) * stack.getCount();
        }
        return (long) value.value() * stack.getCount();
    }

    public static int getValue(ItemStack itemStack, int defaultValue) {
        return getValue(itemStack, defaultValue, false);
    }

    public static long getValueLong(ItemStack itemStack, int defaultValue) {
        return getValueLong(itemStack, defaultValue, false);
    }

    /// 用整数结算整组铜币，拆分商和余数以避免中间乘积溢出及浮点误差。
    public static long scalePrice(long amount, int numerator, int denominator) {
        long whole = Math.multiplyExact(amount / denominator, numerator);
        return Math.addExact(whole, amount % denominator * numerator / denominator);
    }

    public static void addTooltip(ItemStack stack, List<Component> toolTip, @Nullable Player player) {
        if (stack.getTag() != null && stack.getTag().contains(NPCTradeMenu.BUY_PRICE_TAG)) {
            long buyPrice = stack.getTag().getLong(NPCTradeMenu.BUY_PRICE_TAG);
            if (buyPrice > 0)
                toolTip.add(Component.translatable("tooltip.price.buy").withStyle(ChatFormatting.GRAY).append(ClientUtils.formatPrice(buyPrice)));
            return;
        }
        long price = player != null && player.containerMenu instanceof NPCTradeMenu menu
                ? menu.getDisplayedSellPrice(stack) : getValueLong(stack, 0);
        if (price > 0) {
            toolTip.add(Component.translatable("tooltip.price.sell").withStyle(ChatFormatting.GRAY).append(ClientUtils.formatPrice(price)));
        }
    }
}
