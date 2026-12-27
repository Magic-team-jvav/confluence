package org.confluence.mod.client.handler;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;

/// 一类客户端武器输入的独立处理器。
public interface ClientWeaponInputHandler {
    default void tick(LocalPlayer player, ItemStack stack, boolean attackHeld) {}

    /// 只有方块和实体都未消费右键时才尝试启动。返回 true 表示已处理这次使用。
    default boolean beginUse(LocalPlayer player, ItemStack stack) {
        return false;
    }

    default boolean holdingUse() {
        return false;
    }

    default boolean scroll(LocalPlayer player, ItemStack stack, double amount) {
        return false;
    }

    default boolean blocksAttack(ItemStack stack) {
        return false;
    }

    default boolean blocksUse(ItemStack stack) {
        return false;
    }

    default void reset() {}
}
