package org.confluence.mod.api.event.ranged;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import org.jetbrains.annotations.Nullable;

/**
 * 连弩检查装填状态或准备发射时触发。未指定弹药来源时沿用弹仓。
 * 事件可能在两端多次触发，实际取弹由服务端调用 {@link Source#extract}。
 */
public final class RepeaterFeedEvent extends PlayerEvent {
    private final ItemStack weapon;
    private @Nullable Source source;

    public RepeaterFeedEvent(Player player, ItemStack weapon) {
        super(player);
        this.weapon = weapon;
    }

    public ItemStack getWeapon() {return weapon;}

    public @Nullable Source getSource() {return source;}

    /**
     * @param source 当前弹药来源，传入 {@code null} 恢复使用弹仓
     */
    public void setSource(@Nullable Source source) {this.source = source;}

    /**
     * 按需提供单次射击使用的弹药。模拟取弹时须保留库存。
     */
    @FunctionalInterface
    public interface Source {
        /**
         * @param simulate 为 true 时只查询，不扣除弹药
         * @return 本次射击使用的单份弹药，无可用弹药时返回 {@link ItemStack#EMPTY}
         */
        ItemStack extract(boolean simulate);
    }
}
