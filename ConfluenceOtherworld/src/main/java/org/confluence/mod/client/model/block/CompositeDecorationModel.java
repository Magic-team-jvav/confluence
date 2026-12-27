package org.confluence.mod.client.model.block;

import com.google.common.cache.CacheBuilder;
import com.google.common.collect.ImmutableListMultimap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.FaceBakery;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.IQuadTransformer;
import net.neoforged.neoforge.client.model.QuadTransformers;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.confluence.lib.util.LibUtils;
import org.confluence.mod.common.block.natural.CompositeDecorationBlock;
import org.confluence.mod.common.block.natural.CompositeDecorationBlock.Part;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.concurrent.ConcurrentMap;

public final class CompositeDecorationModel extends BakedModelWrapper<BakedModel> {
    /// 方块实体持有不可变布局。换布局或卸载后旧键可回收，资源重载会创建新的模型和缓存。
    private final ConcurrentMap<List<Part>, Mesh> meshes = CacheBuilder.newBuilder().weakKeys().<List<Part>, Mesh>build().asMap();

    public CompositeDecorationModel(BakedModel originalModel) {
        super(originalModel);
    }

    /// 将 models/decoration 下的 JSON 烘焙为独立模型，无须注册部件方块。
    public static void registerParts(ModelEvent.RegisterAdditional event) {
        FileToIdConverter files = FileToIdConverter.json("models/decoration");
        for (var file : files.listMatchingResources(Minecraft.getInstance().getResourceManager()).keySet()) {
            event.register(ModelResourceLocation.standalone(files.fileToId(file).withPrefix("decoration/")));
        }
    }

    @Override
    public @NotNull ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource random, ModelData data) {
        return mesh(state, data).layers;
    }

    @Override
    public @NotNull List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random, ModelData data, @Nullable RenderType renderType) {
        if (state == null) {
            return super.getQuads(null, side, random, data, renderType);
        }
        // 部件旋转、平移后原来的剔除方向不再对应主格边界，全部归入无方向批次，只提交一次。
        if (side != null) return List.of();
        Mesh mesh = mesh(state, data);
        return renderType == null ? mesh.all : mesh.quads.get(renderType);
    }

    private Mesh mesh(BlockState state, ModelData data) {
        List<Part> parts = data.get(CompositeDecorationBlock.PARTS);
        if (parts == null || parts.isEmpty()) return Mesh.EMPTY;
        Mesh cached = meshes.get(parts);
        if (cached != null) return cached;
        return meshes.computeIfAbsent(parts, layout -> bake(state, layout));
    }

    private static Mesh bake(BlockState state, List<Part> parts) {
        var models = Minecraft.getInstance().getModelManager();
        var quads = ImmutableListMultimap.<RenderType, BakedQuad>builder();
        RandomSource random = RandomSource.create(42L);
        for (Part part : parts) {
            BakedModel model = models.getModel(ModelResourceLocation.standalone(part.model()));
            IQuadTransformer transform = QuadTransformers.applying(part.transform());
            for (RenderType layer : model.getRenderTypes(state, random, ModelData.EMPTY)) {
                append(quads, layer, model.getQuads(state, null, random, ModelData.EMPTY, layer), transform);
                for (Direction side : LibUtils.DIRECTIONS) {
                    append(quads, layer, model.getQuads(state, side, random, ModelData.EMPTY, layer), transform);
                }
            }
        }
        return new Mesh(quads.build());
    }

    private static void append(ImmutableListMultimap.Builder<RenderType, BakedQuad> output, RenderType layer, List<BakedQuad> source, IQuadTransformer transform) {
        for (BakedQuad original : source) {
            BakedQuad quad = transform.process(original);
            // 变换器处理顶点和法线，明暗计算还会读取四边形自身的朝向。
            Direction facing = FaceBakery.calculateFacing(quad.getVertices());
            if (facing != quad.getDirection()) {
                quad = new BakedQuad(quad.getVertices(), quad.getTintIndex(), facing, quad.getSprite(), quad.isShade(), quad.hasAmbientOcclusion());
            }
            output.put(layer, quad);
        }
    }

    private record Mesh(ChunkRenderTypeSet layers,
                        ImmutableListMultimap<RenderType, BakedQuad> quads, List<BakedQuad> all) {
        private static final Mesh EMPTY = new Mesh(ImmutableListMultimap.of());

        private Mesh(ImmutableListMultimap<RenderType, BakedQuad> quads) {
            this(ChunkRenderTypeSet.of(quads.keySet()), quads, quads.values().asList());
        }
    }
}
