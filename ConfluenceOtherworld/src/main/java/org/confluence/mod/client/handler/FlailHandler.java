package org.confluence.mod.client.handler;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import org.confluence.mod.client.ModClientConfigs;
import org.confluence.mod.common.item.flail.BaseFlailItem;
import org.confluence.mod.network.c2s.FlailControlPacketC2S;
import org.confluence.mod.network.c2s.FlailControlPacketC2S.Action;

/// 主键控制投出与收回，猪鲨链球用另一键切换模式。长按连发由服务端计时。
public final class FlailHandler implements ClientWeaponInputHandler {
    public static final FlailHandler INSTANCE = new FlailHandler();

    private ItemStack source = ItemStack.EMPTY;
    private int slot = -1;
    private boolean use;
    private boolean switching;
    private boolean leftPrimary;

    private FlailHandler() {}

    @Override
    public boolean beginUse(LocalPlayer player, ItemStack stack) {
        if (!(stack.getItem() instanceof BaseFlailItem item) || !ClientWeaponInputManager.canControl(player)) {
            return false;
        }
        boolean secondary = ModClientConfigs.usesLeftWeaponButton(stack);
        if (secondary && !item.canSwitchMode()) {
            return false;
        }
        if (slot < 0) {
            press(player, stack, true, secondary);
        }
        return true;
    }

    @Override
    public boolean holdingUse() {
        return use;
    }

    @Override
    public void tick(LocalPlayer player, ItemStack stack, boolean attackHeld) {
        if (slot >= 0) {
            // 切模式会同步新的物品数据，按键松开前仍算同一次操作。
            boolean sameSource = switching ? ItemStack.isSameItem(source, stack) : source == stack;
            boolean valid = slot == player.getInventory().selected && sameSource
                    && ClientWeaponInputManager.canControl(player) && ModClientConfigs.usesLeftWeaponButton(stack) == leftPrimary;
            if (valid && (use ? Minecraft.getInstance().options.keyUse.isDown() : attackHeld)) {
                return;
            }
            if (!switching) {
                FlailControlPacketC2S.send(valid ? Action.RELEASE : Action.CANCEL);
            }
            reset();
            return;
        }
        if (attackHeld && stack.getItem() instanceof BaseFlailItem item && ClientWeaponInputManager.canControl(player)) {
            boolean secondary = !ModClientConfigs.usesLeftWeaponButton(stack);
            if (!secondary || item.canSwitchMode()) {
                press(player, stack, false, secondary);
            }
        }
    }

    @Override
    public void reset() {
        this.source = ItemStack.EMPTY;
        this.slot = -1;
        this.use = false;
        this.switching = false;
    }

    private void press(LocalPlayer player, ItemStack stack, boolean use, boolean switching) {
        this.source = stack;
        this.slot = player.getInventory().selected;
        this.use = use;
        this.leftPrimary = ModClientConfigs.usesLeftWeaponButton(stack);
        this.switching = switching;
        FlailControlPacketC2S.send(switching ? Action.SWITCH_MODE : Action.PRESS);
    }
}
