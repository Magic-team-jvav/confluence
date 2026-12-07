package org.confluence.mod.common.block.functional;

import net.minecraft.core.BlockPos;
import java.util.*;
import java.util.function.Predicate;

/// 仅限水平框架，内宽、内长均为 2～8 格，四角不可省略。
public record TemplePortalFrame(BlockPos origin, int innerWidth, int innerDepth) {
    public static final int MIN_INTERIOR = 2;
    public static final int MAX_INTERIOR = 8;

    public BlockPos position(int x, int z) {
        return origin.offset(x, 0, z);
    }

    public List<BlockPos> interiorPositions() {
        List<BlockPos> positions = new ArrayList<>(innerWidth * innerDepth);
        for (int x = 1; x <= innerWidth; x++) {
            for (int z = 1; z <= innerDepth; z++) positions.add(position(x, z));
        }
        return positions;
    }

    public TemplePortalFrame atY(int y) {
        return new TemplePortalFrame(new BlockPos(origin.getX(), y, origin.getZ()), innerWidth, innerDepth);
    }

    public List<BlockPos> rimWithoutCorners() {
        List<BlockPos> positions = new ArrayList<>(2 * (innerWidth + innerDepth));
        for (int x = 1; x <= innerWidth; x++) {
            positions.add(position(x, 0));
            positions.add(position(x, innerDepth + 1));
        }
        for (int z = 1; z <= innerDepth; z++) {
            positions.add(position(0, z));
            positions.add(position(innerWidth + 1, z));
        }
        return positions;
    }

    public double centerX() { return origin.getX() + (innerWidth + 2) / 2.0; }

    public double centerZ() { return origin.getZ() + (innerDepth + 2) / 2.0; }

    public static Optional<TemplePortalFrame> find(BlockPos clicked, Predicate<BlockPos> frameBlock, Predicate<BlockPos> interior) {
        var frames = findMatches(clicked, frameBlock, interior, 1);
        return frames.isEmpty() ? Optional.empty() : Optional.of(frames.getFirst());
    }

    /// 拆框只识别边界，内部允许缺口或其他方块；一次返回全部共用该门框格的边界。
    public static List<TemplePortalFrame> findBoundaries(BlockPos removed, Predicate<BlockPos> frameBlock) {
        return findMatches(removed, frameBlock, pos -> true, Integer.MAX_VALUE).stream()
                .filter(frame -> removed.getX() == frame.origin.getX() || removed.getX() == frame.origin.getX() + frame.innerWidth + 1
                        || removed.getZ() == frame.origin.getZ() || removed.getZ() == frame.origin.getZ() + frame.innerDepth + 1)
                .toList();
    }

    private static List<TemplePortalFrame> findMatches(BlockPos clicked, Predicate<BlockPos> frameBlock, Predicate<BlockPos> interior, int limit) {
        List<TemplePortalFrame> frames = new ArrayList<>();
        // 一次查找只读取每个位置一次，不随候选矩形数量反复查询世界。
        Map<Long, Boolean> frameCache = new HashMap<>(), interiorCache = new HashMap<>();
        Predicate<BlockPos> cachedFrame = p -> frameCache.computeIfAbsent(p.asLong(), key -> frameBlock.test(p));
        Predicate<BlockPos> cachedInterior = p -> interiorCache.computeIfAbsent(p.asLong(), key -> interior.test(p));
        for (int x = 0; x <= MAX_INTERIOR + 1; x++) {
            for (int z = 0; z <= MAX_INTERIOR + 1; z++) {
                BlockPos origin = clicked.offset(-x, 0, -z);
                if (!cachedFrame.test(origin)) continue;
                for (int width = Math.max(MIN_INTERIOR, x - 1); width <= MAX_INTERIOR; width++) {
                    if (!cachedFrame.test(origin.offset(width + 1, 0, 0))) continue;
                    for (int depth = Math.max(MIN_INTERIOR, z - 1); depth <= MAX_INTERIOR; depth++) {
                        TemplePortalFrame frame = new TemplePortalFrame(origin, width, depth);
                        if (frame.matches(cachedFrame, cachedInterior)) {
                            frames.add(frame);
                            if (frames.size() >= limit) return frames;
                        }
                    }
                }
            }
        }
        return frames;
    }

    public boolean matches(Predicate<BlockPos> frameBlock, Predicate<BlockPos> interior) {
        for (int x = 0; x <= innerWidth + 1; x++) {
            if (!frameBlock.test(position(x, 0)) || !frameBlock.test(position(x, innerDepth + 1))) return false;
        }
        for (int z = 1; z <= innerDepth; z++) {
            if (!frameBlock.test(position(0, z)) || !frameBlock.test(position(innerWidth + 1, z))) return false;
            for (int x = 1; x <= innerWidth; x++) {
                if (!interior.test(position(x, z))) return false;
            }
        }
        return true;
    }
}
