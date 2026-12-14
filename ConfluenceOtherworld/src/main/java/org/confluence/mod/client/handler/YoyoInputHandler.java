package org.confluence.mod.client.handler;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import org.confluence.mod.client.ModClientConfigs;
import org.confluence.mod.common.init.ModEffects;
import org.confluence.mod.common.item.yoyo.YoyoItem;
import org.confluence.mod.mixed.ILocalPlayer;
import org.confluence.mod.network.c2s.YoyoControlPacketC2S;

/// 将客户端按键状态转换为悠悠球的离散控制动作。
public final class YoyoInputHandler implements ClientWeaponInputHandler {
    public static final YoyoInputHandler INSTANCE = new YoyoInputHandler();

    private Button button = Button.NONE;
    private ItemStack sourceStack = ItemStack.EMPTY;
    private int selectedSlot = -1;

    private YoyoInputHandler() {}

    /// 方块和实体未消费右键交互时，才会进入物品使用事件。
    public boolean beginUse(LocalPlayer player, ItemStack stack) {
        if (!(stack.getItem() instanceof YoyoItem) || usesLeftButton(stack) || !canControl(player))
            return false;
        if (button == Button.NONE) press(player, stack, Button.USE);
        return true;
    }

    public boolean holdingUse() {
        return button == Button.USE;
    }

    @Override
    public void tick(LocalPlayer player, ItemStack stack, boolean attackHeld) {
        boolean left = usesLeftButton(stack);
        boolean active = stack.getItem() instanceof YoyoItem && canControl(player);
        if (button != Button.NONE) {
            boolean down = button == Button.ATTACK ? left && attackHeld : !left && Minecraft.getInstance().options.keyUse.isDown();
            if (active && down && selectedSlot == player.getInventory().selected && ItemStack.isSameItem(sourceStack, stack))
                return;
            YoyoControlPacketC2S.sendRelease();
            reset();
        }
        if (active && left && attackHeld) press(player, stack, Button.ATTACK);
    }

    @Override
    public boolean scroll(LocalPlayer player, ItemStack stack, double amount) {
        if (button == Button.NONE || !(stack.getItem() instanceof YoyoItem) || amount == 0.0)
            return false;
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

    private static boolean canControl(LocalPlayer player) {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.screen == null && minecraft.isWindowActive() && player.isAlive() && !player.isSpectator()
                && ILocalPlayer.of(player).confluence$isCanMove() && !player.hasEffect(ModEffects.CURSED.get());
    }

    private void press(LocalPlayer player, ItemStack stack, Button button) {
        this.button = button;
        this.sourceStack = stack;
        this.selectedSlot = player.getInventory().selected;
        YoyoControlPacketC2S.sendPress();
    }

    private enum Button {NONE, ATTACK, USE}
}
