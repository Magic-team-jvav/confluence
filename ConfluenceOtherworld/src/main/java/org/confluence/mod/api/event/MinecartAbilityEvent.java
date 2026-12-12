package org.confluence.mod.api.event;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.mesdag.portlib.event.IPortCancellableEvent;
import org.mesdag.portlib.event.PortEventHooks;
import org.mesdag.portlib.event.entity.player.PortPlayerEvent;

@Deprecated(since = "1.2.15", forRemoval = true)
@ApiStatus.ScheduledForRemoval(inVersion = "1.3.0")
public abstract class MinecartAbilityEvent<E extends org.confluence.mod.api.event.player.MinecartAbilityEvent> extends PortPlayerEvent<E> {
    protected MinecartAbilityEvent(E e) {
        super(e);
    }

    public @Nullable AbstractMinecart getMinecart() {
        return e.getMinecart();
    }

    public static class RightClickRailBlock extends MinecartAbilityEvent<org.confluence.mod.api.event.player.MinecartAbilityEvent.RightClickRailBlock> implements IPortCancellableEvent {
        public RightClickRailBlock(org.confluence.mod.api.event.player.MinecartAbilityEvent.RightClickRailBlock e) {
            super(e);
        }

        public ItemStack getMinecartItem() {
            return e.getMinecartItem();
        }

        public BlockState getBlockState() {
            return e.getBlockState();
        }

        public BaseRailBlock getRailBlock() {
            return e.getRailBlock();
        }

        public BlockPos getBlockPos() {
            return e.getBlockPos();
        }

        public void setMinecart(@NotNull AbstractMinecart minecart) {
            e.setMinecart(minecart);
        }

        static {
            PortEventHooks.register();
        }
    }

    public static class DismountOnMinecart extends MinecartAbilityEvent<org.confluence.mod.api.event.player.MinecartAbilityEvent.DismountOnMinecart> implements IPortCancellableEvent {
        public DismountOnMinecart(org.confluence.mod.api.event.player.MinecartAbilityEvent.DismountOnMinecart e) {
            super(e);
        }

        public void setMinecartItem(@NotNull ItemStack minecartItem) {
            e.setMinecartItem(minecartItem);
        }

        public @Nullable ItemStack getMinecartItem() {
            return e.getMinecartItem();
        }

        @Override
        public @NotNull AbstractMinecart getMinecart() {
            return e.getMinecart();
        }

        static {
            PortEventHooks.register();
        }
    }
}
