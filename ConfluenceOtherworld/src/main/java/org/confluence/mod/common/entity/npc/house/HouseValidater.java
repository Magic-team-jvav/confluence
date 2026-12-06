package org.confluence.mod.common.entity.npc.house;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.confluence.mod.common.init.ModTags;
import org.jetbrains.annotations.Nullable;
import org.mesdag.portlib.wrapper.common.PortTranslatableEnum;

import java.util.*;
import java.util.function.Consumer;

/// 3D BFS 房屋检测器。
/// 从候选起点扩散，遇空气/房屋构成方块继续，遇墙停止。
public final class HouseValidater {
    private static final Direction[] DIRECTIONS = Direction.values();
    private static final int MAX_RADIUS = 15;
    private static final int MIN_VOLUME = 16;
    private static final int MAX_VOLUME = 1500;
    private static final int MIN_LIGHT = 10;

    public enum ResultType implements PortTranslatableEnum {
        FOUND,
        TOO_SMALL,
        TOO_LARGE,
        NO_LIGHT,
        NO_CHAIR,
        NO_TABLE;

        @Override
        public Component getTranslatedName() {
            return Component.translatable("house_validator.result_type." + name().toLowerCase(Locale.ROOT));
        }
    }

    public record Fixtures(@Nullable BlockPos light, @Nullable BlockPos table,
                           @Nullable BlockPos chair, @Nullable BlockPos door) {}

    public record Result(ResultType type, @Nullable BlockPos min, @Nullable BlockPos max,
                         @Nullable Fixtures fixtures) {
        public static Result error(ResultType type) {
            return new Result(type, null, null, null);
        }

        public boolean isValid() {
            return type == ResultType.FOUND && hasBounds();
        }

        public boolean hasBounds() {
            return min != null && max != null;
        }

        public Component message() {
            return type.getTranslatedName();
        }

        public House make(UUID uuid) {
            if (isValid()) {
                return new House(Optional.of(uuid), min, max);
            }
            return House.EMPTY;
        }

        public Iterable<BlockPos> list() {
            if (isValid()) {
                return BlockPos.betweenClosed(min, max);
            }
            return List.of();
        }
    }

    /// 从 start 位置 BFS flood fill，检测是否是合法 NPC 房屋。
    public static Result scan(Level level, BlockPos start) {
        return scan(level, start, null);
    }

    public static Result scan(Level level, BlockPos start, @Nullable Consumer<Set<BlockPos>> onEnclosed) {
        Set<BlockPos> visited = new HashSet<>();
        Queue<BlockPos> queue = new ArrayDeque<>();
        queue.add(start);
        visited.add(start);

        BlockState startState = level.getBlockState(start);
        BlockPos light = level.getLightEmission(start) >= MIN_LIGHT ? start : null;
        BlockPos chair = startState.is(ModTags.Blocks.NPC_HOUSE_CHAIR) ? start : null;
        BlockPos table = startState.is(ModTags.Blocks.NPC_HOUSE_TABLE) ? start : null;

        BlockPos door = startState.is(BlockTags.DOORS) ? start : null;

        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;

        while (!queue.isEmpty()) {
            BlockPos pos = queue.poll();

            // 更新边界
            minX = Math.min(minX, pos.getX());
            maxX = Math.max(maxX, pos.getX());
            minY = Math.min(minY, pos.getY());
            maxY = Math.max(maxY, pos.getY());
            minZ = Math.min(minZ, pos.getZ());
            maxZ = Math.max(maxZ, pos.getZ());

            for (Direction direction : DIRECTIONS) {
                BlockPos neighbor = pos.relative(direction);
                if (visited.contains(neighbor)) continue;
                int dx = Math.abs(neighbor.getX() - start.getX());
                int dy = Math.abs(neighbor.getY() - start.getY());
                int dz = Math.abs(neighbor.getZ() - start.getZ());

                BlockState nbState = level.getBlockState(neighbor);
                /// 桌椅和墙面光源通常是房间边界的一部分，不应加入可行走空间的洪泛集合，
                /// 但必须在检查边界时计入设施。旧实现只检查已经入队的空气节点，导致普通
                /// 楼梯椅、工作台和火把永远无法被发现，合法房屋因此必然失败。
                if (light == null && level.getLightEmission(neighbor) >= MIN_LIGHT)
                    light = neighbor;
                if (chair == null && nbState.is(ModTags.Blocks.NPC_HOUSE_CHAIR)) chair = neighbor;
                if (table == null && nbState.is(ModTags.Blocks.NPC_HOUSE_TABLE)) table = neighbor;
                if (door == null && nbState.is(BlockTags.DOORS)) door = neighbor;
                if (nbState.isAir() || nbState.is(ModTags.Blocks.NPC_HOUSE_CONSTITUTE) && !nbState.isCollisionShapeFullBlock(level, neighbor)) {
                    if (dx > MAX_RADIUS || dy > MAX_RADIUS || dz > MAX_RADIUS)
                        return Result.error(ResultType.TOO_LARGE);
                    visited.add(neighbor);
                    if (visited.size() > MAX_VOLUME) return Result.error(ResultType.TOO_LARGE);
                    queue.add(neighbor);
                }
            }
        }

        if (onEnclosed != null) onEnclosed.accept(visited);
        int volume = visited.size();
        int xSpan = maxX - minX;
        int zSpan = maxZ - minZ;

        boolean adequateSpace = volume >= MIN_VOLUME && xSpan >= 3 && zSpan >= 3;
        ResultType type = ResultType.FOUND;
        if (!adequateSpace) type = ResultType.TOO_SMALL;
        else if (light == null) type = ResultType.NO_LIGHT;
        else if (chair == null) type = ResultType.NO_CHAIR;
        else if (table == null) type = ResultType.NO_TABLE;

        // 封闭空间即使暂时不能入住，也有可供选房镜头使用的边界。
        return new Result(type,
                new BlockPos(minX, minY, minZ),
                new BlockPos(maxX, maxY, maxZ),
                new Fixtures(light, table, chair, door));
    }

}
