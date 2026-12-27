package org.confluence.mod.common.block.conversion.natural;

import net.minecraft.core.Holder;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.neoforged.neoforge.common.Tags;
import org.confluence.mod.common.block.conversion.ConversionTable;
import org.confluence.mod.common.block.natural.CattailBlock;
import org.confluence.mod.common.init.ModTags;
import org.confluence.mod.common.init.block.NatureBlocks;
import org.confluence.mod.common.init.block.OreBlocks;
import org.jetbrains.annotations.Nullable;

public class TheCorruptionConversionTable extends ConversionTable {
    @Override
    protected @Nullable Block getTarget(BlockState source, boolean hardmode) {
        Block block = source.getBlock();
        if (block==Blocks.TALL_GRASS) {
            return source.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.LOWER ? NatureBlocks.CORRUPT_GRASS.get() : Blocks.AIR;
        }
        if (block instanceof CattailBlock && block!=NatureBlocks.EBONY_CATTAIL_BLOCK.get()) {
            return NatureBlocks.EBONY_CATTAIL_BLOCK.get();
        }
        Holder<Block> holder = block.builtInRegistryHolder();
        if (holder.is(BlockTags.LOGS)) {
            return NatureBlocks.EBONY_LOG_BLOCKS.LOG.get();
        }
        if (holder.is(BlockTags.LEAVES)) {
            return NatureBlocks.EBONY_LOG_BLOCKS.LEAVES.get();
        }
        if (holder.is(ModTags.Blocks.CORRUPTION_CONVERSION_DIRT)) {
            return Blocks.DIRT;
        }
        if (holder.is(ModTags.Blocks.CORRUPTION_CONVERSION_GRASS_BLOCK)) {
            return NatureBlocks.CORRUPT_GRASS_BLOCK.get();
        }
        if (holder.is(ModTags.Blocks.CORRUPTION_CONVERSION_JUNGLE_GRASS_BLOCK)) {
            return NatureBlocks.CORRUPT_JUNGLE_GRASS_BLOCK.get();
        }
        if (holder.is(ModTags.Blocks.CORRUPTION_CONVERSION_SHORT_GRASS)) {
            return NatureBlocks.CORRUPT_GRASS.get();
        }
        if (holder.is(ModTags.Blocks.CORRUPTION_CONVERSION_PACKED_ICE)) {
            return NatureBlocks.PURPLE_PACKED_ICE.get();
        }
        if (holder.is(ModTags.Blocks.CORRUPTION_CONVERSION_ICE)) {
            return NatureBlocks.PURPLE_ICE.get();
        }
        if (holder.is(ModTags.Blocks.CORRUPTION_CONVERSION_SAND)) {
            return NatureBlocks.EBONSAND.get();
        }
        if (holder.is(ModTags.Blocks.CORRUPTION_CONVERSION_SANDSTONE)) {
            return NatureBlocks.EBONSANDSTONE.get();
        }
        if (holder.is(ModTags.Blocks.CORRUPTION_CONVERSION_HARDENED_SAND_BLOCK)) {
            return NatureBlocks.HARDENED_EBONSAND_BLOCK.get();
        }
        if (holder.is(ModTags.Blocks.CORRUPTION_CONVERSION_MOIST_SAND_BLOCK)) {
            return NatureBlocks.MOISTENED_EBONSAND_BLOCK.get();
        }
        if (holder.is(ModTags.Blocks.CORRUPTION_CONVERSION_CACTUS)) {
            return NatureBlocks.CORRUPT_CACTUS.get();
        }
        /// 普通垂藤、神圣垂藤、猩红垂藤与黄柳垂叶都会被腐化为腐化垂藤。
        if (holder.is(NatureBlocks.FOREST_DROOPING_VINE) || holder.is(NatureBlocks.HALLOW_DROOPING_VINE)
                || holder.is(NatureBlocks.CRIMSON_DROOPING_VINE) || holder.is(NatureBlocks.YELLOW_WILLOW_DROOPING_LEAVES)) {
            return NatureBlocks.CORRUPT_DROOPING_VINE.get();
        }

        // 自然感染仅在困难模式转换岩石和矿石。
        if (!hardmode) {
            return null;
        }
        if (holder.is(BlockTags.BASE_STONE_OVERWORLD)) {
            return NatureBlocks.EBONSTONE.get();
        }
        if (holder.is(Tags.Blocks.COBBLESTONES)) {
            return NatureBlocks.COBBLED_EBONSTONE.get();
        }
        if (holder.is(Tags.Blocks.ORES_REDSTONE)) {
            return OreBlocks.CORRUPTION_REDSTONE_ORE.get();
        }
        if (holder.is(Tags.Blocks.ORES_COAL)) {
            return OreBlocks.CORRUPTION_COAL_ORE.get();
        }
        if (holder.is(Tags.Blocks.ORES_LAPIS)) {
            return OreBlocks.CORRUPTION_LAPIS_ORE.get();
        }
        if (holder.is(ModTags.Blocks.ORES_RUBY)) {
            return OreBlocks.CORRUPTION_RUBY_ORE.get();
        }
        if (holder.is(ModTags.Blocks.ORES_AMBER)) {
            return OreBlocks.CORRUPTION_AMBER_ORE.get();
        }
        if (holder.is(ModTags.Blocks.ORES_TOPAZ)) {
            return OreBlocks.CORRUPTION_TOPAZ_ORE.get();
        }
        if (holder.is(ModTags.Blocks.ORES_JADE)) {
            return OreBlocks.CORRUPTION_JADE_ORE.get();
        }
        if (holder.is(Tags.Blocks.ORES_EMERALD)) {
            return OreBlocks.CORRUPTION_EMERALD_ORE.get();
        }
        if (holder.is(ModTags.Blocks.ORES_SAPPHIRE)) {
            return OreBlocks.CORRUPTION_SAPPHIRE_ORE.get();
        }
        if (holder.is(ModTags.Blocks.ORES_AMETHYST)) {
            return OreBlocks.CORRUPTION_AMETHYST_ORE.get();
        }
        if (holder.is(Tags.Blocks.ORES_DIAMOND)) {
            return OreBlocks.CORRUPTION_DIAMOND_ORE.get();
        }
        if (holder.is(ModTags.Blocks.ORES_TIN)) {
            return OreBlocks.CORRUPTION_TIN_ORE.get();
        }
        if (holder.is(Tags.Blocks.ORES_COPPER)) {
            return OreBlocks.CORRUPTION_COPPER_ORE.get();
        }
        if (holder.is(Tags.Blocks.ORES_IRON)) {
            return OreBlocks.CORRUPTION_IRON_ORE.get();
        }
        if (holder.is(ModTags.Blocks.ORES_LEAD)) {
            return OreBlocks.CORRUPTION_LEAD_ORE.get();
        }
        if (holder.is(ModTags.Blocks.ORES_SILVER)) {
            return OreBlocks.CORRUPTION_SILVER_ORE.get();
        }
        if (holder.is(ModTags.Blocks.ORES_TUNGSTEN)) {
            return OreBlocks.CORRUPTION_TUNGSTEN_ORE.get();
        }
        if (holder.is(Tags.Blocks.ORES_GOLD)) {
            return OreBlocks.CORRUPTION_GOLD_ORE.get();
        }
        if (holder.is(ModTags.Blocks.ORES_PLATINUM)) {
            return OreBlocks.CORRUPTION_PLATINUM_ORE.get();
        }
        if (holder.is(ModTags.Blocks.ORES_DEMONITE)) {
            return OreBlocks.CORRUPTION_DEMONITE_ORE.get();
        }
        if (holder.is(ModTags.Blocks.ORES_CRIMTANE)) {
            return OreBlocks.CORRUPTION_CRIMTANE_ORE.get();
        }
        return null;
    }
}
