package org.confluence.mod.common.item.common;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.core.dispenser.DispenseItemBehavior;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MinecartItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.level.gameevent.GameEvent;
import org.confluence.lib.ConfluenceMagicLib;
import org.confluence.lib.common.component.ModRarity;
import org.confluence.mod.common.entity.minecart.BaseMinecartEntity;
import org.jetbrains.annotations.Nullable;

@SuppressWarnings("rawtypes")
public class BaseMinecartItem extends MinecartItem {
    private static final DispenseItemBehavior DISPENSE_BEHAVIOR = new DefaultDispenseItemBehavior() {
        private final DefaultDispenseItemBehavior fallback = new DefaultDispenseItemBehavior();

        @Override
        public ItemStack execute(BlockSource source, ItemStack stack) {
            if (!(stack.getItem() instanceof BaseMinecartItem item))
                return fallback.dispense(source, stack);
            Direction direction = source.state().getValue(DispenserBlock.FACING);
            ServerLevel level = source.level();
            double x = source.center().x() + direction.getStepX() * 1.125;
            double y = Math.floor(source.center().y()) + direction.getStepY();
            double z = source.center().z() + direction.getStepZ() * 1.125;
            BlockPos pos = source.pos().relative(direction);
            BlockState state = level.getBlockState(pos);
            RailShape shape = getRailShape(level, pos, state);
            double offset;
            if (state.is(BlockTags.RAILS)) {
                offset = shape.isAscending() ? 0.6 : 0.1;
            } else {
                BlockPos below = pos.below();
                BlockState belowState = level.getBlockState(below);
                if (!state.isAir() || !belowState.is(BlockTags.RAILS))
                    return fallback.dispense(source, stack);
                RailShape belowShape = getRailShape(level, below, belowState);
                offset = direction != Direction.DOWN && belowShape.isAscending() ? -0.4 : -0.9;
            }
            AbstractMinecart minecart = item.createMinecart(level, x, y + offset, z, AbstractMinecart.Type.RIDEABLE, stack, null);
            if (minecart == null) return fallback.dispense(source, stack);
            /// 发射器没有放置者，改用发射口的水平朝向。
            item.applyPlacementYaw(minecart, direction.getAxis().isHorizontal() ? direction.toYRot() : 0.0F);
            if (stack.has(DataComponents.CUSTOM_NAME)) minecart.setCustomName(stack.getHoverName());
            level.addFreshEntity(minecart);
            stack.shrink(1);
            return stack;
        }

        @Override
        protected void playSound(BlockSource source) {
            source.level().levelEvent(1000, source.pos(), 0);
        }
    };

    private final BaseMinecartEntity.Abilities abilities;
    private final MinecartFactory factory;

    public BaseMinecartItem(Properties properties, ModRarity rarity, BaseMinecartEntity.Abilities abilities, MinecartFactory factory) {
        super(AbstractMinecart.Type.RIDEABLE, properties.stacksTo(1).component(ConfluenceMagicLib.MOD_RARITY, rarity));
        this.abilities = abilities;
        this.factory = factory;
        DispenserBlock.registerBehavior(this, DISPENSE_BEHAVIOR);
    }

    public @Nullable AbstractMinecart createMinecart(ServerLevel level, double x, double y, double z, AbstractMinecart.Type type, ItemStack stack, @Nullable Player player) {
        if (type == AbstractMinecart.Type.RIDEABLE && stack.is(this)) {
            AbstractMinecart minecart = factory.createMinecart(level, x, y, z, abilities);
            if (minecart != null) applyPlacementYaw(minecart, player == null ? 0.0F : player.getYRot());
            return minecart;
        }
        return null;
    }

    /// 让矿车放下时就朝着放置者面朝的方向。
    ///
    /// 矿车实体的 `yRot` 与实体朝向差 90°：原版 `AbstractMinecart#tick` 里写的是
    /// `atan2(-dz, -dx)`，而玩家朝向是“南 0°、西 90°”，所以这里要减 90° 换到同一个约定上。
    public static void applyPlacementYaw(AbstractMinecart minecart, float facingYRot) {
        minecart.setYRot(facingYRot - 90.0F);
        /// 同步上一帧朝向，否则首帧会从 0 插值过来，出现一次可见的旋转。
        minecart.yRotO = minecart.getYRot();
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        BlockPos pos = context.getClickedPos();
        BlockState state = context.getLevel().getBlockState(pos);
        if (!state.is(BlockTags.RAILS)) return InteractionResult.FAIL;
        ItemStack stack = context.getItemInHand();
        if (context.getLevel() instanceof ServerLevel level) {
            double offset = getRailShape(level, pos, state).isAscending() ? 0.5 : 0.0;
            AbstractMinecart minecart = createMinecart(level, pos.getX() + 0.5, pos.getY() + 0.0625 + offset, pos.getZ() + 0.5, AbstractMinecart.Type.RIDEABLE, stack, context.getPlayer());
            if (minecart == null) return InteractionResult.FAIL;
            if (stack.has(DataComponents.CUSTOM_NAME)) minecart.setCustomName(stack.getHoverName());
            level.addFreshEntity(minecart);
            level.gameEvent(GameEvent.ENTITY_PLACE, pos, GameEvent.Context.of(context.getPlayer(), level.getBlockState(pos.below())));
        }
        stack.shrink(1);
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
    }

    private static RailShape getRailShape(ServerLevel level, BlockPos pos, BlockState state) {
        return state.getBlock() instanceof BaseRailBlock rail
                ? rail.getRailDirection(state, level, pos, null)
                : RailShape.NORTH_SOUTH;
    }

    @FunctionalInterface
    public interface MinecartFactory {
        AbstractMinecart createMinecart(ServerLevel level, double x, double y, double z, BaseMinecartEntity.Abilities abilities);
    }
}
