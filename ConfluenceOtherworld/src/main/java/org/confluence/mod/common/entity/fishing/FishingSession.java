package org.confluence.mod.common.entity.fishing;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import org.confluence.mod.api.event.fishing.BaitConsumptionEvent;
import org.confluence.mod.common.init.item.AccessoryItems;
import org.confluence.mod.common.init.item.BaitItems;
import org.confluence.mod.common.item.fishing.DevFishingRod;
import org.confluence.mod.common.item.fishing.IBait;
import org.confluence.terra_curio.util.TCUtils;

import java.util.function.Predicate;

/// 一次抛竿对应一个服务端会话。普通渔获和召唤共用一次鱼饵结算。
public final class FishingSession {
    private final ItemStack rod;
    private final ItemStack bait;
    private final Predicate<Player> validity;
    private boolean settled;
    private float lastSentPower = Float.NaN;

    /// 抛竿时选取背包中的第一份鱼饵，之后检查钓竿是否仍在原手中、鱼饵是否仍在背包内。
    public FishingSession(Player player, ItemStack rod, InteractionHand hand) {
        this.rod = rod;
        this.bait = IBait.getFirstBait(player.getInventory());
        this.validity = angler -> hasFishingGear(angler, hand);
    }

    /// 创建使用自定义有效条件的钓鱼会话。
    ///
    /// @param rod      本次垂钓使用的钓竿
    /// @param bait     结算时直接扣减的物品堆叠。无饵垂钓时传入 [ItemStack#EMPTY]
    /// @param validity 判断玩家能否继续本次垂钓。垂钓期间和结算前都可能调用，判定时应避免消耗物品
    public FishingSession(ItemStack rod, ItemStack bait, Predicate<Player> validity) {
        this.rod = rod;
        this.bait = bait;
        this.validity = player -> (bait == ItemStack.EMPTY || !bait.isEmpty()) && validity.test(player);
    }

    public boolean isValid(Player player) {
        return validity.test(player);
    }

    public ItemStack rod() {return rod;}

    public ItemStack bait() {return bait;}

    public boolean usesTruffleWorm() {return bait.is(BaitItems.TRUFFLE_WORM.get());}

    public boolean isDeveloper() {return rod.getItem() instanceof DevFishingRod;}

    /// 仪表仅在数值变化时同步，避免每个 tick 发送相同渔力。
    public boolean updateDisplayedPower(float power) {
        if (Float.compare(lastSentPower, power) == 0) return false;
        lastSentPower = power;
        return true;
    }

    /// 成功取得物品或钓上敌怪后执行；实际消耗始终作用于本次抛竿绑定的鱼饵。
    public void consumeBait(Player player) {
        if (settled) return;
        settled = true;
        if (bait.isEmpty() || !isValid(player) || isDeveloper() || player.hasInfiniteMaterials())
            return;
        float chance = bait.is(BaitItems.GOLD_WORM.get()) ? 0.05F : 1.0F / (1 + IBait.of(bait).getBaitBonus() * 100 / 6);
        if (TCUtils.hasType(player, AccessoryItems.TACKLE$BOX)) chance *= 2.0F / 3.0F;
        rollConsumption(player, chance, false);
    }

    /// 召唤完成后消耗本次垂钓绑定的一只松露虫。
    public void consumeSummoningBait(Player player) {
        if (settled || !isValid(player)) return;
        settled = true;
        if (!player.hasInfiniteMaterials() && !bait.isEmpty()) rollConsumption(player, 1, true);
    }

    /// 无活动鱼钩时供渔力显示和物品提示选择钓竿，优先主手。
    public static ItemStack heldRod(Player player) {
        if (player.getMainHandItem().getItem() instanceof FishingRodItem)
            return player.getMainHandItem();
        if (player.getOffhandItem().getItem() instanceof FishingRodItem)
            return player.getOffhandItem();
        return ItemStack.EMPTY;
    }

    private boolean hasFishingGear(Player player, InteractionHand hand) {
        if (player.getItemInHand(hand) != rod || rod.isEmpty()) return false;
        // 开始抛竿时没有鱼饵也可正常钓鱼；已绑定鱼饵耗尽不能按无饵会话放行。
        if (isDeveloper() || bait == ItemStack.EMPTY) return true;
        if (bait.isEmpty()) return false;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++)
            if (player.getInventory().getItem(slot) == bait) return true;
        return false;
    }

    private void rollConsumption(Player player, float chance, boolean summoning) {
        var event = new BaitConsumptionEvent(player, rod, bait, summoning, chance);
        float probability = NeoForge.EVENT_BUS.post(event).getChance();
        if ((summoning && probability == 1) || player.getRandom().nextFloat() < probability)
            bait.shrink(1);
    }
}
