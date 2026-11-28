package org.confluence.mod.common.init;

import net.minecraft.core.BlockPos;
import net.minecraft.core.dispenser.*;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.BoatItem;
import net.minecraft.world.item.DispensibleContainerItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.confluence.mod.common.entity.boss.TwinEyeEncounter;
import org.confluence.mod.common.init.item.*;
import org.confluence.mod.common.item.common.HolyBucketItem;
import org.confluence.mod.common.item.common.SpongeItem;

import java.util.stream.Stream;

public final class ModDispenserBehaviors {
    public static void boostrap() {
        DispenserBlock.registerBehavior(SpawnEggItems.THE_TWINS_SPAWN_EGG.get(), new OptionalDispenseItemBehavior() {
            @Override
            protected ItemStack execute(BlockSource source, ItemStack stack) {
                BlockPos position = source.pos().relative(source.state().getValue(DispenserBlock.FACING));
                boolean spawned = TwinEyeEncounter.summon(source.level(), Vec3.atBottomCenterOf(position), null);
                setSuccess(spawned);
                if (spawned) stack.shrink(1);
                return stack;
            }
        });
        DispenseItemBehavior simpleFluidOut = new DefaultDispenseItemBehavior() {
            @Override
            public ItemStack execute(BlockSource source, ItemStack itemStack) {
                DispensibleContainerItem dispensiblecontaineritem = (DispensibleContainerItem) itemStack.getItem();
                BlockPos blockpos = source.pos().relative(source.state().getValue(DispenserBlock.FACING));
                Level level = source.level();
                if (dispensiblecontaineritem.emptyContents(null, level, blockpos, null, itemStack)) {
                    dispensiblecontaineritem.checkExtraContent(null, level, itemStack, blockpos);
                    return this.consumeWithRemainder(source, itemStack, new ItemStack(Items.BUCKET));
                } else {
                    return super.execute(source, itemStack);
                }
            }
        };
        DispenseItemBehavior holyFluidOut = new DefaultDispenseItemBehavior() {
            @Override
            public ItemStack execute(BlockSource source, ItemStack itemStack) {
                DispensibleContainerItem dispensiblecontaineritem = (DispensibleContainerItem) itemStack.getItem();
                BlockPos blockpos = source.pos().relative(source.state().getValue(DispenserBlock.FACING));
                Level level = source.level();
                if (dispensiblecontaineritem.emptyContents(null, level, blockpos, null, itemStack)) {
                    dispensiblecontaineritem.checkExtraContent(null, level, itemStack, blockpos);
                    return this.consumeWithRemainder(source, itemStack, new ItemStack(ToolItems.HOLY_BUCKET.get()));
                } else {
                    return super.execute(source, itemStack);
                }
            }
        };
        DispenseItemBehavior holyBucketFilling = new DefaultDispenseItemBehavior() {
            @Override
            public ItemStack execute(BlockSource source, ItemStack itemStack) {
                BlockPos blockpos = source.pos().relative(source.state().getValue(DispenserBlock.FACING));
                ItemStack filled = HolyBucketItem.pickup(source.level(), null, blockpos);
                if (filled.isEmpty()) {
                    return super.execute(source, itemStack);
                }
                return this.consumeWithRemainder(source, itemStack, filled);
            }
        };
        DispenseItemBehavior bottomlessFluidOut = new DefaultDispenseItemBehavior() {
            @Override
            public ItemStack execute(BlockSource source, ItemStack itemStack) {
                DispensibleContainerItem dispensiblecontaineritem = (DispensibleContainerItem) itemStack.getItem();
                BlockPos blockpos = source.pos().relative(source.state().getValue(DispenserBlock.FACING));
                Level level = source.level();
                if (dispensiblecontaineritem.emptyContents(null, level, blockpos, null, itemStack)) {
                    dispensiblecontaineritem.checkExtraContent(null, level, itemStack, blockpos);
                    return itemStack;
                } else {
                    return super.execute(source, itemStack);
                }
            }
        };
        DispenseItemBehavior spongeAbsorbLiquid = new DefaultDispenseItemBehavior() {
            @Override
            public ItemStack execute(BlockSource source, ItemStack itemStack) {
                SpongeItem spongeItem = (SpongeItem) itemStack.getItem();
                BlockPos blockpos = source.pos().relative(source.state().getValue(DispenserBlock.FACING));
                Level level = source.level();
                spongeItem.tryAbsorbLiquid(level, blockpos);
                return itemStack;
            }
        };
        DispenserBlock.registerBehavior(ToolItems.HONEY_BUCKET.asItem(), simpleFluidOut);
        Stream.of(
                ToolItems.BOTTOMLESS_WATER_BUCKET,
                ToolItems.BOTTOMLESS_LAVA_BUCKET,
                ToolItems.BOTTOMLESS_HONEY_BUCKET,
                ToolItems.BOTTOMLESS_SHIMMER_BUCKET
        ).forEach(item -> DispenserBlock.registerBehavior(item.asItem(), bottomlessFluidOut));
        Stream.of(
                ToolItems.HOLY_WATER_BUCKET,
                ToolItems.HOLY_LAVA_BUCKET,
                ToolItems.HOLY_HONEY_BUCKET,
                ToolItems.HOLY_VOID_BUCKET,
                ToolItems.HOLY_SHIMMER_BUCKET
        ).forEach(item -> DispenserBlock.registerBehavior(item.asItem(), holyFluidOut));
        DispenserBlock.registerBehavior(ToolItems.HOLY_BUCKET.asItem(), holyBucketFilling);

        Stream.of(
                ToolItems.SUPER_ABSORBANT_SPONGE,
                ToolItems.HONEY_ABSORBANT_SPONGE,
                ToolItems.LAVA_ABSORBANT_SPONGE,
                ToolItems.ULTRA_ABSORBANT_SPONGE
        ).forEach(item -> DispenserBlock.registerBehavior(item.asItem(), spongeAbsorbLiquid));

        BoatItems.BOAT_ITEMS.getEntries().stream()
                .map(DeferredHolder::get)
                .forEach(boatItem ->
                        DispenserBlock.registerBehavior(boatItem, new BoatDispenseItemBehavior(((BoatItem) boatItem).type))
                );
        BoatItems.CHEST_BOAT_ITEMS.getEntries().stream()
                .map(DeferredHolder::get)
                .forEach(chestBoatItem ->
                        DispenserBlock.registerBehavior(chestBoatItem, new BoatDispenseItemBehavior(((BoatItem) chestBoatItem).type, true))
                );
        ArrowItems.ITEMS.getEntries().stream()
                .map(DeferredHolder::get)
                .forEach(DispenserBlock::registerProjectileBehavior);

        DispenserBlock.registerBehavior(PotionItems.BOTTLE.asItem(), new OptionalDispenseItemBehavior() {
            @Override
            protected ItemStack execute(BlockSource source, ItemStack stack) {
                Level level = source.level();
                BlockPos pos = source.pos().relative(source.state().getValue(DispenserBlock.FACING));
                if (level.getFluidState(pos).is(FluidTags.WATER)) {
                    level.gameEvent(null, GameEvent.FLUID_PICKUP, pos);
                    this.setSuccess(true);
                    return this.consumeWithRemainder(source, stack, PotionItems.BOTTLED_WATER.toStack());
                }
                return super.execute(source, stack);
            }
        });
    }
}
