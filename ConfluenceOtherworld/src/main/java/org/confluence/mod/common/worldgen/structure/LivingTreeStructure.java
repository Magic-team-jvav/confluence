package org.confluence.mod.common.worldgen.structure;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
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

import java.util.List;
import java.util.Optional;

import static org.confluence.lib.util.LibGeometryUtils.ellipsoidPos;
import static org.confluence.lib.util.LibGeometryUtils.lightningPathList;
import static org.confluence.lib.util.LibStructureUtils.*;

/// 三种生命树共用同一生成器，结构 JSON 的 tree 字段决定树形、材质和附加内容。
public class LivingTreeStructure extends Structure {
    public static final MapCodec<LivingTreeStructure> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            settingsCodec(instance),
            TreeConfig.CODEC.fieldOf("tree").forGetter(tree -> tree.config)
    ).apply(instance, LivingTreeStructure::new));
    public static final ResourceKey<ConfiguredFeature<?, ?>> LIVING_IVY_CHESTS = Confluence.asResourceKey(Registries.CONFIGURED_FEATURE, "living_ivy_chests");
    private static final int AIR = 0;
    private static final int WOOD = 1;
    private static final int LEAVES = 2;
    private static final int ROOT_END = 3;

    private final TreeConfig config;
    private final List<BlockState> palette;

    public LivingTreeStructure(StructureSettings settings, TreeConfig config) {
        super(settings);
        this.config = config;
        this.palette = List.of(Blocks.AIR.defaultBlockState(), config.materials().wood(), config.materials().leaves(), config.roots().endBlock());
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.LIVING_TREE.get();
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        int x = context.chunkPos().getMiddleBlockX();
        int z = context.chunkPos().getMiddleBlockZ();
        int y = getHeight(x, z, context);
        Placement placement = config.placement();
        long distance = placement.minDistanceFromOrigin();
        if (
                (long) x * x + (long) z * z <= distance * distance ||
                y < context.chunkGenerator().getSeaLevel() + placement.minSurfaceOffsetFromSeaLevel()
        ) {
            return Optional.empty();
        }

        return onTopOfChunkCenter(context, Heightmap.Types.WORLD_SURFACE_WG, builder -> {
            WorldgenRandom random = context.random();
            BlockPos origin = context.chunkPos().getMiddleBlockPosition(y);
            Object2IntMap<BlockPos> blocks = new Object2IntOpenHashMap<>();
            BlockPos anchor = generateTree(origin, blocks, random);
            for (Cavity cavity : config.cavities()) {
                rectangular(origin.offset(cavity.from()), origin.offset(cavity.to()), AIR, blocks, 0);
            }
            var features = new Object2ObjectOpenHashMap<BlockPos, ResourceLocation>(config.features().size());
            for (FeaturePlacement feature : config.features()) {
                features.put(origin.offset(feature.offset()), feature.feature());
            }
            GridPiece.addPieces(blocks, palette, features, builder);
            config.room().ifPresent(room -> {
                // 地物和空腔相对地表树基定位，只有地下房间的偏移随模板一起旋转。
                Rotation rotation = Util.getRandom(Rotation.values(), random);
                BlockPos start = anchor.offset(room.offset().rotate(rotation));
                builder.addPiece(new SimpleTemplatePiece(context.structureTemplateManager(), room.template(), start, true, true, rotation));
            });
        });
    }

    /// 返回地下房间的锚点。保留旧版的抽样顺序，避免同一种子生成的树形发生变化。
    private BlockPos generateTree(BlockPos origin, Object2IntMap<BlockPos> blocks, WorldgenRandom random) {
        Trunk trunk = config.trunk();
        LargeRoot largeRoot = config.largeRoot();
        int height = trunk.height().sample(random);
        // 两种红木即使没有地下主根，旧实现也会在生成树冠前抽取主根长度。
        int depth = largeRoot.length().sample(random);
        Vector3f base = new Vector3f(origin.getX(), origin.getY(), origin.getZ());
        Vector3f top = offsetEnd(origin, height, trunk.endOffset(), random);
        List<Vector3f> path = ObjectArrayList.of(base, top);
        addFoliage(top, true, blocks, random);
        lightningPathList(path, 1, 0.125F, random);
        lineSet(path, trunk.startRadius(), trunk.endRadius(), WOOD, true, blocks);

        growLimbs(path, config.branches(), true, blocks, random);
        if (config.roots().enabled()) {
            growLimbs(path, config.roots().shape(), false, blocks, random);
        }
        if (largeRoot.enabled()) {
            path.clear();
            path.add(base);
            path.add(offsetEnd(origin, -depth, largeRoot.endOffset(), random));
            lightningPathList(path, 1, 0.083F, random);
            lineSet(path, largeRoot.startRadius(), largeRoot.endRadius(), WOOD, true, blocks);
            ball(largeRoot.entranceRadius(), origin, AIR, true, blocks);
            lineSet(path, largeRoot.startRadius() * 2 / 5, largeRoot.endRadius() - largeRoot.hollowEndInset(), AIR, true, blocks);
        }
        int quarter = path.size() / 4;
        return LibMathUtils.fromVector3f(path.get(path.size() / 2 + random.nextInt(-quarter, quarter + 1)));
    }

    private static Vector3f offsetEnd(BlockPos origin, int deltaY, int offset, WorldgenRandom random) {
        return new Vector3f(
                origin.getX() + random.nextInt(-offset, offset + 1),
                origin.getY() + deltaY,
                origin.getZ() + random.nextInt(-offset, offset + 1)
        );
    }

    private void addFoliage(Vector3f end, boolean top, Object2IntMap<BlockPos> blocks, WorldgenRandom random) {
        Foliage foliage = config.foliage();
        float xz = top ? foliage.trunkRadiusXZ() : foliage.branchRadiusXZ();
        float y = top ? foliage.trunkRadiusY() : foliage.branchRadiusY();
        List<Vector3f> centers = ellipsoidPos(xz, y, xz, LibMathUtils.fromVector3f(end), foliage.positionDensity(), random);
        lineSetEllipsoid(centers, foliage.blobRadiusXZ(), foliage.blobRadiusY(), foliage.blobRadiusXZ(), LEAVES, top, blocks, foliage.density(), random);
    }

    private void growLimbs(List<Vector3f> trunk, Limb shape, boolean branch, Object2IntMap<BlockPos> blocks, WorldgenRandom random) {
        int count = shape.count() + random.nextInt(shape.countRandomAddition());
        int size = trunk.size();
        Vector3f origin = branch ? trunk.getLast() : trunk.getFirst();
        for (int i = 0; i < count; i++) {
            float yaw = 360.0F / count * i * Mth.DEG_TO_RAD;
            float pitch = (random.nextInt(110) - 20) * (float) Math.pow(random.nextDouble(), 3) * Mth.DEG_TO_RAD;
            int length = shape.length() + random.nextInt(shape.lengthRandomAddition());
            float dx = length * Mth.cos(yaw) * Mth.cos(pitch);
            float dy = length * Mth.sin(pitch);
            float dz = length * Mth.sin(yaw) * Mth.cos(pitch);
            // 枝条向树冠四周伸展，侧根从树基附近向下生长，水平跨度减半。
            int index = random.nextInt(size / 9);
            if (branch) index = Mth.clamp(size - size / 11 * 7 - index, 0, size - 1);
            Vector3f end = branch
                    ? new Vector3f(origin.x + dx, origin.y + dy + shape.endOffset(), origin.z + dz)
                    : new Vector3f(origin.x + dx * 0.5F, origin.y - dy + shape.endOffset(), origin.z + dz * 0.5F);
            List<Vector3f> path = ObjectArrayList.of(trunk.get(index), end);
            lightningPathList(path, 1, 0.125F, random);
            int radius = shape.startRadius() + random.nextInt(shape.startRadiusRandomAddition());
            lineSet(path, radius, shape.endRadius(), WOOD, true, blocks);
            if (branch) {
                addFoliage(end, false, blocks, random);
            } else {
                finishRoot(path, blocks);
            }
        }
    }

    private void finishRoot(List<Vector3f> path, Object2IntMap<BlockPos> blocks) {
        Roots roots = config.roots();
        int radius = roots.shape().endRadius();
        if (roots.endBlock() == config.materials().wood()) {
            // lineSet 按点数插值，最后一个点尚未达到配置的末端半径。
            ball(radius, LibMathUtils.fromVector3f(path.getLast()), WOOD, true, blocks);
            return;
        }

        // 末端的长度按路径采样点计。包裹时保留最末一点裸露，木材只填充空位，不覆盖孢根。
        int from = Math.max(0, path.size() - roots.endSegment());
        List<Vector3f> tip = path.subList(from, path.size());
        lineSet(tip, radius, radius, ROOT_END, true, blocks);
        int wrap = Math.min(roots.endWrapCount(), tip.size() - 1);
        if (wrap == 0) return;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int i = 0; i < wrap; i++) {
            BlockPos center = LibMathUtils.fromVector3f(tip.get(i));
            ball8(cursor, false, 1, 0, 0, WOOD, center, blocks);
            ball8(cursor, false, 0, 1, 0, WOOD, center, blocks);
            ball8(cursor, false, 0, 0, 1, WOOD, center, blocks);
        }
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

    /// 独立持有基础 Codec，避免先访问嵌套配置时触发外层 CODEC 的初始化循环。
    private static final class ConfigCodecs {
        private static final Codec<Integer> NON_NEGATIVE = Codec.intRange(0, 256);
        private static final Codec<Integer> POSITIVE = Codec.intRange(1, 256);
        private static final Codec<Float> RADIUS = Codec.floatRange(0, 64);
    }
}
