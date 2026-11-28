package org.confluence.mod.common.init;

import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockSource;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.core.dispenser.DispenseItemBehavior;
import net.minecraft.core.dispenser.OptionalDispenseItemBehavior;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.DispensibleContainerItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import org.confluence.mod.common.entity.boss.TwinEyeEncounter;
import org.confluence.mod.common.init.item.PotionItems;
import org.confluence.mod.common.init.item.SpawnEggItems;
import org.confluence.mod.common.init.item.ToolItems;
import org.confluence.mod.common.item.common.HolyBucketItem;
import org.confluence.mod.common.item.common.SpongeItem;

import java.util.stream.Stream;

public final class ModDispenserBehaviors {
    private static final DefaultDispenseItemBehavior REMAINDER_DISPENSER = new DefaultDispenseItemBehavior();

    /// 注册本模组液体工具在发射器中的交互行为。
    /// 原版已经处理普通箭、船等常规物品，这里只补本模组新增的桶、无底桶、吸水海绵和空瓶。
    public static void boostrap() {
        DispenserBlock.registerBehavior(SpawnEggItems.THE_TWINS_SPAWN_EGG.get(), new OptionalDispenseItemBehavior() {
            @Override
            protected ItemStack execute(BlockSource source, ItemStack stack) {
                BlockPos position = source.getPos().relative(source.getBlockState().getValue(DispenserBlock.FACING));
                boolean spawned = TwinEyeEncounter.summon(source.getLevel(), Vec3.atBottomCenterOf(position), null);
                setSuccess(spawned);
                if (spawned) stack.shrink(1);
                return stack;
            }
        });
        DispenseItemBehavior bucketEmptying = new DefaultDispenseItemBehavior() {
            @Override
            protected ItemStack execute(BlockSource source, ItemStack stack) {
                DispensibleContainerItem containerItem = (DispensibleContainerItem) stack.getItem();
                BlockPos targetPos = source.getPos().relative(source.getBlockState().getValue(DispenserBlock.FACING));
                Level level = source.getLevel();
                if (containerItem.emptyContents(null, level, targetPos, null, stack)) {
                    containerItem.checkExtraContent(null, level, stack, targetPos);
                    return consumeWithRemainder(source, stack, new ItemStack(Items.BUCKET));
                }
                return super.execute(source, stack);
            }
        };

        DispenseItemBehavior bottomlessBucketEmptying = new DefaultDispenseItemBehavior() {
            @Override
            protected ItemStack execute(BlockSource source, ItemStack stack) {
                DispensibleContainerItem containerItem = (DispensibleContainerItem) stack.getItem();
                BlockPos targetPos = source.getPos().relative(source.getBlockState().getValue(DispenserBlock.FACING));
                Level level = source.getLevel();
                if (containerItem.emptyContents(null, level, targetPos, null, stack)) {
                    containerItem.checkExtraContent(null, level, stack, targetPos);
                    return stack;
                }
                return super.execute(source, stack);
            }
        };

        DispenseItemBehavior spongeAbsorbing = new DefaultDispenseItemBehavior() {
            @Override
            protected ItemStack execute(BlockSource source, ItemStack stack) {
                SpongeItem spongeItem = (SpongeItem) stack.getItem();
                BlockPos targetPos = source.getPos().relative(source.getBlockState().getValue(DispenserBlock.FACING));
                if (spongeItem.tryAbsorbLiquid(source.getLevel(), targetPos)) {
                    source.getLevel().gameEvent(null, GameEvent.BLOCK_CHANGE, targetPos);
                }
                return stack;
            }
        };

        DispenseItemBehavior holyBucketEmptying = new DefaultDispenseItemBehavior() {
            @Override
            protected ItemStack execute(BlockSource source, ItemStack stack) {
                DispensibleContainerItem containerItem = (DispensibleContainerItem) stack.getItem();
                BlockPos targetPos = source.getPos().relative(source.getBlockState().getValue(DispenserBlock.FACING));
                Level level = source.getLevel();
                if (containerItem.emptyContents(null, level, targetPos, null, stack)) {
                    containerItem.checkExtraContent(null, level, stack, targetPos);
                    return consumeWithRemainder(source, stack, new ItemStack(ToolItems.HOLY_BUCKET.get()));
                }
                return super.execute(source, stack);
            }
        };

        DispenseItemBehavior holyBucketFilling = new DefaultDispenseItemBehavior() {
            @Override
            protected ItemStack execute(BlockSource source, ItemStack stack) {
                BlockPos targetPos = source.getPos().relative(source.getBlockState().getValue(DispenserBlock.FACING));
                ItemStack filled = HolyBucketItem.pickup(source.getLevel(), null, targetPos);
                if (filled.isEmpty()) {
                    return super.execute(source, stack);
                }
                return consumeWithRemainder(source, stack, filled);
            }
        };

        DispenserBlock.registerBehavior(ToolItems.HONEY_BUCKET.get(), bucketEmptying);
        Stream.of(
                ToolItems.BOTTOMLESS_WATER_BUCKET,
                ToolItems.BOTTOMLESS_LAVA_BUCKET,
                ToolItems.BOTTOMLESS_HONEY_BUCKET,
                ToolItems.BOTTOMLESS_SHIMMER_BUCKET
        ).forEach(item -> DispenserBlock.registerBehavior(item.get(), bottomlessBucketEmptying));
        Stream.of(
                ToolItems.HOLY_WATER_BUCKET,
                ToolItems.HOLY_LAVA_BUCKET,
                ToolItems.HOLY_HONEY_BUCKET,
                ToolItems.HOLY_VOID_BUCKET,
                ToolItems.HOLY_SHIMMER_BUCKET
        ).forEach(item -> DispenserBlock.registerBehavior(item.get(), holyBucketEmptying));
        DispenserBlock.registerBehavior(ToolItems.HOLY_BUCKET.get(), holyBucketFilling);

        Stream.of(
                ToolItems.SUPER_ABSORBANT_SPONGE,
                ToolItems.HONEY_ABSORBANT_SPONGE,
                ToolItems.LAVA_ABSORBANT_SPONGE,
                ToolItems.ULTRA_ABSORBANT_SPONGE
        ).forEach(item -> DispenserBlock.registerBehavior(item.get(), spongeAbsorbing));

        DispenserBlock.registerBehavior(PotionItems.BOTTLE.get(), new OptionalDispenseItemBehavior() {
            @Override
            protected ItemStack execute(BlockSource source, ItemStack stack) {
                BlockPos targetPos = source.getPos().relative(source.getBlockState().getValue(DispenserBlock.FACING));
                if (source.getLevel().getFluidState(targetPos).is(FluidTags.WATER)) {
                    source.getLevel().gameEvent(null, GameEvent.FLUID_PICKUP, targetPos);
                    setSuccess(true);
                    return consumeWithRemainder(source, stack, PotionItems.BOTTLED_WATER.toStack());
                }
                return super.execute(source, stack);
            }
        });
    }

    /// 按原版发射器的容器物品规则处理剩余物。
    /// 物品堆耗尽时直接返回剩余物；没有耗尽时优先塞回发射器，容器满了再把剩余物发射出去。
    private static ItemStack consumeWithRemainder(BlockSource source, ItemStack stack, ItemStack remainder) {
        stack.shrink(1);
        if (stack.isEmpty()) {
            return remainder;
        }
        if (source.getEntity() instanceof DispenserBlockEntity dispenser && dispenser.addItem(remainder) < 0) {
            REMAINDER_DISPENSER.dispense(source, remainder);
        }
        return stack;
    }
}
