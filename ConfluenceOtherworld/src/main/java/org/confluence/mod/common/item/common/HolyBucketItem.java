package org.confluence.mod.common.item.common;

import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.confluence.mod.common.init.ModFluids;
import org.confluence.mod.common.init.item.ToolItems;
import org.jetbrains.annotations.Nullable;

/**
 * 神圣桶：与原版桶一样采集液体，但采集到的水、熔岩、蜂蜜、虚空、微光都会转化为对应的神圣液体桶。
 */
public class HolyBucketItem extends Item {
    public HolyBucketItem() {
        // 空桶可堆叠 64，装有液体的神圣液体桶则是 stacksTo(4)
        super(new Properties().stacksTo(64));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        BlockHitResult hitResult = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
        if (hitResult.getType() != HitResult.Type.BLOCK) {
            return InteractionResultHolder.pass(stack);
        }
        BlockPos pos = hitResult.getBlockPos();
        Direction direction = hitResult.getDirection();
        if (!level.mayInteract(player, pos) || !player.mayUseItemAt(pos.relative(direction), direction, stack)) {
            return InteractionResultHolder.fail(stack);
        }
        ItemStack filled = pickup(level, player, pos);
        if (filled.isEmpty()) {
            return InteractionResultHolder.fail(stack);
        }
        player.awardStat(Stats.ITEM_USED.get(this));
        if (player instanceof ServerPlayer serverPlayer) {
            CriteriaTriggers.FILLED_BUCKET.trigger(serverPlayer, filled);
        }
        if (player.hasInfiniteMaterials()) {
            // 创造模式：只消去液体，不额外发放液体桶
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        return InteractionResultHolder.sidedSuccess(ItemUtils.createFilledResult(stack, player, filled), level.isClientSide);
    }

    /**
     * 尝试采集指定位置的液体。成功时返还装有对应神圣液体桶的物品栈，失败时返还空栈（此时不会移除任何方块）。
     *
     * @param player 玩家来源，为 null 时代指发射器，不播放采集音效
     */
    public static ItemStack pickup(Level level, @Nullable Player player, BlockPos pos) {
        FluidState fluidState = level.getFluidState(pos);
        if (!fluidState.isSource()) {
            return ItemStack.EMPTY;
        }
        Item filledItem = getFilledItem(fluidState);
        if (filledItem == null) {
            return ItemStack.EMPTY;
        }
        BlockState state = level.getBlockState(pos);
        SoundEvent pickupSound = null;
        boolean pickedUp = false;
        if (state.getBlock() instanceof BucketPickup bucketPickup) {
            if (!bucketPickup.pickupBlock(player, level, pos, state).isEmpty()) {
                pickedUp = true;
                pickupSound = bucketPickup.getPickupSound(state).orElse(null);
            }
        }
        if (!pickedUp) {
            // 微光这类方块内部拒绝交出原版桶，改为手动移除液体
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 11);
            if (!state.canSurvive(level, pos)) {
                level.destroyBlock(pos, true);
            }
            pickupSound = getFillSound(fluidState);
        }
        if (player != null && pickupSound != null) {
            player.playSound(pickupSound, 1.0F, 1.0F);
        }
        level.gameEvent(player, GameEvent.FLUID_PICKUP, pos);
        return new ItemStack(filledItem);
    }

    private static SoundEvent getFillSound(FluidState fluidState) {
        return fluidState.is(FluidTags.LAVA) || fluidState.getType() == ModFluids.HONEY.fluid().get() || fluidState.getType() == ModFluids.VOID.fluid().get()
                ? SoundEvents.BUCKET_FILL_LAVA
                : SoundEvents.BUCKET_FILL;
    }

    private static Item getFilledItem(FluidState fluidState) {
        if (fluidState.is(FluidTags.WATER)) return ToolItems.HOLY_WATER_BUCKET.get();
        if (fluidState.is(FluidTags.LAVA)) return ToolItems.HOLY_LAVA_BUCKET.get();
        if (fluidState.getType() == ModFluids.HONEY.fluid().get()) return ToolItems.HOLY_HONEY_BUCKET.get();
        if (fluidState.getType() == ModFluids.VOID.fluid().get()) return ToolItems.HOLY_VOID_BUCKET.get();
        if (fluidState.getType() == ModFluids.SHIMMER.fluid().get()) return ToolItems.HOLY_SHIMMER_BUCKET.get();
        return null;
    }
}
