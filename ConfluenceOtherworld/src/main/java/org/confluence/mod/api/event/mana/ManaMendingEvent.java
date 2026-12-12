package org.confluence.mod.api.event.mana;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerEvent;

/**
 * 服务端选中魔力修补的装备并计算附魔阈值后触发。修复量为零时仍可修改本次结果。
 */
public final class ManaMendingEvent extends PlayerEvent {
    private final ItemStack stack;
    private final float manaSpent;
    private int repair;

    public ManaMendingEvent(ServerPlayer player, ItemStack stack, float manaSpent, int repair) {
        super(player);
        this.stack = stack;
        this.manaSpent = manaSpent;
        this.repair = repair;
    }

    public ItemStack getStack() {
        return stack;
    }

    public float getManaSpent() {
        return manaSpent;
    }

    public int getRepair() {
        return repair;
    }

    /**
     * @param repair 本次恢复的耐久值，最多恢复至满耐久
     */
    public void setRepair(int repair) {
        this.repair = Mth.clamp(repair, 0, stack.getDamageValue());
    }
}
