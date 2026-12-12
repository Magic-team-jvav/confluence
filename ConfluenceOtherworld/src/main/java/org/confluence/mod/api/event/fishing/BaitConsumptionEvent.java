package org.confluence.mod.api.event.fishing;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerEvent;

/**
 * 钓鱼会话结算时，在判定是否扣除鱼饵前触发。松露虫召唤单独标记，默认消耗概率为 1。
 */
public final class BaitConsumptionEvent extends PlayerEvent {
    private final ItemStack rod;
    private final ItemStack bait;
    private final boolean summoning;
    private float chance;

    public BaitConsumptionEvent(Player player, ItemStack rod, ItemStack bait, boolean summoning, float chance) {
        super(player);
        this.rod = rod;
        this.bait = bait;
        this.summoning = summoning;
        this.chance = chance;
    }

    public ItemStack getRod() {
        return rod;
    }

    public ItemStack getBait() {
        return bait;
    }

    public boolean isSummoning() {
        return summoning;
    }

    public float getChance() {
        return chance;
    }

    /**
     * @param chance 消耗一份鱼饵的概率，取值范围为 0 到 1
     */
    public void setChance(float chance) {
        this.chance = Mth.clamp(chance, 0.0F, 1.0F);
    }
}
