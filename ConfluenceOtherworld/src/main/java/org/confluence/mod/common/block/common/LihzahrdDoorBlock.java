package org.confluence.mod.common.block.common;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.confluence.lib.common.block.StateProperties;
import org.confluence.mod.common.init.block.DecorativeBlocks;
import org.confluence.mod.common.init.item.ToolItems;
import org.jetbrains.annotations.Nullable;
import net.neoforged.neoforge.common.util.FakePlayer;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReferenceArray;

/** 5×5×2 神庙门。锚点是俯视左上角下层，只有上层中央创建方块实体。 */
public class LihzahrdDoorBlock extends HorizontalDirectionalBlock implements EntityBlock, LiquidBlockContainer {
    public static final MapCodec<LihzahrdDoorBlock> CODEC = simpleCodec(LihzahrdDoorBlock::new);
    public static final int SIZE = 5;
    public static final int HEIGHT = 2;
    public static final int OPENING_TICKS = 76;
    public static final int LOWERING_TICKS = 20;
    public static final int SLIDING_START_TICKS = 34;
    public static final String OPENING_ANIMATION = "animation.untitled.animation_1";
    public static final IntegerProperty PART_X = IntegerProperty.create("part_x", 0, SIZE - 1);
    public static final IntegerProperty PART_Y = IntegerProperty.create("part_y", 0, HEIGHT - 1);
    public static final IntegerProperty PART_Z = IntegerProperty.create("part_z", 0, SIZE - 1);
    public static final BooleanProperty UNLOCKED = StateProperties.UNLOCKED;
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
    public static final BooleanProperty MOVING = BooleanProperty.create("moving");
    private static final double UPPER_HEIGHT = 9.0 / 16.0;
    private static final double BORDER = 3.0 / 16.0;
    private static final ThreadLocal<Set<Level>> DISMANTLING = ThreadLocal.withInitial(() -> Collections.newSetFromMap(new IdentityHashMap<>()));
    private static final int SHAPE_PARTS = 4 * HEIGHT * SIZE * SIZE;
    private static final AtomicReferenceArray<VoxelShape> COLLISION_SHAPES = new AtomicReferenceArray<>((OPENING_TICKS + 1) * SHAPE_PARTS);

    public LihzahrdDoorBlock(Properties properties) {
        // 碰撞依赖核心的开门时间，不能缓存为固定的方块状态形状。
        super(properties.dynamicShape().strength(-1.0F, 3600000.0F).pushReaction(PushReaction.BLOCK));
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH)
                .setValue(PART_X, 2).setValue(PART_Y, 1).setValue(PART_Z, 2)
                .setValue(UNLOCKED, false).setValue(OPEN, false).setValue(MOVING, false));
    }

    @Override
    protected MapCodec<LihzahrdDoorBlock> codec() { return CODEC; }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART_X, PART_Y, PART_Z, UNLOCKED, OPEN, MOVING);
    }

    public static boolean isCore(BlockState state) {
        return state.getValue(PART_X) == 2 && state.getValue(PART_Y) == 1 && state.getValue(PART_Z) == 2;
    }

    /** 朝北时从西北角向东、向南延伸，另三向随朝向旋转。 */
    public static BlockPos partPos(BlockPos anchor, Direction facing, int x, int y, int z) {
        return anchor.relative(facing.getClockWise(), x).above(y).relative(facing.getOpposite(), z);
    }

    public static BlockPos anchorPos(BlockPos pos, BlockState state) {
        return partPos(pos, state.getValue(FACING), -state.getValue(PART_X), -state.getValue(PART_Y), -state.getValue(PART_Z));
    }

    public static BlockPos corePos(BlockPos pos, BlockState state) {
        return partPos(anchorPos(pos, state), state.getValue(FACING), 2, 1, 2);
    }

    public static AABB placementBounds(BlockPos anchor, Direction facing) {
        BlockPos end = partPos(anchor, facing, SIZE - 1, HEIGHT - 1, SIZE - 1);
        return new AABB(Math.min(anchor.getX(), end.getX()), anchor.getY(), Math.min(anchor.getZ(), end.getZ()),
                Math.max(anchor.getX(), end.getX()) + 1, end.getY() + 1, Math.max(anchor.getZ(), end.getZ()) + 1);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos anchor = context.getClickedPos();
        Direction facing = context.getHorizontalDirection();
        for (int x = 0; x < SIZE; x++) for (int y = 0; y < HEIGHT; y++) for (int z = 0; z < SIZE; z++) {
            BlockPos target = partPos(anchor, facing, x, y, z);
            if (level.isOutsideBuildHeight(target) || !level.getWorldBorder().isWithinBounds(target)
                    || !level.hasChunkAt(target) || !level.getBlockState(target).canBeReplaced(context)
                    || (context.getPlayer() != null && !context.getPlayer().mayUseItemAt(target, context.getClickedFace(), context.getItemInHand()))) return null;
        }
        return defaultBlockState().setValue(FACING, facing).setValue(PART_X, 0).setValue(PART_Y, 0).setValue(PART_Z, 0);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (level.isClientSide) return;
        for (int x = 0; x < SIZE; x++) for (int y = 0; y < HEIGHT; y++) for (int z = 0; z < SIZE; z++) {
            if (x == 0 && y == 0 && z == 0) continue;
            level.setBlock(partPos(pos, state.getValue(FACING), x, y, z),
                    state.setValue(PART_X, x).setValue(PART_Y, y).setValue(PART_Z, z), UPDATE_ALL);
        }
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return isCore(state) ? new BEntity(pos, state) : null; }

    @Override
    protected RenderShape getRenderShape(BlockState state) { return isCore(state) ? RenderShape.ENTITYBLOCK_ANIMATED : RenderShape.INVISIBLE; }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return outlineShape(state);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (!state.getValue(UNLOCKED) || (!state.getValue(MOVING) && !state.getValue(OPEN))) return outlineShape(state);
        if (!state.getValue(MOVING)) return collisionShape(state, OPENING_TICKS);
        BlockPos corePos = corePos(pos, state);
        if (level.getBlockEntity(corePos) instanceof BEntity core && core.getBlockState().is(this)
                && core.getBlockState().getValue(FACING) == state.getValue(FACING)) {
            return collisionShape(state, core.openingElapsed());
        }
        // 核心尚未同步时保持关闭，避免客户端短暂穿透。
        return state.getValue(OPEN) ? collisionShape(state, OPENING_TICKS) : outlineShape(state);
    }

    /** 选取形状永远不随门的开关或动画进度变化。 */
    static VoxelShape outlineShape(BlockState state) {
        return collisionShape(state, 0);
    }

    private static VoxelShape upperShape(BlockState state, double height) {
        if (height <= 0) return Shapes.empty();
        int x = state.getValue(PART_X), z = state.getValue(PART_Z);
        return localBox(state, x == 0 ? BORDER : 0, 0, z == 0 ? BORDER : 0,
                x == SIZE - 1 ? 1 - BORDER : 1, height, z == SIZE - 1 ? 1 - BORDER : 1);
    }

    /** 前一秒降低上层，1.7 秒后沿局部 X 轴从中央向两侧让出下层通道；关闭沿同一时间轴倒放。 */
    static VoxelShape collisionShape(BlockState state, double elapsedTicks) {
        double elapsed = Math.clamp(elapsedTicks, 0, OPENING_TICKS);
        int partY = state.getValue(PART_Y);
        // 整方块/空形状本就有原版单例，不必为最常见的静态情况计算缓存索引。
        if (partY == 0 && elapsed <= SLIDING_START_TICKS) return Shapes.block();
        if (partY == 1 && elapsed >= LOWERING_TICKS) return Shapes.empty();
        int tick = (int) elapsed;
        if (elapsed != tick) return buildCollisionShape(state, elapsed);
        // 实际碰撞进度 openingElapsed() 为整数 tick。形状只取决于四方向、50 个成员位置
        // 和 0..76 刻进度，与门实例/世界/实体无关；同样几何可跨门共享且容量固定。
        // 大量实体站门上时只做一次数组读取，避免反复 Shapes.or/optimize 和临时几何分配。
        int part = ((state.getValue(FACING).get2DDataValue() * HEIGHT + partY) * SIZE
                + state.getValue(PART_X)) * SIZE + state.getValue(PART_Z);
        int index = tick * SHAPE_PARTS + part;
        VoxelShape cached = COLLISION_SHAPES.get(index);
        if (cached != null) return cached;
        VoxelShape shape = buildCollisionShape(state, elapsed);
        // 客户端/服务端可能并发查同一几何，只在首次构造时 CAS，命中路径不加锁。
        return COLLISION_SHAPES.compareAndSet(index, null, shape) ? shape : COLLISION_SHAPES.get(index);
    }

    private static VoxelShape buildCollisionShape(BlockState state, double elapsed) {
        if (state.getValue(PART_Y) == 1) {
            return upperShape(state, UPPER_HEIGHT * (1 - Math.min(elapsed / LOWERING_TICKS, 1)));
        }
        if (elapsed <= SLIDING_START_TICKS) return Shapes.block();
        int x = state.getValue(PART_X), z = state.getValue(PART_Z);
        VoxelShape frame = Shapes.empty();
        if (x == 0) frame = Shapes.or(frame, localBox(state, 0, 0, 0, BORDER, 1, 1));
        if (x == SIZE - 1) frame = Shapes.or(frame, localBox(state, 1 - BORDER, 0, 0, 1, 1, 1));
        if (z == 0) frame = Shapes.or(frame, localBox(state, 0, 0, 0, 1, 1, BORDER));
        if (z == SIZE - 1) frame = Shapes.or(frame, localBox(state, 0, 0, 1 - BORDER, 1, 1, 1));
        double halfGap = SIZE * 0.5 * (elapsed - SLIDING_START_TICKS) / (OPENING_TICKS - SLIDING_START_TICKS);
        double leftEnd = Math.clamp(SIZE * 0.5 - halfGap - x, 0, 1);
        double rightStart = Math.clamp(SIZE * 0.5 + halfGap - x, 0, 1);
        if (leftEnd > 0) frame = Shapes.or(frame, localBox(state, 0, 0, 0, leftEnd, 1, 1));
        if (rightStart < 1) frame = Shapes.or(frame, localBox(state, rightStart, 0, 0, 1, 1, 1));
        return frame.optimize();
    }

    /** 方块内的局部 X/Z 与 partPos 使用同一朝向，旋转不能改变边框厚度。 */
    private static VoxelShape localBox(BlockState state, double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
        return switch (state.getValue(FACING)) {
            case NORTH -> Shapes.box(minX, minY, minZ, maxX, maxY, maxZ);
            case EAST -> Shapes.box(1 - maxZ, minY, minX, 1 - minZ, maxY, maxX);
            case SOUTH -> Shapes.box(1 - maxX, minY, 1 - maxZ, 1 - minX, maxY, 1 - minZ);
            case WEST -> Shapes.box(minZ, minY, 1 - maxX, maxZ, maxY, 1 - minX);
            default -> throw new IllegalArgumentException("Temple door facing must be horizontal");
        };
    }

    @Override
    protected VoxelShape getOcclusionShape(BlockState state, BlockGetter level, BlockPos pos) { return Shapes.empty(); }

    // 开启后占位格的碰撞为空，但它们仍不是液体可替换的空间。
    @Override
    protected boolean canBeReplaced(BlockState state, Fluid fluid) { return false; }

    @Override
    public boolean canPlaceLiquid(@Nullable Player player, BlockGetter level, BlockPos pos, BlockState state, Fluid fluid) { return false; }

    @Override
    public boolean placeLiquid(LevelAccessor level, BlockPos pos, BlockState state, FluidState fluid) { return false; }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!isCore(state) || !stack.is(ToolItems.TEMPLE_KEY) || state.getValue(UNLOCKED)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof BEntity core) {
            core.startOpening();
            if (!player.hasInfiniteMaterials()) stack.shrink(1);
            level.playSound(null, pos, SoundEvents.CHAIN_BREAK, SoundSource.BLOCKS);
            level.gameEvent(player, GameEvent.BLOCK_OPEN, pos);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!state.getValue(UNLOCKED) || state.getValue(MOVING)) return InteractionResult.PASS;
        if (!level.isClientSide && level.getBlockEntity(corePos(pos, state)) instanceof BEntity core
                && core.getBlockState().is(this) && core.getBlockState().getValue(FACING) == state.getValue(FACING)
                && !core.getBlockState().getValue(MOVING)) {
            core.startTransition();
            level.playSound(null, pos, state.getValue(OPEN) ? SoundEvents.IRON_DOOR_CLOSE : SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS);
            level.gameEvent(player, state.getValue(OPEN) ? GameEvent.BLOCK_CLOSE : GameEvent.BLOCK_OPEN, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private boolean belongsTo(BlockState state, Direction facing, int x, int y, int z) {
        return state.is(this) && state.getValue(FACING) == facing && state.getValue(PART_X) == x
                && state.getValue(PART_Y) == y && state.getValue(PART_Z) == z;
    }

    private void updateAssembly(Level level, BlockPos pos, BlockState state, boolean open, boolean moving) {
        BlockPos anchor = anchorPos(pos, state);
        Direction facing = state.getValue(FACING);
        for (int x = 0; x < SIZE; x++) for (int y = 0; y < HEIGHT; y++) for (int z = 0; z < SIZE; z++) {
            BlockPos target = partPos(anchor, facing, x, y, z);
            BlockState current = level.getBlockState(target);
            if (belongsTo(current, facing, x, y, z)) level.setBlock(target,
                    current.setValue(UNLOCKED, true).setValue(OPEN, open).setValue(MOVING, moving), UPDATE_ALL);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!isCore(state) || !state.getValue(MOVING) || !(level.getBlockEntity(pos) instanceof BEntity core)) return;
        long remaining = OPENING_TICKS - core.transitionElapsed();
        if (remaining > 0) level.scheduleTick(pos, this, (int)remaining);
        else updateAssembly(level, pos, state, !state.getValue(OPEN), false);
    }

    @Override
    public boolean canEntityDestroy(BlockState state, BlockGetter level, BlockPos pos, Entity entity) {
        return false;
    }

    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        // 基础硬度 -1 阻止机器按硬度直接挖掘；真正玩家单独按神庙砖的硬度和镐力计算。
        if (player instanceof FakePlayer || !state.getValue(UNLOCKED) || !player.hasCorrectToolForDrops(state)) return 0;
        return player.getDigSpeed(state, pos) / 100.0F / 30.0F;
    }

    @Override
    public float getExplosionResistance(BlockState state, BlockGetter level, BlockPos pos, Explosion explosion) {
        return 3600000.0F;
    }

    @Override
    public boolean canDropFromExplosion(BlockState state, BlockGetter level, BlockPos pos, Explosion explosion) { return false; }

    @Override
    public void onBlockExploded(BlockState state, Level level, BlockPos pos, Explosion explosion) {}

    @Override
    public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player, boolean willHarvest, FluidState fluid) {
        if (player instanceof FakePlayer || (!player.hasInfiniteMaterials()
                && (!state.getValue(UNLOCKED) || !player.hasCorrectToolForDrops(state)))) return false;
        return super.onDestroyedByPlayer(state, level, pos, player, willHarvest, fluid);
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && !(player instanceof FakePlayer) && player.hasInfiniteMaterials()) dismantle(level, pos, state, false);
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock()) && !level.isClientSide) dismantle(level, pos, state, true);
        super.onRemove(state, level, pos, newState, isMoving);
    }

    private void dismantle(Level level, BlockPos pos, BlockState state, boolean dropCore) {
        Set<Level> active = DISMANTLING.get();
        if (!active.add(level)) return;
        try {
            BlockPos anchor = anchorPos(pos, state);
            Direction facing = state.getValue(FACING);
            // 外围被拆时由核心掉落一次，核心被拆时由原采掘流程掉落。
            BlockPos core = partPos(anchor, facing, 2, 1, 2);
            if (!core.equals(pos) && belongsTo(level.getBlockState(core), facing, 2, 1, 2)) level.destroyBlock(core, dropCore);
            for (int x = 0; x < SIZE; x++) for (int y = 0; y < HEIGHT; y++) for (int z = 0; z < SIZE; z++) {
                BlockPos target = partPos(anchor, facing, x, y, z);
                if (!target.equals(pos) && belongsTo(level.getBlockState(target), facing, x, y, z)) level.removeBlock(target, false);
            }
        } finally {
            active.remove(level);
            if (active.isEmpty()) DISMANTLING.remove();
        }
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) { return state.setValue(FACING, rotation.rotate(state.getValue(FACING))); }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        if (mirror == Mirror.NONE) return state;
        // 镜像反转局部横坐标；核心保持居中。
        BlockState mirrored = state.setValue(PART_X, SIZE - 1 - state.getValue(PART_X));
        return mirrored.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }

    public static class BEntity extends BlockEntity implements GeoBlockEntity {
        private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
        private long transitionStarted = -1;
        private boolean transitionFromOpen;

        public BEntity(BlockPos pos, BlockState state) { super(DecorativeBlocks.LIHZAHRD_DOOR_ENTITY.get(), pos, state); }

        public long openingElapsed() {
            return (long)openingAnimationTime(0);
        }

        double openingAnimationTime(float partialTick) {
            BlockState state = getBlockState();
            if (!state.getValue(MOVING) || transitionStarted < 0 || state.getValue(OPEN) != transitionFromOpen) {
                return state.getValue(OPEN) ? OPENING_TICKS : 0;
            }
            double elapsed = Math.clamp(transitionElapsed() + partialTick, 0, OPENING_TICKS);
            return transitionFromOpen ? OPENING_TICKS - elapsed : elapsed;
        }

        double transitionAnimationTime(float partialTick) {
            var state = getBlockState();
            if (!state.getValue(MOVING) || transitionStarted < 0 || state.getValue(OPEN) != transitionFromOpen) return 0;
            return Math.clamp(transitionElapsed() + partialTick, 0, OPENING_TICKS);
        }

        private long transitionElapsed() {
            return level == null || transitionStarted < 0 ? 0 : Math.max(0, level.getGameTime() - transitionStarted);
        }

        public void startOpening() {
            if (level == null || level.isClientSide || getBlockState().getValue(UNLOCKED)) return;
            startTransition();
        }

        private void startTransition() {
            if (level == null || level.isClientSide || getBlockState().getValue(MOVING)) return;
            transitionStarted = level.getGameTime();
            transitionFromOpen = getBlockState().getValue(OPEN);
            ((LihzahrdDoorBlock)getBlockState().getBlock()).updateAssembly(level, worldPosition, getBlockState(), transitionFromOpen, true);
            setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), UPDATE_CLIENTS);
            // 一次性动画完成回调，没有方块实体 ticker，也不轮询结构完整性。
            level.scheduleTick(worldPosition, getBlockState().getBlock(), OPENING_TICKS);
        }

        @Override
        public void onLoad() {
            super.onLoad();
            if (level != null && !level.isClientSide && getBlockState().getValue(MOVING)) {
                level.scheduleTick(worldPosition, getBlockState().getBlock(), (int)Math.max(1, OPENING_TICKS - transitionElapsed()));
            }
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            tag.putLong("transitionStarted", transitionStarted);
            tag.putBoolean("transitionFromOpen", transitionFromOpen);
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            transitionStarted = tag.contains("transitionStarted") ? tag.getLong("transitionStarted")
                    : tag.contains("openingStarted") ? tag.getLong("openingStarted") : -1;
            transitionFromOpen = tag.getBoolean("transitionFromOpen");
        }

        @Override
        public CompoundTag getUpdateTag(HolderLookup.Provider registries) { return saveWithoutMetadata(registries); }

        @Override
        public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }

        @Override
        public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
            controllers.add(new LihzahrdDoorAnimationController(this));
        }

        @Override
        public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
    }
}
