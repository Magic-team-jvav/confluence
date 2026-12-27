package org.confluence.mod.client.handler;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import org.confluence.mod.client.ModClientConfigs;
import org.confluence.mod.common.item.yoyo.YoyoItem;
import org.confluence.mod.network.c2s.YoyoControlPacketC2S;

/// 将客户端按键状态转换为悠悠球的离散控制动作。
public final class YoyoInputHandler implements ClientWeaponInputHandler {
    public static final YoyoInputHandler INSTANCE = new YoyoInputHandler();

    private Button button = Button.NONE;
    private ItemStack sourceStack = ItemStack.EMPTY;
    private int selectedSlot = -1;

    private YoyoInputHandler() {}

    @Override
    public boolean beginUse(LocalPlayer player, ItemStack stack) {
        if (!(stack.getItem() instanceof YoyoItem) || usesLeftButton(stack) || !ClientWeaponInputManager.canControl(player)) {
            return false;
        }
        if (button == Button.NONE) {
            press(player, stack, Button.USE);
        }
        return true;
    }

    @Override
    public boolean holdingUse() {
        return button == Button.USE;
    }

    @Override
    public void tick(LocalPlayer player, ItemStack stack, boolean attackHeld) {
        boolean left = usesLeftButton(stack);
        if (button != Button.NONE) {
            boolean valid = selectedSlot == player.getInventory().selected && sourceStack == stack
                    && (button == Button.ATTACK) == left && ClientWeaponInputManager.canControl(player);
            if (!valid) {
                YoyoControlPacketC2S.sendCancel();
            } else if (left ? attackHeld : Minecraft.getInstance().options.keyUse.isDown()) {
                return;
            } else {
                YoyoControlPacketC2S.sendRelease();
            }
            reset();
            return;
        }
        if (left && attackHeld && ClientWeaponInputManager.canControl(player)) {
            press(player, stack, Button.ATTACK);
        }
    }

    @Override
    public boolean scroll(LocalPlayer player, ItemStack stack, double amount) {
        if (button == Button.NONE || !(stack.getItem() instanceof YoyoItem) || amount == 0.0) {
            return false;
        }
        YoyoControlPacketC2S.sendRangeAdjustment(amount > 0.0 ? 1 : -1);
        return true;
    }

    @Override
    public boolean blocksAttack(ItemStack stack) {
        return usesLeftButton(stack);
    }

    @Override
    public boolean blocksUse(ItemStack stack) {
        return usesLeftButton(stack);
    }

    @Override
    public void reset() {
        this.button = Button.NONE;
        this.sourceStack = ItemStack.EMPTY;
        this.selectedSlot = -1;
    }

    private static boolean usesLeftButton(ItemStack stack) {
        return stack.getItem() instanceof YoyoItem && ModClientConfigs.usesLeftWeaponButton(stack);
    }

    private void press(LocalPlayer player, ItemStack stack, Button button) {
        this.button = button;
        this.sourceStack = stack;
        this.selectedSlot = player.getInventory().selected;
        YoyoControlPacketC2S.sendPress();
    }

    private enum Button {
        NONE,
        ATTACK,
        USE
    }
}
