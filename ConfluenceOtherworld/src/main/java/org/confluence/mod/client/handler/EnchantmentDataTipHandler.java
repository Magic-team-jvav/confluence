package org.confluence.mod.client.handler;

import com.cooobird.datatip.api.condition.ConditionChecker;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;

import java.util.Map;

/// 为 DataTip 注册附魔书逐等级描述所需的物品条件。
public final class EnchantmentDataTipHandler {
    private static final String CONDITION_TYPE = "confluence_enchantment";

    private EnchantmentDataTipHandler() {}

    public static void register() {
        ConditionChecker.registerCondition(CONDITION_TYPE, EnchantmentDataTipHandler::matches);
    }

    /// 条件值为 `{enchantment: 附魔ID, level?: 等级}`；未提供等级时只判断是否含有该附魔。
    private static boolean matches(Object value, ItemStack stack, Player player, Level level) {
        if (!(value instanceof Map<?, ?> data) || !(data.get("enchantment") instanceof String enchantmentId)) {
            return false;
        }
        ResourceLocation id = ResourceLocation.tryParse(enchantmentId);
        if (id == null) {
            return false;
        }
        int requiredLevel = data.get("level") instanceof Number number ? number.intValue() : 0;
        ResourceKey<Enchantment> key = ResourceKey.create(Registries.ENCHANTMENT, id);
        ItemEnchantments enchantments = stack.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY);
        for (var entry : enchantments.entrySet()) {
            if (!entry.getKey().is(key)) {
                continue;
            }
            int currentLevel = entry.getIntValue();
            return currentLevel > 0 && (requiredLevel <= 0 || currentLevel == requiredLevel);
        }
        return false;
    }
}
