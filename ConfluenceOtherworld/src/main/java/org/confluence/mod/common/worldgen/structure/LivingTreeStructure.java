package org.confluence.mod.common.worldgen.structure;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import org.confluence.lib.common.worldgen.structure.GridPiece;
import org.confluence.lib.common.worldgen.structure.SimpleTemplatePiece;
import org.confluence.lib.util.LibMathUtils;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.init.ModStructures;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.confluence.lib.util.LibGeometryUtils.ellipsoidPos;
import static org.confluence.lib.util.LibGeometryUtils.lightningPathList;
import static org.confluence.lib.util.LibStructureUtils.*;

/// 三种生命树共用的生成器；树形、材质和附加内容由结构 JSON 的 tree 字段决定。
public class LivingTreeStructure extends Structure {
    public static final MapCodec<LivingTreeStructure> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            settingsCodec(instance),
            TreeConfig.CODEC.fieldOf("tree").forGetter(tree -> tree.config)
    ).apply(instance, LivingTreeStructure::new));
    public static final ResourceKey<ConfiguredFeature<?, ?>> LIVING_IVY_CHESTS = Confluence.asResourceKey(Registries.CONFIGURED_FEATURE, "living_ivy_chests");

    private final TreeConfig config;

    public LivingTreeStructure(StructureSettings settings, TreeConfig config) {
        super(settings);
        this.config = config;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        int x = context.chunkPos().getMiddleBlockX();
        int z = context.chunkPos().getMiddleBlockZ();
        int y = getHeight(x, z, context);
        Placement placement = config.placement();
        if ((long) x * x + (long) z * z <= (long) placement.minDistanceFromOrigin() * placement.minDistanceFromOrigin()
                || y < context.chunkGenerator().getSeaLevel() + placement.minSurfaceOffsetFromSeaLevel()) {
            return Optional.empty();
        }
        return onTopOfChunkCenter(context, Heightmap.Types.WORLD_SURFACE_WG, builder -> {
            WorldgenRandom random = context.random();
            BlockPos origin = context.chunkPos().getMiddleBlockPosition(y);
            Object2IntMap<BlockPos> blocks = new Object2IntOpenHashMap<>();
            BlockPos rootAnchor = generateTree(origin, blocks, random);
            for (Cavity cavity : config.cavities()) {
                rectangular(origin.offset(cavity.from()), origin.offset(cavity.to()), 0, blocks, 0);
            }
            // 只有房间配置存在时才抽取旋转，保持三种旧结构的随机数调用顺序。
            Rotation rotation = config.room().isPresent() ? Util.getRandom(Rotation.values(), random) : Rotation.NONE;
            Map<BlockPos, ResourceLocation> features = new HashMap<>();
            for (FeaturePlacement feature : config.features()) {
                features.put(origin.offset(feature.offset()), feature.feature());
            }
            GridPiece.addPieces(blocks, new ArrayList<>(List.of(
                    Blocks.AIR.defaultBlockState(), config.materials().wood(), config.materials().leaves(), config.roots().endBlock()
            )), features, builder);
            config.room().ifPresent(room -> builder.addPiece(new SimpleTemplatePiece(
                    context.structureTemplateManager(), room.template(), rootAnchor.offset(room.offset().rotate(rotation)), true, true, rotation)));
        });
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.LIVING_TREE.get();
    }

    private BlockPos generateTree(BlockPos centerPos, Object2IntMap<BlockPos> blockMap, WorldgenRandom random) {
        Trunk trunk = config.trunk();
        Limb branches = config.branches();
        Roots roots = config.roots();
        LargeRoot largeRoot = config.largeRoot();
        Foliage foliage = config.foliage();
        // 两个范围都要抽样，即使没有地下主根，旧实现也会消费第二次随机数。
        int treeTrunkHeight = trunk.height().sample(random);
        int largeTreeRootLength = largeRoot.length().sample(random);
        int rootEndBlocks = roots.endBlock().equals(config.materials().wood()) ? 1 : 3;

        List<Vector3f> locationList = new ArrayList<>();
        Vector3f locationStart = new Vector3f();
        Vector3f locationEnd = new Vector3f();

        locationStart.x = (centerPos.getX());
        locationStart.y = (centerPos.getY());
        locationStart.z = (centerPos.getZ());
        locationEnd.x = (centerPos.getX() + random.nextInt(-trunk.endOffset(), trunk.endOffset() + 1));
        locationEnd.y = (centerPos.getY() + treeTrunkHeight);
        locationEnd.z = (centerPos.getZ() + random.nextInt(-trunk.endOffset(), trunk.endOffset() + 1));

        locationList.add(locationStart);
        locationList.add(locationEnd);
        List<Vector3f> leavesTop = ellipsoidPos(foliage.trunkRadiusXZ(), foliage.trunkRadiusY(), foliage.trunkRadiusXZ(), LibMathUtils.fromVector3f(locationEnd), foliage.positionDensity(), random);
        lineSetEllipsoid(leavesTop, foliage.blobRadiusXZ(), foliage.blobRadiusY(), foliage.blobRadiusXZ(), 2, true, blockMap, foliage.density(), random);
        lightningPathList(locationList, 1, 0.125F, random);

        lineSet(locationList, trunk.startRadius(), trunk.endRadius(), 1, true, blockMap);

        stick(random, locationList, blockMap, true, branches, foliage, rootEndBlocks, roots.endSegment(), 0);
        if (roots.enabled()) {
            stick(random, locationList, blockMap, false, roots.shape(), foliage, rootEndBlocks, roots.endSegment(), roots.endWrapCount());
        }

        if (largeRoot.enabled()) {
            locationList.clear();
            locationEnd.x = (centerPos.getX() + random.nextInt(-largeRoot.endOffset(), largeRoot.endOffset() + 1));
            locationEnd.y = (centerPos.getY() - largeTreeRootLength);
            locationEnd.z = (centerPos.getZ() + random.nextInt(-largeRoot.endOffset(), largeRoot.endOffset() + 1));
            locationList.add(locationStart);
            locationList.add(locationEnd);
            lightningPathList(locationList, 1, 0.083F, random);
            lineSet(locationList, largeRoot.startRadius(), largeRoot.endRadius(), 1, true, blockMap);
            ball(largeRoot.entranceRadius(), centerPos, 0, true, blockMap);
            lineSet(locationList, largeRoot.startRadius() * 2 / 5, largeRoot.endRadius() - largeRoot.hollowEndInset(), 0, true, blockMap);
        }
        return LibMathUtils.fromVector3f(locationList.get(locationList.size() / 2 + random.nextInt(-locationList.size() / 4, locationList.size() / 4 + 1)));
    }

    private static void stick(WorldgenRandom random, List<Vector3f> locationList, Object2IntMap<BlockPos> blockMap,
                              boolean branch, Limb shape, Foliage foliage, int endBlocks,
                              int rootEndSegmentLength, int rootEndWrapCount) {
        List<Vector3f> leavesTop = new ArrayList<>();
        int stickCount = shape.count() + random.nextInt(shape.countRandomAddition());
        int length;
        float anCs;
        float everyA;
        float everyB;
        float endX;
        float endY;
        float endZ;
        Vector3f rootEnd;
        for (int stickPlace = 0; stickPlace < stickCount; stickPlace++) {
            anCs = 360.0F / stickCount;
            everyA = anCs * stickPlace * Mth.DEG_TO_RAD;
            everyB = ((((float) random.nextInt(110) - 20) * (float) Math.pow(random.nextDouble(), 3)) * Mth.DEG_TO_RAD);
            length = shape.length() + random.nextInt(shape.lengthRandomAddition());
            endX = length * Mth.cos(everyA) * Mth.cos(everyB);
            endY = length * Mth.sin(everyB);
            endZ = length * Mth.sin(everyA) * Mth.cos(everyB);
            Vector3f stickStart = locationList.get(branch ? Math.max((locationList.size() - (locationList.size() / 11 * 7) - random.nextInt(locationList.size() / 9)), 0) : (random.nextInt(locationList.size() / 9)));
            Vector3f stickEnd = new Vector3f();
            if (branch) {
                Vector3f last = locationList.getLast();
                stickEnd.set(last.x + endX, last.y + endY + shape.endOffset(), last.z + endZ);
            } else {
                Vector3f first = locationList.getFirst();
                stickEnd.set(first.x + endX * 0.5F, first.y - endY + shape.endOffset(), first.z + endZ * 0.5F);
            }
            List<Vector3f> stickList = new ArrayList<>();
            stickList.add(stickStart);
            stickList.add(stickEnd);
            lightningPathList(stickList, 1.0F, 0.125F, random);

            lineSet(stickList, shape.startRadius() + random.nextInt(shape.startRadiusRandomAddition()), shape.endRadius(), 1, true, blockMap);
            if (branch) {
                leavesTop.clear();
                leavesTop = ellipsoidPos(foliage.branchRadiusXZ(), foliage.branchRadiusY(), foliage.branchRadiusXZ(), LibMathUtils.fromVector3f(stickEnd), foliage.positionDensity(), random);
                lineSetEllipsoid(leavesTop, foliage.blobRadiusXZ(), foliage.blobRadiusY(), foliage.blobRadiusXZ(), 2, false, blockMap, foliage.density(), random);
            } else {
                // 根系深入地下的末端改用 endBlocks（生命红木为孢根）填充，提高孢根产量
                if (endBlocks != 1) {
                    int from = Math.max(0, stickList.size() - rootEndSegmentLength);
                    List<Vector3f> rootEndSegment = stickList.subList(from, stickList.size());
                    lineSet(rootEndSegment, shape.endRadius(), shape.endRadius(), endBlocks, true, blockMap);
                    // 再用木材（生命红木）把靠树干一侧的孢根包起来，只留最末端裸露；孢根数量不变
                    int wrapCount = Mth.clamp(rootEndWrapCount, 0, rootEndSegment.size() - 1);
                    BlockPos.MutableBlockPos posCheck = new BlockPos.MutableBlockPos();
                    for (int i = 0; i < wrapCount; i++) {
                        BlockPos center = LibMathUtils.fromVector3f(rootEndSegment.get(i));
                        ball8(posCheck, false, 1, 0, 0, 1, center, blockMap);
                        ball8(posCheck, false, 0, 1, 0, 1, center, blockMap);
                        ball8(posCheck, false, 0, 0, 1, 1, center, blockMap);
                    }
                }
                rootEnd = stickList.getLast();
                ball(shape.endRadius(), LibMathUtils.fromVector3f(rootEnd), endBlocks, true, blockMap);
            }
        }
    }

    // 独立持有基础 codec，避免先访问嵌套配置时触发外层 CODEC 的初始化循环。
    private static final class ConfigCodecs {
        private static final Codec<Integer> NON_NEGATIVE = Codec.intRange(0, 256);
        private static final Codec<Integer> POSITIVE = Codec.intRange(1, 256);
        private static final Codec<Float> RADIUS = Codec.floatRange(0, 64);
    }

    public record Range(int min, int max) {
        public static final Codec<Range> CODEC = RecordCodecBuilder.<Range>create(instance -> instance.group(
                ConfigCodecs.POSITIVE.fieldOf("min").forGetter(Range::min),
                ConfigCodecs.POSITIVE.fieldOf("max").forGetter(Range::max)
        ).apply(instance, Range::new)).validate(value -> value.max >= value.min ? DataResult.success(value) : DataResult.error(() -> "max must be >= min"));
        public int sample(WorldgenRandom random) {
            return random.nextInt(min, max + 1);
        }
    }

    public record Trunk(Range height, int endOffset, float startRadius, float endRadius) {
        public static final Codec<Trunk> CODEC = RecordCodecBuilder.<Trunk>create(instance -> instance.group(
                Range.CODEC.fieldOf("height").forGetter(Trunk::height),
                ConfigCodecs.NON_NEGATIVE.fieldOf("end_offset").forGetter(Trunk::endOffset),
                ConfigCodecs.RADIUS.fieldOf("start_radius").forGetter(Trunk::startRadius),
                ConfigCodecs.RADIUS.fieldOf("end_radius").forGetter(Trunk::endRadius)
        ).apply(instance, Trunk::new)).validate(value -> value.height.min >= 9 ? DataResult.success(value) : DataResult.error(() -> "trunk height must be >= 9"));
    }

    public record Limb(int length, int lengthRandomAddition, int endOffset, int startRadius, int startRadiusRandomAddition, int endRadius, int count, int countRandomAddition) {
        public static final Codec<Limb> CODEC = RecordCodecBuilder.<Limb>create(instance -> instance.group(
                ConfigCodecs.POSITIVE.fieldOf("length").forGetter(Limb::length),
                ConfigCodecs.POSITIVE.fieldOf("length_random_addition").forGetter(Limb::lengthRandomAddition),
                Codec.intRange(-256, 256).fieldOf("end_offset").forGetter(Limb::endOffset),
                ConfigCodecs.POSITIVE.fieldOf("start_radius").forGetter(Limb::startRadius),
                ConfigCodecs.POSITIVE.fieldOf("start_radius_random_addition").forGetter(Limb::startRadiusRandomAddition),
                ConfigCodecs.POSITIVE.fieldOf("end_radius").forGetter(Limb::endRadius),
                ConfigCodecs.NON_NEGATIVE.fieldOf("count").forGetter(Limb::count),
                ConfigCodecs.POSITIVE.fieldOf("count_random_addition").forGetter(Limb::countRandomAddition)
        ).apply(instance, Limb::new));
    }

    public record Roots(boolean enabled, Limb shape, BlockState endBlock, int endSegment, int endWrapCount) {
        public static final Codec<Roots> CODEC = RecordCodecBuilder.<Roots>create(instance -> instance.group(
                Codec.BOOL.fieldOf("enabled").forGetter(Roots::enabled),
                Limb.CODEC.fieldOf("shape").forGetter(Roots::shape),
                BlockState.CODEC.fieldOf("end_block").forGetter(Roots::endBlock),
                Codec.intRange(1, 64).fieldOf("end_segment").forGetter(Roots::endSegment),
                Codec.intRange(0, 64).fieldOf("end_wrap_count").forGetter(Roots::endWrapCount)
        ).apply(instance, Roots::new));
    }

    public record LargeRoot(boolean enabled, Range length, int endOffset, float startRadius, float endRadius, float entranceRadius, float hollowEndInset) {
        public static final Codec<LargeRoot> CODEC = RecordCodecBuilder.<LargeRoot>create(instance -> instance.group(
                Codec.BOOL.fieldOf("enabled").forGetter(LargeRoot::enabled),
                Range.CODEC.fieldOf("length").forGetter(LargeRoot::length),
                ConfigCodecs.NON_NEGATIVE.fieldOf("end_offset").forGetter(LargeRoot::endOffset),
                ConfigCodecs.RADIUS.fieldOf("start_radius").forGetter(LargeRoot::startRadius),
                ConfigCodecs.RADIUS.fieldOf("end_radius").forGetter(LargeRoot::endRadius),
                ConfigCodecs.RADIUS.fieldOf("entrance_radius").forGetter(LargeRoot::entranceRadius),
                ConfigCodecs.RADIUS.fieldOf("hollow_end_inset").forGetter(LargeRoot::hollowEndInset)
        ).apply(instance, LargeRoot::new));
    }

    public record Foliage(float branchRadiusXZ, float branchRadiusY, float trunkRadiusXZ, float trunkRadiusY, float blobRadiusXZ, float blobRadiusY, float positionDensity, float density) {
        public static final Codec<Foliage> CODEC = RecordCodecBuilder.<Foliage>create(instance -> instance.group(
                ConfigCodecs.RADIUS.fieldOf("branch_radius_xz").forGetter(Foliage::branchRadiusXZ),
                ConfigCodecs.RADIUS.fieldOf("branch_radius_y").forGetter(Foliage::branchRadiusY),
                ConfigCodecs.RADIUS.fieldOf("trunk_radius_xz").forGetter(Foliage::trunkRadiusXZ),
                ConfigCodecs.RADIUS.fieldOf("trunk_radius_y").forGetter(Foliage::trunkRadiusY),
                ConfigCodecs.RADIUS.fieldOf("blob_radius_xz").forGetter(Foliage::blobRadiusXZ),
                ConfigCodecs.RADIUS.fieldOf("blob_radius_y").forGetter(Foliage::blobRadiusY),
                Codec.floatRange(0, 1).fieldOf("position_density").forGetter(Foliage::positionDensity),
                Codec.floatRange(0, 1).fieldOf("density").forGetter(Foliage::density)
        ).apply(instance, Foliage::new));
    }

    public record Materials(BlockState wood, BlockState leaves) {
        public static final Codec<Materials> CODEC = RecordCodecBuilder.<Materials>create(instance -> instance.group(
                BlockState.CODEC.fieldOf("wood").forGetter(Materials::wood),
                BlockState.CODEC.fieldOf("leaves").forGetter(Materials::leaves)
        ).apply(instance, Materials::new));
    }

    public record Placement(int minDistanceFromOrigin, int minSurfaceOffsetFromSeaLevel) {
        public static final Codec<Placement> CODEC = RecordCodecBuilder.<Placement>create(instance -> instance.group(
                Codec.intRange(0, 30000000).fieldOf("min_distance_from_origin").forGetter(Placement::minDistanceFromOrigin),
                Codec.intRange(-256, 256).fieldOf("min_surface_offset_from_sea_level").forGetter(Placement::minSurfaceOffsetFromSeaLevel)
        ).apply(instance, Placement::new));
    }

    public record FeaturePlacement(ResourceLocation feature, BlockPos offset) {
        public static final Codec<FeaturePlacement> CODEC = RecordCodecBuilder.<FeaturePlacement>create(instance -> instance.group(
                ResourceLocation.CODEC.fieldOf("feature").forGetter(FeaturePlacement::feature),
                BlockPos.CODEC.fieldOf("offset").forGetter(FeaturePlacement::offset)
        ).apply(instance, FeaturePlacement::new));
    }

    public record Cavity(BlockPos from, BlockPos to) {
        public static final Codec<Cavity> CODEC = RecordCodecBuilder.<Cavity>create(instance -> instance.group(
                BlockPos.CODEC.fieldOf("from").forGetter(Cavity::from),
                BlockPos.CODEC.fieldOf("to").forGetter(Cavity::to)
        ).apply(instance, Cavity::new));
    }

    public record Room(String template, BlockPos offset) {
        public static final Codec<Room> CODEC = RecordCodecBuilder.<Room>create(instance -> instance.group(
                Codec.STRING.fieldOf("template").forGetter(Room::template),
                BlockPos.CODEC.fieldOf("offset").forGetter(Room::offset)
        ).apply(instance, Room::new));
    }

    public record TreeConfig(Trunk trunk, Limb branches, Roots roots, LargeRoot largeRoot, Foliage foliage, Materials materials, Placement placement, List<FeaturePlacement> features, List<Cavity> cavities, Optional<Room> room) {
        public static final Codec<TreeConfig> CODEC = RecordCodecBuilder.<TreeConfig>create(instance -> instance.group(
                Trunk.CODEC.fieldOf("trunk").forGetter(TreeConfig::trunk),
                Limb.CODEC.fieldOf("branches").forGetter(TreeConfig::branches),
                Roots.CODEC.fieldOf("roots").forGetter(TreeConfig::roots),
                LargeRoot.CODEC.fieldOf("large_root").forGetter(TreeConfig::largeRoot),
                Foliage.CODEC.fieldOf("foliage").forGetter(TreeConfig::foliage),
                Materials.CODEC.fieldOf("materials").forGetter(TreeConfig::materials),
                Placement.CODEC.fieldOf("placement").forGetter(TreeConfig::placement),
                FeaturePlacement.CODEC.listOf().optionalFieldOf("features", List.of()).forGetter(TreeConfig::features),
                Cavity.CODEC.listOf().optionalFieldOf("cavities", List.of()).forGetter(TreeConfig::cavities),
                Room.CODEC.optionalFieldOf("room").forGetter(TreeConfig::room)
        ).apply(instance, TreeConfig::new));
    }
}
