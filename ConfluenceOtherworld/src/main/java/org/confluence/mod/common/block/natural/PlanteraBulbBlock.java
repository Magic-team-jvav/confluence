package org.confluence.mod.common.block.natural;

import com.mojang.serialization.MapCodec;
import it.unimi.dsi.fastutil.longs.Long2ObjectArrayMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.confluence.lib.util.LibUtils;
import org.confluence.lib.util.ReturnException;
import org.confluence.mod.client.model.block.PlanteraBulbBlockModel;
import org.confluence.mod.client.renderer.item.SimpleGeoItemRenderer;
import org.confluence.mod.common.data.saved.KillBoard;
import org.confluence.mod.common.entity.boss.Plantera;
import org.confluence.mod.common.init.block.NatureBlocks;
import org.confluence.mod.common.init.entity.BossEntities;
import org.confluence.mod.util.ModUtils;
import org.confluence.mod.util.OverworldUtils;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/// 世纪之花花苞：与幼虫同类的「破坏即召唤 Boss」方块，破坏后召唤世纪之花。
/// 使用 GeckoLib 几何模型渲染，碰撞箱为整方块 16×16×16 像素，发出等级 4 的光。
public class PlanteraBulbBlock extends Block implements EntityBlock {
    public static final MapCodec<PlanteraBulbBlock> CODEC = simpleCodec(PlanteraBulbBlock::new);
    /// 16×16×16 像素，即整方块；模型本身比一个方块大得多，会伸出方块之外。
    private static final VoxelShape SHAPE = Shapes.block();

    public PlanteraBulbBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<PlanteraBulbBlock> codec() {
        return CODEC;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BEntity(pos, state);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        super.onRemove(state, level, pos, newState, movedByPiston);
        /// 被替换成别的方块（或空气）时召唤世纪之花，同幼虫召唤蜂后的做法。
        if (!state.is(newState.getBlock()) &&
                level instanceof ServerLevel serverLevel &&
                serverLevel.hasNearbyAlivePlayer(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 50)
        ) {
            ModUtils.summonBoss(serverLevel, pos, new Plantera(BossEntities.PLANTERA.get(), level), false);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!canSurvive(state, level, pos)) {
            level.destroyBlock(pos, false);
        }
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        level.scheduleTick(pos, this, 1);
        return state;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).is(NatureBlocks.JUNGLE_GRASS_BLOCK);
    }

    private static final AtomicBoolean spawned = new AtomicBoolean();

    /// [世纪之花球茎](https://terraria.wiki.gg/zh/wiki/%E4%B8%96%E7%BA%AA%E4%B9%8B%E8%8A%B1%E7%90%83%E8%8C%8E)
    public static boolean canGrow(ServerLevel level, BlockState state, BlockPos pos) {
        if (state.canBeReplaced() &&
                state.getFluidState().isEmpty() &&
                OverworldUtils.belowSurface(pos.getY()) &&
                level.getGameTime() % 12000L == 0 &&
                !spawned.get() &&
                KillBoard.INSTANCE.isAllMechBossDefeated()
        ) {
            spawned.set(true);
            try {
                Long2ObjectMap<ChunkAccess> map = new Long2ObjectArrayMap<>();
                ChunkPos.rangeClosed(new ChunkPos(pos), SectionPos.blockToSectionCoord(150 * 2 / 3)).forEach(chunkPos -> {
                    ChunkAccess access = map.computeIfAbsent(chunkPos.toLong(), l -> LibUtils.getChunkIfLoaded(level, chunkPos.x, chunkPos.z));
                    if (access != null) {
                        for (LevelChunkSection section : access.getSections()) {
                            if (section.maybeHas(s -> s.is(NatureBlocks.PLANTERA_BULB))) {
                                throw new ReturnException();
                            }
                        }
                    }
                });
            } catch (ReturnException e) {
                return false;
            }
            return true;
        }
        if (level.getGameTime() % 12000L != 0 && spawned.get()) {
            spawned.set(false);
        }
        return false;
    }

    public static class BEntity extends BlockEntity implements GeoBlockEntity {
        private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

        public BEntity(BlockPos pos, BlockState state) {
            super(NatureBlocks.PLANTERA_BULB_ENTITY.get(), pos, state);
        }

        @Override
        public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {}

        @Override
        public AnimatableInstanceCache getAnimatableInstanceCache() {
            return cache;
        }
    }

    public static class BItem extends BlockItem implements GeoItem {
        private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

        public BItem(PlanteraBulbBlock block) {
            super(block, new Properties());
        }

        @Override
        public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) {
            consumer.accept(new SimpleGeoItemRenderer<>(PlanteraBulbBlockModel.MODEL, PlanteraBulbBlockModel.TEXTURE, null));
        }

        @Override
        public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {}

        @Override
        public AnimatableInstanceCache getAnimatableInstanceCache() {
            return cache;
        }
    }
}
