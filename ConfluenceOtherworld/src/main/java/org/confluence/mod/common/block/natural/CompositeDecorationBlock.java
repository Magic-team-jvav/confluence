package org.confluence.mod.common.block.natural;

import com.mojang.math.Transformation;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.Object2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import org.confluence.lib.util.LibUtils;
import org.confluence.mod.Confluence;
import org.jetbrains.annotations.NotNull;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

/// 组合地形装饰。地形生成调用 place，手动放置使用 BItem。主格和子格共用同一方块和物品。
public abstract class CompositeDecorationBlock extends Block implements EntityBlock {
    public static final ModelProperty<List<Part>> PARTS = new ModelProperty<>();

    private final Supplier<BlockEntityType<BEntity>> type;

    protected CompositeDecorationBlock(Properties properties, Supplier<BlockEntityType<BEntity>> type) {
        super(properties.noOcclusion().dynamicShape().pushReaction(PushReaction.BLOCK));
        this.type = type;
    }

    @Override
    public final BEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BEntity(pos, state);
    }

    @Override
    public final RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public final VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return level.getBlockEntity(pos) instanceof BEntity cell ? cell.layout.shape : Shapes.empty();
    }

    /// pos 为主格。只生成一次布局，任一格无法放置时返回 false 并保留原有方块。
    public final boolean place(WorldGenLevel level, BlockPos pos, BlockState state) {
        if (!state.is(this) || !canReplace(level, pos) || !state.canSurvive(level, pos)) {
            return false;
        }

        List<Part> parts = new ObjectArrayList<>();
        addParts(state, level.getRandom(), parts::add);
        List<Part> layout = List.copyOf(parts);
        Map<BlockPos, VoxelShape> cells = new Object2ObjectLinkedOpenHashMap<>();
        generateChildren(state, layout, (offset, shape) -> cells.merge(offset.immutable(), shape, Shapes::or));
        cells.putIfAbsent(BlockPos.ZERO, Shapes.block());

        for (var cell : cells.entrySet()) {
            BlockPos at = pos.offset(cell.getKey());
            if (!cell.getKey().equals(BlockPos.ZERO) && !canReplace(level, at)) {
                return false;
            }
            if (hasCollision && !level.isUnobstructed(null, cell.getValue().move(at.getX(), at.getY(), at.getZ()))) {
                return false;
            }
        }

        VoxelShape mainShape = cells.remove(BlockPos.ZERO);
        Map<BlockPos, BlockState> replaced = new Object2ObjectLinkedOpenHashMap<>();
        for (var cell : cells.entrySet()) {
            BlockPos offset = cell.getKey();
            Layout child = new Layout(offset, cell.getValue(), List.of(), List.of());
            if (!placeCell(level, pos.offset(offset), state, child, replaced)) {
                return false;
            }
        }
        // 最后写主格。子格回滚时找不到已建立关联的主格，不会触发连锁拆除。
        Layout main = new Layout(BlockPos.ZERO, mainShape, layout, List.copyOf(cells.keySet()));
        return placeCell(level, pos, state, main, replaced);
    }

    @Override
    public final void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!level.isClientSide && !next.is(this) && level.getBlockEntity(pos) instanceof BEntity cell) {
            Layout layout = cell.layout;
            if (layout.offset.equals(BlockPos.ZERO)) {
                for (BlockPos offset : layout.children) {
                    BlockPos at = pos.offset(offset);
                    if (
                            level.getBlockState(at).is(this)
                                    && level.getBlockEntity(at) instanceof BEntity child
                                    && child.layout.offset.equals(offset)
                    ) {
                        level.removeBlock(at, false);
                    }
                }
            } else {
                BlockPos main = pos.subtract(layout.offset);
                if (
                        level.getBlockState(main).is(this)
                                && level.getBlockEntity(main) instanceof BEntity parent
                                && parent.layout.children.contains(layout.offset)
                ) {
                    level.removeBlock(main, false);
                }
            }
        }
        super.onRemove(state, level, pos, next, moving);
    }

    /// 用 add 提交本次装饰的模型和变换。只在服务端放置时抽取随机数。
    protected abstract void addParts(BlockState state, RandomSource random, Consumer<Part> add);

    /// 根据已选部件提交相对主格的占位和格内形状。零偏移可指定主格形状，默认主格为整格。
    protected void generateChildren(BlockState state, List<Part> parts, BiConsumer<BlockPos, VoxelShape> add) {
    }

    private static boolean canReplace(WorldGenLevel level, BlockPos pos) {
        if (
                level.isOutsideBuildHeight(pos) || !level.getWorldBorder().isWithinBounds(pos)
                        || !level.ensureCanWrite(pos) || !LibUtils.hasChunkAt(level, pos)
        ) {
            return false;
        }
        BlockState old = level.getBlockState(pos);
        return old.canBeReplaced() && !old.hasBlockEntity();
    }

    private static boolean placeCell(WorldGenLevel level, BlockPos pos, BlockState state, Layout layout, Map<BlockPos, BlockState> replaced) {
        BlockState old = level.getBlockState(pos);
        if (level.setBlock(pos, state, UPDATE_CLIENTS)) {
            replaced.put(pos, old);
            if (level.getBlockEntity(pos) instanceof BEntity entity) {
                entity.setLayout(layout);
                entity.setChanged();
                return true;
            }
        }
        replaced.forEach((at, previous) -> {
            if (level.getBlockState(at) == state) {
                level.setBlock(at, previous, UPDATE_CLIENTS);
            }
        });
        return false;
    }

    /// model 是独立模型的资源位置，例如 confluence:decoration/crystal。变换在主格局部坐标中应用。
    public record Part(ResourceLocation model, Transformation transform) {
        private static final Codec<Part> CODEC = RecordCodecBuilder.create(builder -> builder.group(
                ResourceLocation.CODEC.fieldOf("model").forGetter(Part::model),
                ExtraCodecs.MATRIX4F.xmap(Transformation::new, Transformation::getMatrix).fieldOf("transform").forGetter(Part::transform)
        ).apply(builder, Part::new));

        /// 偏移单位为格，缩放和旋转以模型中心为原点。自定义支点可直接传入 Transformation。
        public Part(ResourceLocation model, Vector3f offset, Quaternionf rotation, Vector3f scale) {
            this(model, new Transformation(offset, rotation, scale, null).blockCenterToCorner());
        }
    }

    public static final class BItem extends BlockItem {
        public BItem(CompositeDecorationBlock block) {
            super(block, new Properties());
        }

        @Override
        protected boolean placeBlock(BlockPlaceContext context, BlockState state) {
            if (context.getLevel() instanceof ServerLevel level) {
                return ((CompositeDecorationBlock) getBlock()).place(level, context.getClickedPos(), state);
            }
            return super.placeBlock(context, state);
        }
    }

    public static final class BEntity extends BlockEntity {
        private volatile Layout layout = Layout.EMPTY;
        private volatile ModelData modelData = ModelData.EMPTY;

        public BEntity(BlockPos pos, BlockState state) {
            super(((CompositeDecorationBlock) state.getBlock()).type.get(), pos, state);
        }

        @Override
        public @NotNull ModelData getModelData() {
            return modelData;
        }

        @Override
        public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
            return saveCustomOnly(registries);
        }

        @Override
        public ClientboundBlockEntityDataPacket getUpdatePacket() {
            return ClientboundBlockEntityDataPacket.create(this);
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            Layout.CODEC.encodeStart(NbtOps.INSTANCE, layout)
                    .resultOrPartial(Confluence.LOGGER::error).ifPresent(data -> tag.put("Layout", data));
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            Layout layout = Layout.CODEC.parse(NbtOps.INSTANCE, tag.getCompound("Layout"))
                    .resultOrPartial(Confluence.LOGGER::error).orElse(Layout.EMPTY);
            setLayout(layout);
        }

        private void setLayout(Layout layout) {
            boolean changed = !this.layout.parts.equals(layout.parts);
            this.layout = layout;
            if (changed) {
                this.modelData = layout.parts.isEmpty() ? ModelData.EMPTY : ModelData.of(PARTS, layout.parts);
            }
            if (level != null && level.isClientSide) {
                if (changed) {
                    requestModelDataUpdate();
                }
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), UPDATE_CLIENTS);
            }
        }
    }

    private record Layout(BlockPos offset, VoxelShape shape, List<Part> parts,
                          List<BlockPos> children) {
        private static final Layout EMPTY = new Layout(BlockPos.ZERO, Shapes.block(), List.of(), List.of());
        private static final Codec<AABB> BOX = RecordCodecBuilder.create(builder -> builder.group(
                Vec3.CODEC.fieldOf("min").forGetter(box -> new Vec3(box.minX, box.minY, box.minZ)),
                Vec3.CODEC.fieldOf("max").forGetter(box -> new Vec3(box.maxX, box.maxY, box.maxZ))
        ).apply(builder, AABB::new));
        private static final Codec<VoxelShape> SHAPE = BOX.listOf().xmap(
                boxes -> boxes.stream().map(Shapes::create).reduce(Shapes.empty(), Shapes::or), VoxelShape::toAabbs
        );
        private static final Codec<Layout> CODEC = RecordCodecBuilder.create(builder -> builder.group(
                BlockPos.CODEC.optionalFieldOf("offset", BlockPos.ZERO).forGetter(Layout::offset),
                SHAPE.optionalFieldOf("shape", Shapes.block()).forGetter(Layout::shape),
                Part.CODEC.listOf().optionalFieldOf("parts", List.of()).forGetter(Layout::parts),
                BlockPos.CODEC.listOf().optionalFieldOf("children", List.of()).forGetter(Layout::children)
        ).apply(builder, Layout::new));
    }
}
