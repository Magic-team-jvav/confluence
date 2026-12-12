package org.confluence.mod.api.event;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.Cancelable;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/**
 * 玩家使用矿车装备槽上车或回收矿车时触发。
 */
public abstract class MinecartAbilityEvent extends PlayerEvent {
    protected @Nullable AbstractMinecart minecart;

    public MinecartAbilityEvent(Player player, @Nullable AbstractMinecart minecart) {
        super(player);
        this.minecart = minecart;
    }

    public @Nullable AbstractMinecart getMinecart() {
        return minecart;
    }

    /** 右击轨道时触发。取消或未提供矿车实体时保留装备槽中的矿车。 */
    @Cancelable
    public static class RightClickRailBlock extends MinecartAbilityEvent {
        private final ItemStack minecartItem;
        private final BlockState blockState;
        private final BaseRailBlock railBlock;
        private final BlockPos blockPos;

        public RightClickRailBlock(Player player, ItemStack minecartItem, BlockState blockState, BaseRailBlock railBlock, BlockPos blockPos) {
            super(player, null);
            this.minecartItem = minecartItem;
            this.blockState = blockState;
            this.railBlock = railBlock;
            this.blockPos = blockPos;
        }

        public ItemStack getMinecartItem() {
            return minecartItem;
        }

        public BlockState getBlockState() {
            return blockState;
        }

        public BaseRailBlock getRailBlock() {
            return railBlock;
        }

        public BlockPos getBlockPos() {
            return blockPos;
        }

        /**
         * 提供待加入世界的矿车。成功上车后才会清空装备槽。
         */
        public void setMinecart(@NotNull AbstractMinecart minecart) {
            this.minecart = minecart;
        }
    }

    /** 下车时触发。取消会跳过矿车物品回收。 */
    @Cancelable
    public static class DismountOnMinecart extends MinecartAbilityEvent {
        private @Nullable ItemStack minecartItem;

        public DismountOnMinecart(Player player, AbstractMinecart minecart) {
            super(player, minecart);
        }

        /**
         * 指定下车时回收的物品。装备槽已占用时放入背包。
         */
        public void setMinecartItem(@NotNull ItemStack minecartItem) {
            this.minecartItem = minecartItem;
        }

        public @Nullable ItemStack getMinecartItem() {
            return minecartItem;
        }

        @Override
        public @NotNull AbstractMinecart getMinecart() {
            return Objects.requireNonNull(minecart);
        }
    }
}
