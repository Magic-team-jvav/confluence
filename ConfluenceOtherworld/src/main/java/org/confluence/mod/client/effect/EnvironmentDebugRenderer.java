package org.confluence.mod.client.effect;

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexBuffer;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.Reference2IntOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.confluence.lib.util.LibRenderUtils;
import org.confluence.mod.common.command.EnvironmentDebug;
import org.confluence.mod.common.command.EnvironmentDebug.Grid;
import org.confluence.mod.common.command.EnvironmentDebug.Layer;
import org.confluence.mod.network.s2c.EnvironmentDebugPacketS2C;
import org.confluence.mod.util.OverworldUtils;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

import java.util.Arrays;
import java.util.function.Consumer;

/// 按世界坐标缓存群系外壳，独立深度只用于外壳自身的遮挡。
public final class EnvironmentDebugRenderer {
    private static final Layer[] LAYERS = Layer.values();
    private static final BiomeColumns BIOMES = new BiomeColumns();
    private static final Mesh BOUNDS = new Mesh();
    private static @Nullable TextureTarget overlay;
    private static @Nullable EnvironmentDebugPacketS2C snapshot;
    private static @Nullable Player owner;
    private static int[] cells = new int[0];
    private static boolean dirty;
    private static int lastBuild;

    private EnvironmentDebugRenderer() {
    }

    public static void accept(EnvironmentDebugPacketS2C packet, Player player) {
        if (!packet.dimension().equals(player.level().dimension().location())) {
            return;
        }
        if (packet.selected() == 0) {
            clear();
            return;
        }
        int sampled = EnvironmentDebug.sampled(packet.selected());
        Grid grid = Grid.of(sampled);
        if (
                packet.reset() || snapshot == null
                        || snapshot.selected() != packet.selected()
        ) {
            BIOMES.clear();
            lastBuild = player.tickCount - 5;
            cells = sampled != 0 ? grid.shift(new int[0], packet.origin(), packet.origin()) : new int[0];
        } else if (sampled != 0 && !packet.origin().equals(snapshot.origin())) {
            cells = grid.shift(cells, snapshot.origin(), packet.origin());
        }
        int[] changes = packet.changes();
        for (int i = 0; i + 1 < changes.length; i += 2) {
            int index = changes[i];
            if (index >= 0 && index < cells.length) {
                int mask = changes[i + 1];
                cells[index] = mask == EnvironmentDebug.UNKNOWN ? EnvironmentDebug.UNKNOWN : mask & packet.selected() & ((1 << LAYERS.length) - 1);
            }
        }
        owner = player;
        snapshot = packet;
        dirty = true;
    }

    public static void clear() {
        BIOMES.clear();
        owner = null;
        cells = new int[0];
        snapshot = null;
        BOUNDS.close();
        if (overlay != null) {
            overlay.destroyBuffers();
            overlay = null;
        }
    }

    public static void render(RenderLevelStageEvent event) {
        var data = snapshot;
        Player player = Minecraft.getInstance().player;
        if (data == null || player == null) return;
        if (
                owner != player || !data.dimension().equals(player.level().dimension().location())
        ) {
            clear();
            return;
        }
        int sampled = EnvironmentDebug.sampled(data.selected());
        int actual = data.selected() & ~sampled;
        if (actual != 0) {
            BIOMES.update(player, actual);
        }
        if (dirty && player.tickCount - lastBuild >= 5) {
            lastBuild = player.tickCount;
            if (sampled != 0) {
                Grid grid = Grid.of(sampled);
                BOUNDS.build(data.origin(), writer -> emitBounds(grid, cells, writer));
            } else {
                BOUNDS.close();
            }
            dirty = false;
        }
        var main = Minecraft.getInstance().getMainRenderTarget();
        if (overlay == null) {
            overlay = new TextureTarget(main.width, main.height, true, Minecraft.ON_OSX);
            overlay.setClearColor(0, 0, 0, 0);
        } else if (overlay.width != main.width || overlay.height != main.height) {
            overlay.resize(main.width, main.height, Minecraft.ON_OSX);
        }
        boolean depth = LibRenderUtils.isDepthTestEnabled();
        boolean blend = LibRenderUtils.isBlendEnabled();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
        overlay.clear(Minecraft.ON_OSX);
        overlay.bindWrite(true);
        try {
            RenderSystem.enableDepthTest();
            RenderSystem.enablePolygonOffset();
            RenderSystem.polygonOffset(1, 1);
            try {
                BIOMES.render(event, false);
                BOUNDS.render(event, false);
            } finally {
                RenderSystem.polygonOffset(0, 0);
                RenderSystem.disablePolygonOffset();
            }
            BIOMES.render(event, true);
            BOUNDS.render(event, true);
        } finally {
            main.bindWrite(true);
        }

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.backupProjectionMatrix();
        try {
            overlay.blitToScreen(main.width, main.height, false);
        } finally {
            RenderSystem.restoreProjectionMatrix();
            if (!blend) RenderSystem.disableBlend();
            if (depth) {
                RenderSystem.enableDepthTest();
            } else {
                RenderSystem.disableDepthTest();
            }
        }
    }

    private static int blend(int mask) {
        int n = Integer.bitCount(mask);
        int red = 0;
        int green = 0;
        int blue = 0;
        for (int bits = mask; bits != 0; bits &= bits - 1) {
            int rgb = LAYERS[Integer.numberOfTrailingZeros(bits)].rgb;
            red += rgb >> 16;
            green += rgb >> 8 & 255;
            blue += rgb & 255;
        }
        return (red / n << 16) | (green / n << 8) | blue / n;
    }

    private static void emitBounds(Grid grid, int[] cells, Writer writer) {
        int width = grid.width();
        shell(writer, width, grid.height(), (x, y, z) -> {
            if (x < 0 || x >= width || y < 0 || y >= grid.height() || z < 0 || z >= width) {
                return EnvironmentDebug.UNKNOWN;
            }
            return cells[(y * width + z) * width + x];
        });
    }

    @FunctionalInterface
    private interface Cells {
        int at(int x, int y, int z);

        default int boundary(int axis, int plane, int u, int v) {
            int x = axis == 0 ? plane : u;
            int y = axis == 0 ? u : axis == 1 ? plane : v;
            int z = axis == 2 ? plane : v;
            int a = at(x, y, z);
            int b = at(x + (axis == 0 ? 1 : 0), y + (axis == 1 ? 1 : 0), z + (axis == 2 ? 1 : 0));
            if (a == EnvironmentDebug.UNKNOWN || b == EnvironmentDebug.UNKNOWN)
                return EnvironmentDebug.UNKNOWN;
            return a ^ b;
        }
    }

    /// 面片按同一平面上的连续同色矩形合并。边线单独从原始掩码生成，合并时的切缝不参与描边。
    private static void shell(Writer writer, int width, int height, Cells cells) {
        int[] mask = new int[width * Math.max(width, height)];
        for (int axis = 0; axis < 3; axis++) {
            int planes = axis == 1 ? height : width;
            int cols = axis == 0 ? height : width;
            int rows = axis == 2 ? height : width;
            for (int plane = 0; plane < planes; plane++) {
                boolean empty = true;
                for (int v = 0; v < rows; v++) {
                    for (int u = 0; u < cols; u++) {
                        int bits = cells.boundary(axis, plane, u, v);
                        mask[v * cols + u] = bits;
                        if (bits > 0) empty = false;
                    }
                }
                if (empty) continue;
                for (int v = 0; v < rows; v++) {
                    for (int u = 0; u < cols; u++) {
                        int i = v * cols + u;
                        int bits = mask[i];
                        if (bits <= 0) continue;
                        if (writer.lines) {
                            int left = u > 0 ? mask[i - 1] : cells.boundary(axis, plane, u - 1, v);
                            int right = u + 1 < cols ? mask[i + 1] : cells.boundary(axis, plane, u + 1, v);
                            int bottom = v > 0 ? mask[i - cols] : cells.boundary(axis, plane, u, v - 1);
                            int top = v + 1 < rows ? mask[i + cols] : cells.boundary(axis, plane, u, v + 1);
                            int color = 0xFF000000 | blend(bits);
                            if (left >= 0 && left != bits) {
                                writer.edge(axis, plane, u, v, u, v + 1, color);
                            }
                            if (right >= 0 && right != bits) {
                                writer.edge(axis, plane, u + 1, v, u + 1, v + 1, color);
                            }
                            if (bottom >= 0 && bottom != bits) {
                                writer.edge(axis, plane, u, v, u + 1, v, color);
                            }
                            if (top >= 0 && top != bits) {
                                writer.edge(axis, plane, u, v + 1, u + 1, v + 1, color);
                            }
                            continue;
                        }
                        int w = 1;
                        while (u + w < cols && mask[i + w] == bits) w++;
                        int h = 1;
                        extend:
                        while (v + h < rows) {
                            for (int k = 0; k < w; k++) {
                                if (mask[i + h * cols + k] != bits) break extend;
                            }
                            h++;
                        }
                        for (int k = 0; k < h; k++) {
                            Arrays.fill(mask, i + k * cols, i + k * cols + w, 0);
                        }
                        writer.face(
                                axis, (axis == 0 ? plane + 1 : u) * EnvironmentDebug.STEP,
                                (axis == 0 ? u : axis == 1 ? plane + 1 : v) * EnvironmentDebug.STEP,
                                (axis == 2 ? plane + 1 : v) * EnvironmentDebug.STEP, w * EnvironmentDebug.STEP, h * EnvironmentDebug.STEP, blend(bits)
                        );
                    }
                }
            }
        }
    }

    /// 群系容器按区块列缓存。相邻列只由西侧和北侧提交接缝，未加载的列不封口。
    private static final class BiomeColumns {
        private final Long2ObjectOpenHashMap<Column> columns = new Long2ObjectOpenHashMap<>();
        private final Reference2IntOpenHashMap<Holder<Biome>> masks = new Reference2IntOpenHashMap<>();
        private int centerX;
        private int centerZ;
        private int lastRadius;
        private int cursor;
        private int lastTick = -1;

        private void clear() {
            for (Column column : columns.values()) {
                column.mesh.close();
            }
            columns.clear();
            masks.clear();
            this.cursor = 0;
            this.lastTick = -1;
        }

        private void update(Player player, int selected) {
            if (lastTick == player.tickCount) return;
            this.lastTick = player.tickCount;
            int cx = player.chunkPosition().x;
            int cz = player.chunkPosition().z;
            var source = Minecraft.getInstance().level.getChunkSource();
            int radius = Minecraft.getInstance().options.getEffectiveRenderDistance() + 3;
            int side = radius * 2 + 1;
            if (cx != centerX || cz != centerZ || radius != lastRadius) {
                this.centerX = cx;
                this.centerZ = cz;
                this.lastRadius = radius;
                if (cursor >= side * side) cursor = 0;
                columns.values().removeIf(column -> {
                    int x = column.origin.getX() >> 4;
                    int z = column.origin.getZ() >> 4;
                    if (Math.abs(x - cx) <= radius && Math.abs(z - cz) <= radius) {
                        return false;
                    }
                    column.mesh.close();
                    invalidateNeighbors(x, z);
                    return true;
                });
            }
            // 从中心向外按方环刷新。区块包和群系更新包都可能原地改写容器。
            long deadline = System.nanoTime() + 2_000_000L;
            do {
                int ring = (int) (Math.sqrt(cursor) + 1) / 2;
                int edge = ring * 2;
                int offset = cursor - (edge - 1) * (edge - 1);
                int x = cx;
                int z = cz;
                if (ring > 0) {
                    int t = offset % edge;
                    switch (offset / edge) {
                        case 0 -> {
                            x += t - ring;
                            z -= ring;
                        }
                        case 1 -> {
                            x += ring;
                            z += t - ring;
                        }
                        case 2 -> {
                            x += ring - t;
                            z += ring;
                        }
                        case 3 -> {
                            x -= ring;
                            z += ring - t;
                        }
                    }
                }
                this.cursor++;
                LevelChunk chunk = source.getChunkNow(x, z);
                long key = ChunkPos.asLong(x, z);
                if (chunk == null) {
                    Column removed = columns.remove(key);
                    if (removed != null) {
                        removed.mesh.close();
                        invalidateNeighbors(x, z);
                    }
                } else {
                    Column column = columns.get(key);
                    if (column == null) {
                        column = new Column(chunk);
                        columns.put(key, column);
                    }
                    if (column.read(chunk, selected)) {
                        invalidateNeighbors(x, z);
                    }
                }
                if (cursor >= side * side) {
                    this.cursor = 0;
                    break;
                }
            } while (System.nanoTime() < deadline);
        }

        private void invalidateNeighbors(int x, int z) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx == 0 && dz == 0) continue;
                    Column neighbor = columns.get(ChunkPos.asLong(x + dx, z + dz));
                    if (neighbor != null) neighbor.changed = true;
                }
            }
        }

        private void render(RenderLevelStageEvent event, boolean edges) {
            int budget = 12;
            for (Column column : columns.values()) {
                if (!edges && column.changed && budget > 0) {
                    column.mesh.build(column.origin, column::emit);
                    column.changed = false;
                    budget--;
                }
                column.mesh.render(event, edges);
            }
        }

        private int cachedMask(Holder<Biome> biome, int selected) {
            int value = masks.getOrDefault(biome, -1);
            if (value == -1) {
                value = mask(biome, selected);
                masks.put(biome, value);
            }
            return value;
        }

        private int mask(Holder<Biome> biome, int selected) {
            int result = 0;
            for (Layer layer : LAYERS) {
                if ((selected & layer.bit()) == 0) continue;
                boolean matches = layer == Layer.FOREST ? OverworldUtils.isForest(biome) : layer.type.matchesBiome(biome);
                if (matches) result |= layer.bit();
            }
            return result;
        }

        private final class Column {
            private final Mesh mesh = new Mesh();
            private final BlockPos origin;
            private final int[] values;
            private boolean changed = true;
            private boolean fresh = true;

            private Column(LevelChunk chunk) {
                this.origin = chunk.getPos().getBlockAt(0, chunk.getMinBuildHeight(), 0);
                this.values = new int[chunk.getSectionsCount() * 64];
            }

            private boolean read(LevelChunk chunk, int selected) {
                boolean modified = false;
                int i = 0;
                for (var section : chunk.getSections()) {
                    var biomes = section.getBiomes();
                    for (int cell = 0; cell < 64; cell++) {
                        int value = cachedMask(biomes.get(cell & 3, cell >> 4, cell >> 2 & 3), selected);
                        if (values[i] != value) {
                            values[i] = value;
                            modified = true;
                        }
                        i++;
                    }
                }
                boolean notify = fresh || modified;
                this.fresh = false;
                if (modified) this.changed = true;
                return notify;
            }

            private void emit(Writer writer) {
                shell(writer, 4, values.length / 16, this::at);
            }

            private int at(int x, int y, int z) {
                if (y < 0 || y >= values.length / 16) return EnvironmentDebug.UNKNOWN;
                Column column = this;
                if (x < 0 || x >= 4 || z < 0 || z >= 4) {
                    int cx = (origin.getX() >> 4) + (x >> 2);
                    int cz = (origin.getZ() >> 4) + (z >> 2);
                    column = columns.get(ChunkPos.asLong(cx, cz));
                    if (column == null) return EnvironmentDebug.UNKNOWN;
                }
                return column.values[(y << 4) | ((z & 3) << 2) | (x & 3)];
            }
        }
    }

    private static final class Mesh {
        private final Buffer faces = new Buffer(ModRenderTypes.ENVIRONMENT_FACES);
        private final Buffer lines = new Buffer(ModRenderTypes.ENVIRONMENT_LINES);
        private final Matrix4f matrix = new Matrix4f();
        private BlockPos origin = BlockPos.ZERO;

        private void build(BlockPos origin, Consumer<Writer> geometry) {
            this.origin = origin;
            faces.upload(geometry, false);
            lines.upload(geometry, true);
        }

        private void render(RenderLevelStageEvent event, boolean edges) {
            Vec3 camera = event.getCamera().getPosition();
            matrix.set(event.getModelViewMatrix()).translate(
                    (float) (origin.getX() - camera.x), (float) (origin.getY() - camera.y), (float) (origin.getZ() - camera.z)
            );
            (edges ? lines : faces).render(matrix, event.getProjectionMatrix());
        }

        private void close() {
            faces.close();
            lines.close();
        }
    }

    private static final class Buffer extends AbstractBufferManager {
        private final RenderType type;

        private Buffer(RenderType type) {
            super(type.mode(), DefaultVertexFormat.POSITION_COLOR, VertexBuffer.Usage.DYNAMIC);
            this.type = type;
        }

        private void upload(Consumer<Writer> geometry, boolean lines) {
            rebuild(buffer -> geometry.accept(new Writer(buffer, lines)));
        }

        private void render(Matrix4f view, Matrix4f projection) {
            draw(buffer -> {
                type.setupRenderState();
                try {
                    buffer.drawWithShader(view, projection, GameRenderer.getPositionColorShader());
                } finally {
                    type.clearRenderState();
                }
            });
        }
    }

    private record Writer(BufferBuilder buffer, boolean lines) {
        private void edge(int axis, int plane, int u, int v, int endU, int endV, int color) {
            point(axis, plane, u, v, color);
            point(axis, plane, endU, endV, color);
        }

        private void point(int axis, int plane, int u, int v, int color) {
            int x = axis == 0 ? plane + 1 : u;
            int y = axis == 0 ? u : axis == 1 ? plane + 1 : v;
            int z = axis == 2 ? plane + 1 : v;
            vertex(x * EnvironmentDebug.STEP, y * EnvironmentDebug.STEP, z * EnvironmentDebug.STEP, color);
        }

        private void face(int axis, int x, int y, int z, int u, int v, int rgb) {
            int x1 = axis == 0 ? x : x + u;
            int y1 = axis == 0 ? y + u : y;
            int y2 = axis == 2 ? y + v : y;
            int z2 = axis == 2 ? z : z + v;
            int color = (axis == 1 ? 0x30000000 : axis == 0 ? 0x40000000 : 0x38000000) | rgb;
            vertex(x, y, z, color);
            vertex(x1, y1, z, color);
            vertex(x1, y1 + y2 - y, z2, color);
            vertex(x, y2, z2, color);
        }

        private void vertex(float x, float y, float z, int color) {
            buffer.addVertex(x, y, z).setColor(color);
        }
    }
}
