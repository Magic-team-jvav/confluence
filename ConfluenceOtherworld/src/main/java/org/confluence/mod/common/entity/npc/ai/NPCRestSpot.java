package org.confluence.mod.common.entity.npc.ai;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.pathfinder.Path;
import org.confluence.lib.util.LibUtils;
import org.confluence.mod.common.entity.npc.BaseNPC;
import org.confluence.mod.common.init.ModTags;
import org.confluence.terra_furniture.common.block.func.be.BaseSittableBE;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.function.Predicate;

/// 负责找可达的家具和占用该家具。停留多久由使用家具的目标决定。
record NPCRestSpot(BlockPos furniture, BlockPos standing, @Nullable Path path, Kind kind) {
    static @Nullable NPCRestSpot find(BaseNPC npc, BlockPos min, BlockPos max, Kind kind, Predicate<BlockPos> allowed) {
        Level level = npc.level();
        List<BlockPos> candidates = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
            if (LibUtils.hasChunkAt(level, pos) && available(level, pos, kind) && allowed.test(pos)) {
                candidates.add(pos.immutable());
            }
        }
        BlockPos origin = npc.blockPosition();
        candidates.sort(Comparator.comparingDouble(origin::distSqr));
        for (BlockPos pos : candidates) {
            Set<BlockPos> stands = new HashSet<>(4);
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                BlockPos next = pos.relative(direction);
                if (LibUtils.hasChunkAt(level, next) && allowed.test(next)) stands.add(next);
            }
            if (stands.contains(origin)) return new NPCRestSpot(pos, origin, null, kind);
            if (stands.isEmpty()) continue;
            Path path = npc.getNavigation().createPath(stands, 0);
            if (path != null && path.canReach())
                return new NPCRestSpot(pos, path.getTarget(), path, kind);
        }
        return null;
    }

    void approach(BaseNPC npc) {
        if (path != null) npc.getNavigation().moveTo(path, 0.9);
    }

    boolean enter(BaseNPC npc) {
        Level level = npc.level();
        if (!npc.blockPosition().equals(standing) || !LibUtils.hasChunkAt(level, furniture)
                || !available(level, furniture, kind)) return false;
        if (kind == Kind.BED) {
            npc.startSleeping(furniture);
            return npc.getSleepingPos().filter(furniture::equals).isPresent();
        }
        if (!(level.getBlockEntity(furniture) instanceof BaseSittableBE<?> seat) || !seat.trySit(npc))
            return false;
        level.getBlockState(furniture).getOptionalValue(BlockStateProperties.HORIZONTAL_FACING).ifPresent(direction -> {
            float yaw = direction.toYRot();
            npc.setYRot(yaw);
            npc.setYBodyRot(yaw);
            npc.setYHeadRot(yaw);
        });
        return true;
    }

    private static boolean available(Level level, BlockPos pos, Kind kind) {
        var state = level.getBlockState(pos);
        return switch (kind) {
            case BED ->
                    state.getBlock() instanceof BedBlock && state.getValue(BedBlock.PART) == BedPart.HEAD
                            && !state.getValue(BedBlock.OCCUPIED);
            case CHAIR -> state.is(ModTags.Blocks.NPC_HOUSE_CHAIR)
                    && level.getBlockEntity(pos) instanceof BaseSittableBE<?> seat && seat.getPassenger() == null;
        };
    }

    enum Kind {BED, CHAIR}
}
