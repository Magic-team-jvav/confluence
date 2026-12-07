package org.confluence.mod.common.block.functional;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Portal;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import org.confluence.mod.common.attachment.TemplePortalFallProtection;
import org.confluence.mod.network.s2c.TemplePortalRejectedPacketS2C;
import org.jetbrains.annotations.Nullable;

import java.util.*;

public class TemplePortalBlock extends Block implements Portal, LiquidBlockContainer {
    public static final MapCodec<TemplePortalBlock> CODEC = simpleCodec(TemplePortalBlock::new);
    public static final BooleanProperty HANGING = BlockStateProperties.HANGING;
    private static final VoxelShape SHAPE = Block.box(0, 6, 0, 16, 12, 16);
    private static final VoxelShape HANGING_SHAPE = Block.box(0, 4, 0, 16, 10, 16);

    public TemplePortalBlock(Properties properties) {
        super(properties.strength(-1.0F, 3600000.0F).pushReaction(PushReaction.BLOCK).noCollission().dynamicShape());
        registerDefaultState(stateDefinition.any().setValue(HANGING, false));
    }

    @Override
    public MapCodec<TemplePortalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HANGING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(HANGING, context.getClickedFace() == Direction.DOWN);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (context instanceof EntityCollisionContext entityContext && entityContext.getEntity() instanceof Player player
                && !player.isCreative() && !player.isSpectator()) return Shapes.empty();
        return getTriggerShape(state);
    }

    public static VoxelShape getTriggerShape(BlockState state) {
        return state.getValue(HANGING) ? HANGING_SHAPE : SHAPE;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) { return 0; }

    @Override
    public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player, boolean willHarvest, FluidState fluid) {
        // 只允许真正的创造模式玩家直接拆除；机器假玩家仍受保护限制。
        if (player instanceof FakePlayer || !player.isCreative()) return false;
        return super.onDestroyedByPlayer(state, level, pos, player, willHarvest, fluid);
    }

    @Override
    public boolean canEntityDestroy(BlockState state, BlockGetter level, BlockPos pos, Entity entity) { return false; }

    @Override
    public boolean canDropFromExplosion(BlockState state, BlockGetter level, BlockPos pos, Explosion explosion) { return false; }

    @Override
    public void onBlockExploded(BlockState state, Level level, BlockPos pos, Explosion explosion) {}

    @Override
    protected boolean canBeReplaced(BlockState state, Fluid fluid) { return false; }

    @Override
    public boolean canPlaceLiquid(@Nullable Player player, BlockGetter level, BlockPos pos, BlockState state, Fluid fluid) { return false; }

    @Override
    public boolean placeLiquid(LevelAccessor level, BlockPos pos, BlockState state, FluidState fluid) { return false; }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (!Shapes.joinIsNotEmpty(
                Shapes.create(entity.getBoundingBox().move(-pos.getX(), -pos.getY(), -pos.getZ())),
                getTriggerShape(state), BooleanOp.AND)) return;
        // 与能否传送无关：等待、冷却中以及亚空间内的门面接触都立即给予保护。
        TemplePortalFallProtection.grant(entity);
        if (TemplePortalTravel.canEnter(level, state, entity) && entity.canUsePortal(false)) {
            // 不走末地门的通关字幕或末地出生平台逻辑。
            entity.setAsInsidePortal(this, pos);
        }
    }

    @Override
    public int getPortalTransitionTime(ServerLevel level, Entity entity) {
        return entity instanceof Player ? 5 : 0; // 玩家留出渐黑时间；其他实体不等待。
    }

    @Override
    public @Nullable DimensionTransition getPortalDestination(ServerLevel level, Entity entity, BlockPos pos) {
        var destination = TemplePortalTravel.destination(level, entity, pos);
        if (destination == null && entity instanceof ServerPlayer player) {
            PacketDistributor.sendToPlayer(player, TemplePortalRejectedPacketS2C.INSTANCE);
            player.displayClientMessage(Component.translatable("message.confluence.temple_portal.cannot_travel"), true);
        }
        return destination;
    }

    @Override
    protected boolean skipRendering(BlockState state, BlockState adjacentState, Direction side) {
        return side.getAxis().isHorizontal() && adjacentState.is(this)
                && state.getValue(HANGING).equals(adjacentState.getValue(HANGING));
    }

    @Override
    protected VoxelShape getOcclusionShape(BlockState state, BlockGetter level, BlockPos pos) {
        // 只由同种方块主动隐藏接触面，旁边的完整方块不能遮掉负型的内壁。
        return Shapes.empty();
    }

    private static final ThreadLocal<Set<Level>> CLEARING = ThreadLocal.withInitial(() -> Collections.newSetFromMap(new IdentityHashMap<>()));

    /// 只由同包的门框拆除逻辑调用，同步清除，不注册 tick 或方块实体 ticker。
    void clearWithin(Level level, Collection<BlockPos> interior) {
        Set<Level> clearing = CLEARING.get();
        if (level.isClientSide || !clearing.add(level)) return;
        try {
            Set<BlockPos> positions = new LinkedHashSet<>();
            for (BlockPos pos : interior) {
                if (level.hasChunkAt(pos) && level.getBlockState(pos).is(this)) positions.add(pos.immutable());
            }
            // 先清空边界内的全部门面，再发邻居更新，避免中间状态触发重入清除。
            for (BlockPos pos : positions) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
            for (BlockPos pos : positions) {
                Blocks.AIR.defaultBlockState().updateNeighbourShapes(level, pos, Block.UPDATE_ALL);
                level.updateNeighborsAt(pos, this);
            }
        } finally {
            clearing.remove(level);
            if (clearing.isEmpty()) CLEARING.remove();
        }
    }

}
