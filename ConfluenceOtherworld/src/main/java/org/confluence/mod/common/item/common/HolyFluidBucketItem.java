package org.confluence.mod.common.item.common;

import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.confluence.mod.common.init.item.ToolItems;

/**
 * 神圣液体桶：放置液体的行为与原版桶一致，倒空后返还神圣桶而不是铁桶。
 * <p>可堆叠 4 个，因此不放空其中最后一个时会额外给出一个神圣桶，而不是替换整摞。
 */
public class HolyFluidBucketItem extends BucketItem {
    /**
     * Forge 的 Supplier 构造只会让 {@code content} 保持为 null（放置液体的逻辑全部读取该字段），
     * 因此这里沿用接收 {@link Fluid} 实例的构造，液体注册早于物品注册。
     */
    @SuppressWarnings("deprecation")
    public HolyFluidBucketItem(Fluid fluid) {
        super(fluid, new Properties().stacksTo(4));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        BlockHitResult hitResult = getPlayerPOVHitResult(level, player, ClipContext.Fluid.NONE);
        if (hitResult.getType() != HitResult.Type.BLOCK) {
            return InteractionResultHolder.pass(stack);
        }
        BlockPos pos = hitResult.getBlockPos();
        Direction direction = hitResult.getDirection();
        BlockPos relative = pos.relative(direction);
        if (!level.mayInteract(player, pos) || !player.mayUseItemAt(relative, direction, stack)) {
            return InteractionResultHolder.fail(stack);
        }
        BlockState state = level.getBlockState(pos);
        BlockPos placePos = canBlockContainFluid(level, pos, state) ? pos : relative;
        if (!emptyContents(player, level, placePos, hitResult, stack)) {
            return InteractionResultHolder.fail(stack);
        }
        checkExtraContent(player, level, stack, placePos);
        if (player instanceof ServerPlayer serverPlayer) {
            CriteriaTriggers.PLACED_BLOCK.trigger(serverPlayer, placePos, stack);
        }
        player.awardStat(Stats.ITEM_USED.get(this));
        if (player.hasInfiniteMaterials()) {
            // 创造模式只放出液体，不额外发放神圣桶
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        return InteractionResultHolder.sidedSuccess(ItemUtils.createFilledResult(stack, player, new ItemStack(ToolItems.HOLY_BUCKET.get())), level.isClientSide);
    }

    @Override
    public boolean hasCraftingRemainingItem(ItemStack stack) {
        return true;
    }

    @Override
    public ItemStack getCraftingRemainingItem(ItemStack stack) {
        return new ItemStack(ToolItems.HOLY_BUCKET.get());
    }
}
