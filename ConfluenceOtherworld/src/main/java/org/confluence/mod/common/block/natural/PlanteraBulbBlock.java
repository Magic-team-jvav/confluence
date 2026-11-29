package org.confluence.mod.common.block.natural;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.confluence.mod.client.model.block.PlanteraBulbBlockModel;
import org.confluence.mod.client.renderer.item.SimpleGeoItemRenderer;
import org.confluence.mod.common.entity.boss.Plantera;
import org.confluence.mod.common.init.block.NatureBlocks;
import org.confluence.mod.common.init.entity.BossEntities;
import org.confluence.mod.util.ModUtils;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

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
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel serverLevel) {
            ModUtils.summonBoss(serverLevel, pos, new Plantera(BossEntities.PLANTERA.get(), level), false);
        }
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
