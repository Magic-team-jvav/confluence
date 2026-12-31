package org.confluence.mod.common.command;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import org.confluence.lib.common.worldgen.biome.BlockCounters;
import org.confluence.lib.common.worldgen.biome.BlockCounts;
import org.confluence.lib.mixed.ILevelChunkSection;
import org.confluence.lib.util.LibUtils;
import org.confluence.mod.common.init.ModDynamicBiomes;

import java.util.Arrays;
import java.util.List;

/// 调试采样专用。每个非空区段按计数器缓存 4×4×4 单元的三维前缀和，区段替换或计数变化后重建。
final class EnvironmentWindows {
    private final Long2ObjectMap<Section> cache = new Long2ObjectOpenHashMap<>();
    private final List<Section> nearby = new ObjectArrayList<>();
    private final int[] sums = new int[BlockCounters.size()];
    private int progress;
    private boolean loaded;

    void clear() {
        cache.clear();
        nearby.clear();
        this.progress = 0;
    }

    void trim(BlockPos origin, EnvironmentDebug.Grid grid) {
        this.progress = 0;
        nearby.clear();
        int x = origin.getX() >> 4;
        int y = origin.getY() >> 4;
        int z = origin.getZ() >> 4;
        int h = grid.width() / 4;
        int v = grid.height() / 4;
        cache.values().removeIf(section ->
                section.x < x - h / 2 || section.x >= x + h + h / 2
                        || section.y < y - v / 2 || section.y >= y + v + v / 2
                        || section.z < z - h / 2 || section.z >= z + h + h / 2
        );
    }

    boolean loaded() {
        return loaded;
    }

    /// 同一区段内 64 个采样点共享邻域。超过本刻预算时保留进度，下一刻接着收集。
    boolean prepare(ServerLevel level, BlockPos pos, EnvironmentDebug.Grid grid, boolean blocks, long deadline) {
        if (progress == 0) {
            nearby.clear();
            this.loaded = !level.isOutsideBuildHeight(pos) && LibUtils.getChunkIfLoaded(level, pos) != null;
            if (!loaded || !blocks || !BlockCounters.isEnabled()) {
                return true;
            }
        }
        int w = grid.width() / 4 - 2;
        int h = grid.height() / 4 - 2;
        while (progress < w * w * h) {
            int column = progress / h;
            int x = (pos.getX() >> 4) + column % w - w / 2;
            int z = (pos.getZ() >> 4) + column / w - w / 2;
            ChunkAccess chunk = LibUtils.getChunkIfLoaded(level, x, z);
            if (chunk == null) {
                this.progress = (column + 1) * h;
            } else {
                do {
                    int y = (pos.getY() >> 4) + progress % h - h / 2;
                    if (!level.isOutsideBuildHeight(y << 4)) {
                        collect(chunk, x, y, z);
                    }
                    this.progress++;
                    if (System.nanoTime() >= deadline) return false;
                } while (progress % h != 0);
            }
            if (System.nanoTime() >= deadline) return false;
        }
        this.progress = 0;
        return true;
    }

    ModDynamicBiomes.Sample query(ServerLevel level, BlockPos pos) {
        return new Sample(level, pos);
    }

    private void collect(ChunkAccess chunk, int x, int y, int z) {
        LevelChunkSection section = chunk.getSection(chunk.getSectionIndexFromSectionY(y));
        BlockCounts counts = ILevelChunkSection.of(section).confluence$getBlockCounts();
        long key = SectionPos.asLong(x, y, z);
        Section cached = cache.get(key);
        if (
                cached == null || cached.source != counts
                        || cached.revision != counts.revision()
        ) {
            cached = new Section(x, y, z, counts, section);
            cache.put(key, cached);
        }
        if (!cached.tables.isEmpty()) nearby.add(cached);
    }

    private final class Sample extends ModDynamicBiomes.Sample {
        private int lastHorizontal = -1;
        private int lastVertical = -1;

        private Sample(ServerLevel level, BlockPos pos) {
            super(level, pos, null);
        }

        /// 仅在一次同步判定内读取当前窗口，切换尺寸后复用暂存数组。
        @Override
        public int[] counts(int horizontal, int vertical) {
            if (horizontal == lastHorizontal && vertical == lastVertical) {
                return sums;
            }
            this.lastHorizontal = horizontal;
            this.lastVertical = vertical;
            Arrays.fill(sums, 0);
            int x = pos().getX() >> 2;
            int y = pos().getY() >> 2;
            int z = pos().getZ() >> 2;
            for (Section section : nearby) {
                section.add(sums, x - section.x * 4, y - section.y * 4, z - section.z * 4, horizontal / 4, vertical / 4);
            }
            return sums;
        }
    }

    private static final class Section {
        private final List<Table> tables = new ObjectArrayList<>();
        private final int x;
        private final int y;
        private final int z;
        private final BlockCounts source;
        private final long revision;

        private Section(int x, int y, int z, BlockCounts counts, LevelChunkSection section) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.source = counts;
            this.revision = counts.revision();
            if (!BlockCounters.hasSpatialCounts(counts)) return;
            counts.prepareCells(section);
            for (int i = 0; i < counts.size(); i++) {
                if (counts.get(i) > 0 && BlockCounters.isSpatial(i)) {
                    tables.add(new Table(i, counts));
                }
            }
        }

        private void add(int[] sums, int x, int y, int z, int h, int v) {
            int x0 = Math.max(0, x - h);
            int y0 = Math.max(0, y - v);
            int z0 = Math.max(0, z - h);
            int x1 = Math.min(4, x + h + 1);
            int y1 = Math.min(4, y + v + 1);
            int z1 = Math.min(4, z + h + 1);
            if (x1 <= x0 || y1 <= y0 || z1 <= z0) return;
            for (Table table : tables) {
                sums[table.counter] += table.sum(x0, y0, z0, x1, y1, z1);
            }
        }
    }

    /// 最多 4096 个方块。第 0 行、列和层为零，区间采用左闭右开。
    private record Table(int counter, short[] data) {
        private Table(int counter, BlockCounts counts) {
            this(counter, new short[125]);
            for (int y = 1; y <= 4; y++) {
                for (int z = 1; z <= 4; z++) {
                    for (int x = 1; x <= 4; x++) {
                        int i = x + 5 * z + 25 * y;
                        data[i] = (short) (counts.cell(counter, x - 1, y - 1, z - 1)
                                + data[i - 1] + data[i - 5] + data[i - 25]
                                - data[i - 6] - data[i - 26] - data[i - 30] + data[i - 31]);
                    }
                }
            }
        }

        private int sum(int x0, int y0, int z0, int x1, int y1, int z1) {
            return area(x0, x1, z0, z1, y1) - area(x0, x1, z0, z1, y0);
        }

        private int area(int x0, int x1, int z0, int z1, int y) {
            int end = y * 25 + z1 * 5;
            int start = y * 25 + z0 * 5;
            return data[end + x1] - data[end + x0] - data[start + x1] + data[start + x0];
        }
    }
}
