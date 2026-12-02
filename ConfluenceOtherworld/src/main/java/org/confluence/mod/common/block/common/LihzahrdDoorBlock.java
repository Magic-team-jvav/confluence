package org.confluence.mod.common.block.common;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import org.confluence.lib.common.block.StateProperties;
import org.confluence.mod.common.init.item.ToolItems;
import org.confluence.mod.util.AchievementUtils;
import org.jetbrains.annotations.Nullable;

/// 丛林蜥蜴门：上锁形态既不能打开也不能破坏，只有用神庙钥匙右键才能解锁。
public class LihzahrdDoorBlock extends DoorBlock {
    public static final BooleanProperty UNLOCKED = StateProperties.UNLOCKED;
    /// 上锁形态的爆炸抗性，与上锁箱一致。
    private static final float LOCKED_EXPLOSION_RESISTANCE = 18000.0F;

    public LihzahrdDoorBlock(Properties properties, BlockSetType type) {
        super(properties, type);
        registerDefaultState(defaultBlockState().setValue(UNLOCKED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(UNLOCKED));
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context);
        if (state == null) return null;
        if (context.getPlayer() == null || !context.getPlayer().isCreative()) {
            return state.setValue(UNLOCKED, true);
        }
        return state;
    }

    @Override
    public boolean canEntityDestroy(BlockState state, BlockGetter level, BlockPos pos, Entity entity) {
        return state.getValue(UNLOCKED) && super.canEntityDestroy(state, level, pos, entity);
    }

    @Override
    public float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        return state.getValue(UNLOCKED) ? super.getDestroyProgress(state, player, level, pos) : 0.0F;
    }

    @Override
    public float getExplosionResistance(BlockState state, BlockGetter level, BlockPos pos, Explosion explosion) {
        return state.getValue(UNLOCKED) ? super.getExplosionResistance(state, level, pos, explosion) : LOCKED_EXPLOSION_RESISTANCE;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
        ItemStack stack = player.getItemInHand(hand);

        // 手持钥匙解锁
        if (!state.getValue(UNLOCKED)) {
            if (stack.is(ToolItems.TEMPLE_KEY)) {
                if (!level.isClientSide) {
                    /// 上下两半通过 DoorBlock#updateShape 同步状态，解锁一半即可整扇解锁。
                    level.setBlock(pos, state.setValue(UNLOCKED, true), Block.UPDATE_IMMEDIATE | Block.UPDATE_CLIENTS);
                    if (level instanceof ServerLevel serverLevel) {
                        serverLevel.playSound(null, pos, SoundEvents.CHAIN_BREAK, SoundSource.BLOCKS);
                        serverLevel.sendParticles(
                                new BlockParticleOption(ParticleTypes.BLOCK, Blocks.CHAIN.defaultBlockState()),
                                pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 200, 0.0625, 0.0625, 0.0625, 0.15
                        );
                    }
                    if (!player.hasInfiniteMaterials()) {
                        stack.shrink(1);
                    }
                    // Forge 1.20.1 没有 1.21 的 any_block_use 触发器；只有真正消耗神庙钥匙
                    // 并完成解锁的服务端玩家才应获得“神庙丽影”，普通开关门不会重复授予。
                    if (player instanceof ServerPlayer serverPlayer) {
                        AchievementUtils.awardAchievement(serverPlayer, "temple_raider");
                    }
                }
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.PASS;
        }

        // 已解锁时开关门
        state = state.cycle(OPEN);
        level.setBlock(pos, state, Block.UPDATE_IMMEDIATE | Block.UPDATE_CLIENTS);
        playSound(player, level, pos, state.getValue(OPEN));
        level.gameEvent(player, isOpen(state) ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE, pos);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
