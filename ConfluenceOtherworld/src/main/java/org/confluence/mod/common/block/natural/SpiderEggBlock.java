package org.confluence.mod.common.block.natural;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.confluence.mod.common.init.entity.MonsterEntities;
import org.confluence.mod.util.ModUtils;

/// 蜘蛛卵：与蚁狮卵同源的孵化方块，被攻击、破坏、箭矢命中或炸毁时孵出蜘蛛。
///
/// 困难模式前从爬墙蜘蛛、蜘蛛、洞穴蜘蛛里抽；困难模式后黑隐士进入抽取池，爬墙蜘蛛不再出现。
public class SpiderEggBlock extends Block {
    /// 碰撞箱：14×14 宽、16 高，四周各内缩 1 像素。
    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 16, 15);

    public SpiderEggBlock(Properties properties) {
        super(properties);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public void attack(BlockState state, Level level, BlockPos pos, Player player) {
        hatch(level, pos);
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        hatch(level, pos);
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public void onProjectileHit(Level level, BlockState state, BlockHitResult hit, Projectile projectile) {
        hatch(level, hit.getBlockPos());
    }

    @Override
    public void wasExploded(Level level, BlockPos pos, Explosion explosion) {
        spawnSpiders(level, pos);
    }

    private void hatch(Level level, BlockPos pos) {
        if (!level.isClientSide && level.getBlockState(pos).is(this) && level.removeBlock(pos, false)) {
            spawnSpiders(level, pos);
        }
    }

    private void spawnSpiders(Level level, BlockPos pos) {
        if (!(level instanceof ServerLevel server)) return;
        int count = 1 + level.random.nextInt(3);
        for (int i = 0; i < count; i++) {
            Mob spider = pickSpider(level.random, ModUtils.isHardmode()).create(level);
            if (spider == null) continue;
            spider.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, level.random.nextFloat() * 360, 0);
            spider.finalizeSpawn(server, server.getCurrentDifficultyAt(pos), MobSpawnType.TRIGGERED, null);
            if (server.addFreshEntity(spider)) {
                spider.setDeltaMovement((level.random.nextDouble() - 0.5) * 0.3, 0.3, (level.random.nextDouble() - 0.5) * 0.3);
            }
        }
    }

    private static EntityType<? extends Mob> pickSpider(RandomSource random, boolean hardmode) {
        return switch (random.nextInt(3)) {
            case 0 -> hardmode ? MonsterEntities.BLACK_RECLUSE.get() : MonsterEntities.WALL_CREEPER.get();
            case 1 -> EntityType.CAVE_SPIDER;
            default -> EntityType.SPIDER;
        };
    }
}
