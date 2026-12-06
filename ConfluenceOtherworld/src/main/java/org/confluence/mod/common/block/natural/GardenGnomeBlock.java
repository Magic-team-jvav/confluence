package org.confluence.mod.common.block.natural;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.confluence.mod.common.init.ModEffects;
import org.confluence.mod.common.init.ModParticleTypes;
import org.confluence.mod.common.init.block.DecorativeBlocks;
import org.jetbrains.annotations.Nullable;

public class GardenGnomeBlock extends BaseEntityBlock {
    public static final MapCodec<GardenGnomeBlock> CODEC = simpleCodec(GardenGnomeBlock::new);
    /// 四向朝向：模型正面朝 FACING。
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    /// 碰撞箱：长 4、宽 4、高 16（像素），水平居中。
    private static final VoxelShape SHAPE = Block.box(6.0, 0.0, 6.0, 10.0, 16.0, 10.0);

    public GardenGnomeBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /// 用烘焙模型渲染（BaseEntityBlock 默认是 ENTITYBLOCK_ANIMATED），方块实体只保留幸运效果。
    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    /// 破坏时用专属粒子。
    @Override
    public void playerDestroy(Level level, Player player, BlockPos pos, BlockState state, @Nullable BlockEntity blockEntity, ItemStack tool) {
        super.playerDestroy(level, player, pos, state, blockEntity, tool);
        if (level instanceof ServerLevel serverLevel) {
            spawnBreakParticles(serverLevel, pos, level.random);
        }
    }

    private static void spawnBreakParticles(ServerLevel level, BlockPos pos, RandomSource random) {
        double centerX = pos.getX() + 0.5;
        double centerY = pos.getY() + 0.5;
        double centerZ = pos.getZ() + 0.5;
        for (int i = 0; i < 16; i++) {
            level.sendParticles(ModParticleTypes.GARDEN_GNOME_PARTICLE.get(),
                    centerX + (random.nextDouble() - 0.5) * 0.25,
                    centerY + (random.nextDouble() - 0.5) * 0.9,
                    centerZ + (random.nextDouble() - 0.5) * 0.25,
                    1, 0.0, 0.0, 0.0, 0.0);
        }
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, DecorativeBlocks.GARDEN_GNOME_ENTITY.get(), (world, pos, blockState, entity) -> {
            if (world.getGameTime() % 20 != 0) return;
            for (var player : world.players()) {
                if (player.distanceToSqr(pos.getCenter()) <= 16 * 16) {
                    player.addEffect(new MobEffectInstance(ModEffects.GARDEN_GNOME_LUCK, 40, 0, true, false));
                }
            }
        });
    }

    public static class BEntity extends BlockEntity {
        public BEntity(BlockPos pos, BlockState state) {
            super(DecorativeBlocks.GARDEN_GNOME_ENTITY.get(), pos, state);
        }
    }
}
