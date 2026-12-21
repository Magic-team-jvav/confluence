package org.confluence.mod.common.entity.monster;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.confluence.mod.common.entity.ai.bt.leaf.CasterCycleAction;
import org.confluence.mod.common.entity.projectile.LibrarianBook;
import org.confluence.mod.common.init.entity.ModEntities;
import org.jetbrains.annotations.Nullable;

public final class LibrarianSkeleton extends BaseCasterMonster {
    private static final CasterCycleAction.Timing TIMING = new CasterCycleAction.Timing(50, 217, 26, 33, 8, 50);

    public LibrarianSkeleton(EntityType<? extends LibrarianSkeleton> type, Level level) {
        super(type, level);
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, @Nullable SpawnGroupData group, @Nullable CompoundTag tag) {
        SpawnGroupData data = super.finalizeSpawn(level, difficulty, reason, group, tag);
        if (reason == MobSpawnType.NATURAL) {
            BlockPos space = findBookSpace(level, blockPosition(), true);
            if (space != null) setPos(Vec3.atBottomCenterOf(space));
        }
        return data;
    }

    @Override
    public @Nullable BlockPos preferredTeleportPosition(LivingEntity target) {
        return level() instanceof ServerLevelAccessor server ? findBookSpace(server, target.blockPosition(), false) : null;
    }

    /// 自然生成需远离玩家，战斗传送则优先选取目标附近书架前的落脚点。
    public static @Nullable BlockPos findBookSpace(ServerLevelAccessor level, BlockPos origin, boolean spawning) {
        BlockPos nearest = null;
        double distance = Double.MAX_VALUE;
        for (BlockPos book : BlockPos.betweenClosed(origin.offset(-8, -3, -8), origin.offset(8, 4, 8))) {
            if (!isBook(level, book)) continue;
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockPos feet = book.relative(side);
                if (level.getBlockState(feet.below()).isAir()) feet = feet.below();
                double squared = feet.distSqr(origin);
                if (squared >= distance || !spawning && squared < 16) continue;
                if (!level.getBlockState(feet.below()).isFaceSturdy(level, feet.below(), Direction.UP))
                    continue;
                if (!level.isEmptyBlock(feet) || !level.isEmptyBlock(feet.above())) continue;
                if (spawning && level.getLevel().getNearestPlayer(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, 24, false) != null)
                    continue;
                nearest = feet.immutable();
                distance = squared;
            }
        }
        return nearest;
    }

    /// 只取书架位置，投书不消耗地牢方块。
    public Vec3 bookOrigin() {
        BlockPos origin = blockPosition();
        BlockPos selected = null;
        int count = 0;
        for (BlockPos book : BlockPos.betweenClosed(origin.offset(-5, -2, -5), origin.offset(5, 5, 5))) {
            if (isBook(level(), book) && random.nextInt(++count) == 0) selected = book.immutable();
        }
        return selected == null ? getEyePosition() : Vec3.atCenterOf(selected);
    }

    @Override
    protected EntityType<LibrarianBook> projectileType() {
        return ModEntities.LIBRARIAN_BOOK.get();
    }

    @Override
    protected CasterCycleAction.Timing casterTiming() {
        return TIMING;
    }

    private static boolean isBook(LevelReader level, BlockPos pos) {
        var state = level.getBlockState(pos);
        return state.is(Blocks.BOOKSHELF) || state.is(Blocks.CHISELED_BOOKSHELF);
    }
}
