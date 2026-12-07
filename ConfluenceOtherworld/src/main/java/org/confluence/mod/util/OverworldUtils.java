package org.confluence.mod.util;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.features.TreeFeatures;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import net.neoforged.neoforge.common.Tags;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.init.ModBiomes;
import org.confluence.mod.common.init.ModFeatures;
import org.confluence.mod.common.init.ModSecretSeeds;
import org.confluence.mod.common.init.ModTags;
import org.confluence.mod.common.init.block.FunctionalBlocks;
import org.confluence.mod.common.worldgen.secret_seed.NotTheBees;
import org.confluence.mod.common.worldgen.xen.XenDimension;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.ApiStatus;

import java.util.List;
import java.util.function.Supplier;

/// 用于维度补丁模组
public final class OverworldUtils {
    public static final ResourceKey<WorldPreset> SKYBLOCK = Confluence.asResourceKey(Registries.WORLD_PRESET, "skyblock");

    public static ResourceKey<Level> dimension() {
        return Level.OVERWORLD;
    }

    public static ResourceKey<DimensionType> dimensionType() {
        return BuiltinDimensionTypes.OVERWORLD;
    }

    public static ResourceKey<Level> underworld() {
        return Level.NETHER;
    }

    public static ResourceKey<DimensionType> underworldType() {
        return BuiltinDimensionTypes.NETHER;
    }

    public static ResourceKey<Level> xen() {
        return XenDimension.LEVEL;
    }

    public static boolean isXen(@Nullable Level level) {
        return level != null && level.dimension().equals(xen());
    }

    public static @Nullable ServerLevel getLevel(MinecraftServer server, ResourceKey<Level> dimension) {
        return server.getLevel(dimension);
    }

    /** 传送落点需要具体坐标，返回世界高度范围内最高一格的 Y。 */
    public static int getMaxBlockY(LevelHeightAccessor level) {
        return level.getMaxBuildHeight() - 1;
    }

    public static int getMinBlockY(LevelHeightAccessor level) {
        return level.getMinBuildHeight();
    }

    public static boolean isInBuildHeight(LevelHeightAccessor level, int y) {
        return !level.isOutsideBuildHeight(y);
    }

    public static boolean isInBuildHeight(LevelHeightAccessor level, double bottom, double top) {
        return bottom >= level.getMinBuildHeight() && top <= level.getMaxBuildHeight();
    }

    public static int getSeaLevel(Level level) {
        return level.getSeaLevel();
    }

    /** 普通世界保留海平面限制；超平坦无实际海平面，改为门面上方 16 格。 */
    public static int getPortalSearchCeiling(ServerLevel level, int portalY) {
        return level.isFlat() ? Math.min(portalY + 16, getMaxBlockY(level)) : getSeaLevel(level);
    }

    public static boolean isOverworld(@Nullable Level level) {
        return level != null && level.dimension().equals(dimension());
    }

    public static boolean isSameDimension(Level first, Level second) {
        return first.dimension().equals(second.dimension());
    }

    private static boolean uninitialized = true;
    private static MinecraftServer server;
    private static boolean notTheBees;
    private static Holder<Biome> plains;
    private static ConfiguredFeature<?, ?> yellowWillowTree;
    private static ConfiguredFeature<?, ?> cherry;

    @ApiStatus.Internal
    public static void open(MinecraftServer server) {
        uninitialized = false;
        OverworldUtils.server = server;
        notTheBees = ModSecretSeeds.NOT_THE_BEES.match(server);
        plains = server.registryAccess().holderOrThrow(Biomes.PLAINS);
        Registry<ConfiguredFeature<?, ?>> registry = server.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE);
        yellowWillowTree = registry.getOrThrow(ModFeatures.Configured.YELLOW_WILLOW_TREE);
        cherry = registry.getOrThrow(TreeFeatures.CHERRY);
    }

    @ApiStatus.Internal
    public static void close() {
        uninitialized = true;
        server = null;
        notTheBees = false;
        plains = null;
        yellowWillowTree = null;
        cherry = null;
    }

    @ApiStatus.Internal
    public static Holder<Biome> postProcess(
            int x, int y, int z,
            Holder<Biome> biome,
            Supplier<List<Holder<Biome>>> jungleGetter
    ) {
        if (uninitialized) return biome;
        Holder<Biome> result = biome;
        if (notTheBees) {
            List<Holder<Biome>> jungle = jungleGetter.get();
            if (!jungle.isEmpty()) {
                result = NotTheBees.replaceBiome(x, y, z, result, jungle);
            }
        }
        if (OverworldUtils.isEvil(result)) {
            BlockPos spawnPos = server.getWorldData().overworldData().getSpawnPos();
            if (Mth.lengthSquared(spawnPos.getX() - QuartPos.toBlock(x), spawnPos.getZ() - QuartPos.toBlock(z)) <= 128 * 128) {
                result = plains;
            }
        }
        return result;
    }

    @ApiStatus.Internal
    public static boolean replaceTree(FeaturePlaceContext<TreeConfiguration> context) {
        if (!uninitialized) {
            WorldGenLevel level = context.level();
            if (level.getLevel().dimension() == dimension() && level instanceof WorldGenRegion) {
                BlockPos origin = context.origin();
                if (level.getBiome(origin).is(ModTags.Biomes.VANITY_TREES_REPLACEABLE)) {
                    RandomSource random = context.random();
                    if (!context.config().trunkProvider.getState(random, origin).is(Blocks.CHERRY_LOG) &&
                            random.nextInt(ModSecretSeeds.DRUNK_WORLD.match() ? 50 : 100) == 0
                    ) {
                        if (random.nextInt(4) == 0) {
                            return cherry.place(level, context.chunkGenerator(), random, origin);
                        }
                        return yellowWillowTree.place(level, context.chunkGenerator(), random, origin);
                    }
                }
            }
        }
        return false;
    }

    @ApiStatus.Internal
    public static boolean replaceLogBoulder(WorldGenLevel level, BlockPos pos, BlockState state, int i, Operation<Boolean> original) {
        if (level.getLevel().dimension() == dimension() &&
                state.is(Blocks.OAK_LOG) &&
                state.getValue(BlockStateProperties.AXIS) == Direction.Axis.Y &&
                ModSecretSeeds.NO_TRAPS.match(level.getLevel().getServer()) &&
                level.getRandom().nextInt(5) == 0
        ) {
            state = FunctionalBlocks.OAK_LOG_BOULDER.get().defaultBlockState();
        }
        return original.call(level, pos, state, i);
    }


    /// 获取主世界
    public static ServerLevel getLevel(MinecraftServer server) {
        return server.getLevel(dimension());
    }

    /// default 320
    public static int getUltraY() {
        return 320;
    }

    /// default 260
    public static int getSpaceY() {
        return 260;
    }

    /// default 40
    public static int getSurfaceY() {
        return 40;
    }

    /// default 0
    public static int getUndergroundY() {
        return 0;
    }

    /// default -64
    public static int getCaveY() {
        return -64;
    }

    // default 128
    public static int getUnderworldGenerationHeight() {
        return 128;
    }

    /// default 63
    public static int getSeaLevel() {
        return 63;
    }

    public static boolean isForest(Holder<Biome> holder) {
        return holder.is(ModTags.Biomes.IS_FOREST);
    }

    public static boolean isDesert(Holder<Biome> holder) {
        return holder.is(Tags.Biomes.IS_DESERT) || holder.is(Tags.Biomes.IS_BADLANDS);
    }

    /// 对应泰拉的地表雪原和地下雪原，由于MC的这两个群系不以高度为判据，所以使用的时候请先用该方法判断是否是雪原,再以y轴高度判断
    public static boolean isSnowy(Holder<Biome> holder) {
        return holder.is(Tags.Biomes.IS_SNOWY) || holder.is(Tags.Biomes.IS_ICY);
    }

    public static boolean isOcean(Holder<Biome> holder) {
        return holder.is(Tags.Biomes.IS_OCEAN);
    }

    public static boolean isJungle(Holder<Biome> holder) {
        return holder.is(Tags.Biomes.IS_JUNGLE) || holder.is(Tags.Biomes.IS_LUSH);
    }

    public static boolean isMushroom(Holder<Biome> holder) {
        return holder.is(ModBiomes.GLOWING_MUSHROOM);
    }

    public static boolean isCorruption(Holder<Biome> holder) {
        return holder.is(ModTags.Biomes.THE_CORRUPTION);
    }

    public static boolean isCrimson(Holder<Biome> holder) {
        return holder.is(ModTags.Biomes.THE_CRIMSON);
    }

    public static boolean isEvil(Holder<Biome> holder) {
        return isCorruption(holder) || isCrimson(holder);
    }

    public static boolean isHallow(Holder<Biome> holder) {
        return holder.is(ModTags.Biomes.THE_HALLOW);
    }

    public static boolean inSpace(double y) {
        return y >= getSpaceY() && y < getUltraY();
    }

    public static boolean inSurface(double y) {
        return y >= getSurfaceY() && y < getSpaceY();
    }

    public static boolean inUnderground(double y) {
        return y >= getUndergroundY() && y < getSurfaceY();
    }

    public static boolean inCave(double y) {
        return y >= getCaveY() && y < getUndergroundY();
    }

    public static boolean inUnderworld(ResourceKey<Level> dimension, double y) {
        return dimension == underworld();
    }

    public static boolean belowSpace(double y) {
        return y >= getCaveY() && y < getSpaceY();
    }

    public static boolean aboveSurface(double y) {
        return y >= getSurfaceY() && y < getUltraY();
    }

    /// OverworldUtils.inUnderground(y) || OverworldUtils.inCave(y)
    public static boolean belowSurface(double y) {
        return y >= getCaveY() && y < getSurfaceY();
    }
}
