package org.confluence.mod.common.worldgen.xen;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.dimension.LevelStem;
import org.confluence.mod.Confluence;

import java.util.OptionalLong;

public class XenDimension {
    public static final ResourceLocation ID = Confluence.asResource("xen");
    public static final ResourceKey<DimensionType> DIMENSION_TYPE = ResourceKey.create(Registries.DIMENSION_TYPE, ID);
    public static final ResourceKey<Level> LEVEL = ResourceKey.create(Registries.DIMENSION, ID);
    public static final ResourceKey<LevelStem> LEVEL_STEM = ResourceKey.create(Registries.LEVEL_STEM, ID);

    public static void dimensionType(BootstrapContext<DimensionType> context) {
        context.register(DIMENSION_TYPE, new DimensionType(
                OptionalLong.empty(),
                true,
                false,
                false,
                true,
                1,
                true,
                false,
                0,
                384,
                384,
                BlockTags.INFINIBURN_OVERWORLD,
                BuiltinDimensionTypes.OVERWORLD_EFFECTS,
                0,
                new DimensionType.MonsterSettings(false, false, UniformInt.of(0, 15), 0)
        ));
    }

    public static void levelStem(BootstrapContext<LevelStem> context) {
        Holder<DimensionType> dimensionType = context.lookup(Registries.DIMENSION_TYPE).getOrThrow(DIMENSION_TYPE);
        Holder<Biome> theVoid = context.lookup(Registries.BIOME).getOrThrow(Biomes.THE_VOID);
        context.register(LEVEL_STEM, new LevelStem(dimensionType, new XenChunkGenerator(theVoid)));
    }
}
