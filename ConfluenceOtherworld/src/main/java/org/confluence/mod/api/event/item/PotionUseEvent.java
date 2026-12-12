package org.confluence.mod.api.event.item;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerEvent;
import org.confluence.mod.common.item.potion.AbstractPotionItem;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * 玩家手持饮用和快捷恢复分别触发 {@link Drink} 和 {@link QuickUse}。
 */
public abstract class PotionUseEvent extends PlayerEvent {
    protected PotionUseEvent(Player player) {
        super(player);
    }

    /**
     * 手持药水通过使用条件检查后在两端触发。设置返回值后跳过默认饮用流程。
     */
    public static final class Drink extends PotionUseEvent {
        private final InteractionHand hand;
        private @Nullable InteractionResultHolder<ItemStack> result;

        public Drink(Player player, InteractionHand hand) {
            super(player);
            this.hand = hand;
        }

        public InteractionHand getHand() {return hand;}

        public ItemStack getStack() {return getEntity().getItemInHand(hand);}

        public @Nullable InteractionResultHolder<ItemStack> getUseResult() {return result;}

        /**
         * 返回指定的交互结果并跳过默认饮用。传入 {@code null} 可恢复默认流程。
         */
        public void setUseResult(@Nullable InteractionResultHolder<ItemStack> result) {this.result = result;}
    }

    /**
     * 快捷恢复时，优先选择能补足缺口且恢复量最小的物品。都不足时选择恢复量最大的物品。
     */
    public static final class QuickUse extends PotionUseEvent {
        private final Class<? extends AbstractPotionItem> type;
        private final float required;
        private final List<Candidate> candidates = new ArrayList<>();

        public QuickUse(Player player, Class<? extends AbstractPotionItem> type, float required) {
            super(player);
            this.type = type;
            this.required = required;
        }

        public Class<? extends AbstractPotionItem> getType() {return type;}

        /**
         * @return 本次需要恢复的数值，单位与候选物品的恢复量一致
         */
        public float getRequired() {return required;}

        /**
         * @return 本次选择使用的可修改列表。清空列表可阻止本次快捷使用。
         */
        public List<Candidate> getCandidates() {return candidates;}

        /**
         * @param stack   可供消耗的物品，空堆叠不参与选择
         * @param amount  单次使用的恢复量
         * @param consume 选中时调用一次，负责使用物品并处理剩余物品
         */
        public record Candidate(ItemStack stack, int amount, Consumer<ItemStack> consume) {}
    }
}
