package org.confluence.mod.common.command;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntComparator;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import org.confluence.lib.common.worldgen.biome.BlockCounters;
import org.confluence.lib.common.worldgen.biome.BlockCounts;
import org.confluence.lib.common.worldgen.biome.MiniBiomeType;
import org.confluence.lib.mixed.ILevelChunkSection;
import org.confluence.lib.util.LibUtils;
import org.confluence.mod.common.init.ModDynamicBiomes;
import org.confluence.mod.network.s2c.EnvironmentDebugPacketS2C;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

/// 仅为开启调试的管理员采样。每格使用一个位集，允许同一位置同时属于多个环境。
public final class EnvironmentDebug {
    public static final int STEP = 4;
    public static final int MAX_CHANGES = 4096;
    public static final int UNKNOWN = -1;
    private static final Layer[] LAYERS = Layer.values();
    private static final int ALL = (1 << LAYERS.length) - 1;
    private static final int[] EMPTY = new int[0];
    private static final Map<ServerPlayer, EnvironmentDebug> SESSIONS = new Reference2ObjectOpenHashMap<>();

    private final Windows windows = new Windows();
    private final IntArrayList pending = new IntArrayList();
    private final IntArrayList changes = new IntArrayList();
    private final ServerLevel level;
    private Grid grid = Grid.of(0);
    private int[] cells = EMPTY;
    private BlockPos origin = BlockPos.ZERO;
    private int selected;
    private int sampled;
    private int cursor;
    private int nextScan;

    private EnvironmentDebug(ServerPlayer player) {
        this.level = player.serverLevel();
    }

    /// 注册在 /confluence debug 下，沿用父命令权限。show 和 hide 只影响执行者。
    public static LiteralArgumentBuilder<CommandSourceStack> command() {
        var root = Commands.literal("environment");
        root.executes(context -> toggle(context.getSource()));
        root.then(Commands.literal("clear").executes(context -> select(context.getSource(), ALL, false)));
        int mini = 0;
        for (Layer layer : LAYERS) {
            if (layer.mini) mini |= layer.bit();
        }
        for (boolean show : new boolean[]{true, false}) {
            var action = Commands.literal(show ? "show" : "hide");
            addTarget(action, "all", ALL, show);
            addTarget(action, "mini", mini, show);
            addTarget(action, "dynamic", ALL ^ mini, show);
            for (Layer layer : LAYERS) {
                addTarget(action, layer.type.id().toString(), layer.bit(), show);
            }
            root.then(action);
        }
        return root;
    }

    /// 服务端每刻分摊约 2 ms，单次判定在主线程完整执行。未加载的区域不参与边界构建。
    public static void tick() {
        if (SESSIONS.isEmpty()) return;
        long budget = 2_000_000L / SESSIONS.size();
        SESSIONS.entrySet().removeIf(entry -> {
            ServerPlayer player = entry.getKey();
            EnvironmentDebug debug = entry.getValue();
            if (player.isRemoved() || player.serverLevel() != debug.level) {
                return true;
            }
            if (!player.hasPermissions(Commands.LEVEL_GAMEMASTERS)) {
                debug.selected = 0;
                debug.send(player, true);
                return true;
            }
            if (debug.sampled != 0) {
                debug.scan(player, budget);
            }
            return false;
        });
    }

    /// 仅小群系和地牢没有直接对应的群系容器数据，由服务端判定。
    public static int sampled(int selected) {
        int mask = selected & Layer.DUNGEON.bit();
        for (Layer layer : LAYERS) {
            if (layer.mini) mask |= selected & layer.bit();
        }
        return mask;
    }

    public static void clear() {
        SESSIONS.clear();
    }

    private static void addTarget(LiteralArgumentBuilder<CommandSourceStack> action, String name, int mask, boolean show) {
        action.then(Commands.literal(name).executes(context -> select(context.getSource(), mask, show)));
    }

    private static int toggle(CommandSourceStack source) throws CommandSyntaxException {
        return select(source, ALL, !SESSIONS.containsKey(source.getPlayerOrException()));
    }

    private static int select(CommandSourceStack source, int mask, boolean show) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        EnvironmentDebug debug = SESSIONS.computeIfAbsent(player, EnvironmentDebug::new);
        debug.selected = show ? debug.selected | mask : debug.selected & ~mask;
        return debug.update(player);
    }

    private int update(ServerPlayer player) {
        if (selected == 0) {
            SESSIONS.remove(player);
            player.sendSystemMessage(Component.translatable("commands.confluence.environment.off"));
        } else {
            var legend = Component.empty();
            for (Layer layer : LAYERS) {
                if ((selected & layer.bit()) == 0) continue;
                legend.append(Component.translatable(layer.type.id().toLanguageKey("environment"))
                        .withStyle(style -> style.withColor(TextColor.fromRgb(layer.rgb)))).append(" ");
            }
            player.sendSystemMessage(legend);
        }
        this.sampled = sampled(selected);
        this.grid = Grid.of(sampled);
        this.origin = sampled == 0 ? BlockPos.ZERO : grid.corner(player.blockPosition());
        this.cells = EMPTY;
        this.pending.clear();
        windows.clear();
        changes.clear();
        if (sampled != 0) {
            move(origin);
        }
        send(player, true);
        return 1;
    }

    /// 以区段为单位排队。移动时补齐新增和上次未完成的区段，静止时周期复查动态条件。
    private void move(BlockPos next) {
        this.cells = grid.shift(cells, origin, next);
        this.origin = next;
        this.cursor = 0;
        this.pending.clear();
        windows.trim(origin, grid);
        schedule(true);
    }

    private void schedule(boolean missingOnly) {
        int w = grid.width();
        int h = grid.height();
        for (int y = 0; y < h; y += 4) {
            for (int z = 0; z < w; z += 4) {
                for (int x = 0; x < w; x += 4) {
                    int index = (y * w + z) * w + x;
                    if (!missingOnly || cells[index + 3 * (w * w + w + 1)] == UNKNOWN) {
                        pending.add(index);
                    }
                }
            }
        }
        pending.sort((IntComparator) (a, b) -> Integer.compare(distance(a), distance(b)));
    }

    private int distance(int index) {
        int w = grid.width();
        int x = index % w + 2 - w / 2;
        int z = index / w % w + 2 - w / 2;
        int y = index / (w * w) + 2 - grid.height() / 2;
        return x * x + y * y + z * z;
    }

    private void scan(ServerPlayer player, long budget) {
        long deadline = System.nanoTime() + budget;
        BlockPos next = grid.corner(player.blockPosition());
        boolean moved = !next.equals(origin);
        if (moved) {
            move(next);
        } else if (pending.isEmpty()) {
            if (player.tickCount < nextScan) return;
            schedule(false);
        }
        int w = grid.width();
        while (!pending.isEmpty() && changes.size() < MAX_CHANGES) {
            int start = pending.getInt(cursor / 64);
            int local = cursor % 64;
            int index = start + local % 4 + w * (local / 4 % 4 + w * (local / 16));
            BlockPos pos = origin.offset(
                    index % w * STEP + STEP / 2, index / (w * w) * STEP + STEP / 2,
                    index / w % w * STEP + STEP / 2
            );
            if (
                    local == 0
                            && !windows.prepare(level, pos, grid, (sampled & ~Layer.TOWN.bit()) != 0, deadline)
            ) {
                break;
            }
            int value = windows.loaded() ? sample(pos) : cells[index];
            if (cells[index] != value) {
                cells[index] = value;
                changes.add(index);
                changes.add(value);
            }
            if (++cursor == pending.size() * 64) {
                pending.clear();
                this.cursor = 0;
                this.nextScan = player.tickCount + 20;
                break;
            }
            if (System.nanoTime() >= deadline) break;
        }
        if (moved || !changes.isEmpty()) {
            send(player, false);
        }
    }

    private int sample(BlockPos pos) {
        var query = windows.query(level, pos);
        int mask = 0;
        for (Layer layer : LAYERS) {
            if ((sampled & layer.bit()) != 0 && query.is(layer.type)) {
                mask |= layer.bit();
            }
        }
        return mask;
    }

    private void send(ServerPlayer player, boolean reset) {
        new EnvironmentDebugPacketS2C(
                level.dimension().location(), origin, selected, reset, changes.toIntArray()
        ).send(player);
        changes.clear();
    }

    /// 以玩家所在区段为中心，两侧各保留检测半径和一个区段的余量。尺寸单位为 4 格采样单元。
    public record Grid(int width, int height) {
        public static Grid of(int selected) {
            int horizontal = 0;
            int vertical = 0;
            for (Layer layer : LAYERS) {
                if ((selected & layer.bit()) == 0) continue;
                horizontal = Math.max(horizontal, layer.type.horizontalRadius());
                vertical = Math.max(vertical, layer.type.verticalRadius());
            }
            return new Grid(span(horizontal), span(vertical));
        }

        public int size() {
            return width * width * height;
        }

        public BlockPos corner(BlockPos pos) {
            return new BlockPos(
                    (pos.getX() & -16) - (width - 4) * STEP / 2,
                    (pos.getY() & -16) - (height - 4) * STEP / 2,
                    (pos.getZ() & -16) - (width - 4) * STEP / 2
            );
        }

        /// 服务端和客户端按相同的世界坐标保留交集，新增部分在收到采样结果前保持未知。
        public int[] shift(int[] previous, BlockPos from, BlockPos to) {
            int[] result = new int[size()];
            Arrays.fill(result, UNKNOWN);
            int dx = (to.getX() - from.getX()) / STEP;
            int dy = (to.getY() - from.getY()) / STEP;
            int dz = (to.getZ() - from.getZ()) / STEP;
            if (previous.length == 0 || Math.abs(dx) >= width) {
                return result;
            }
            for (int y = Math.max(0, -dy); y < Math.min(height, height - dy); y++) {
                for (int z = Math.max(0, -dz); z < Math.min(width, width - dz); z++) {
                    int src = ((y + dy) * width + z + dz) * width + Math.max(0, dx);
                    int dst = (y * width + z) * width + Math.max(0, -dx);
                    System.arraycopy(previous, src, result, dst, width - Math.abs(dx));
                }
            }
            return result;
        }

        private static int span(int radius) {
            return (2 * ((radius + 15) / 16 + 1) + 1) * (16 / STEP);
        }
    }

    /// 序号用于两端传输，颜色只用于调试图例和几何，不改变环境判定。
    public enum Layer {
        DESERT(ModDynamicBiomes.DESERT, 0xFFD54A, false),
        SNOW(ModDynamicBiomes.SNOW, 0x9FEAFF, false),
        JUNGLE(ModDynamicBiomes.JUNGLE, 0x49C545, false),
        MUSHROOM(ModDynamicBiomes.GLOWING_MUSHROOM, 0x426BFF, false),
        CORRUPTION(ModDynamicBiomes.CORRUPTION, 0x9955FF, false),
        CRIMSON(ModDynamicBiomes.CRIMSON, 0xF13448, false),
        HALLOW(ModDynamicBiomes.HALLOW, 0xFF87D1, false),
        FOREST(ModDynamicBiomes.FOREST, 0xA6DE58, false),
        DUNGEON(ModDynamicBiomes.DUNGEON, 0x687BA8, false),
        GRANITE(ModDynamicBiomes.GRANITE_CAVE, 0x475BB7, true),
        MARBLE(ModDynamicBiomes.MARBLE_CAVE, 0xFFF2D3, true),
        SPIDER(ModDynamicBiomes.SPIDER_NEST, 0xACA7A3, true),
        HIVE(ModDynamicBiomes.BEE_HIVE, 0xFFA12D, true),
        SHIMMER(ModDynamicBiomes.SHIMMER, 0xBA9CFF, true),
        METEORITE(ModDynamicBiomes.METEORITE, 0xFB6931, true),
        GRAVEYARD(ModDynamicBiomes.GRAVEYARD, 0x777783, true),
        TOWN(ModDynamicBiomes.TOWN, 0x28EAC8, true);

        public final MiniBiomeType type;
        public final int rgb;
        public final boolean mini;

        Layer(MiniBiomeType type, int rgb, boolean mini) {
            this.type = type;
            this.rgb = rgb;
            this.mini = mini;
        }

        public int bit() {
            return 1 << ordinal();
        }
    }

    /// 调试采样专用。每个非空区段按计数器缓存 4×4×4 单元的三维前缀和，区段替换或计数变化后重建。
    static final class Windows {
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

        void trim(BlockPos origin, Grid grid) {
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
        boolean prepare(ServerLevel level, BlockPos pos, Grid grid, boolean blocks, long deadline) {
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
}
