package org.confluence.mod.client.gui.container;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.confluence.lib.util.LibUtils;
import org.confluence.mod.common.init.ModTags;
import org.mesdag.portlib.wrapper.common.PortTags;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/// 淡出副本独立渲染。区块异步编译只读取不可变的剖切快照。
public final class HouseOcclusion {
    private static final int FADE_TICKS = 6;
    private static final int MESH_SETTLE_TICKS = 4;
    private static final Map<BlockPos, Fade> fades = new HashMap<>();
    private static final RandomSource random = RandomSource.create();
    private static volatile Snapshot published = new Snapshot(null, Set.of());
    private static Set<BlockPos> desired = Set.of();

    private HouseOcclusion() {}

    public static Set<BlockPos> capture(Level level) {
        Snapshot snapshot = published;
        return snapshot.level() == level ? snapshot.hidden() : Set.of();
    }

    public static void update(ClientLevel level, Set<BlockPos> interior, Direction face, BlockPos hit) {
        if (published.level() != level) {
            reset();
            published = new Snapshot(level, Set.of());
        }
        Set<BlockPos> next = collectSurface(interior, face, hit, wall -> canFade(level, wall, face), pos -> {
            BlockState state = level.getBlockState(pos);
            return state.is(ModTags.Blocks.NPC_HOUSE_CHAIR) || state.is(ModTags.Blocks.NPC_HOUSE_TABLE);
        });
        updateDesired(level, next, level.getGameTime());
    }

    static Set<BlockPos> collectSurface(Set<BlockPos> interior, Direction face, BlockPos hit,
                                        Predicate<BlockPos> canFade, Predicate<BlockPos> isFurniture) {
        Direction.Axis axis = face.getAxis();
        int innerPlane = hit.get(axis) - face.getAxisDirection().getStep();
        Set<BlockPos> wall = new HashSet<>();
        for (BlockPos inside : interior) {
            if (inside.get(axis) != innerPlane) continue;
            BlockPos boundary = inside.relative(face);
            if (canFade.test(boundary)) wall.add(boundary);
            for (Direction side : LibUtils.DIRECTIONS) {
                if (side.getAxis() == axis) continue;
                BlockPos neighbor = inside.relative(side);
                BlockPos behindFurniture = neighbor.relative(face);
                if (isFurniture.test(neighbor) && canFade.test(behindFurniture))
                    wall.add(behindFurniture);
            }
        }

        // 同一个面上保留家具与单格凸出的遮挡修补，屋顶和侧墙各自使用命中面。
        Set<BlockPos> gaps = new HashSet<>();
        for (BlockPos block : wall) {
            for (Direction side : LibUtils.DIRECTIONS) {
                if (side.getAxis() == axis || side.getAxisDirection() != Direction.AxisDirection.POSITIVE)
                    continue;
                BlockPos gap = block.relative(side);
                if (!wall.contains(gap) && wall.contains(gap.relative(side)) && canFade.test(gap))
                    gaps.add(gap);
            }
        }
        wall.addAll(gaps);
        return wall.contains(hit) ? wall : Set.of();
    }

    static boolean isCutawayMaterial(BlockState state) {
        return state.is(BlockTags.PLANKS) || state.is(BlockTags.LOGS) || state.is(BlockTags.STONE_BRICKS)
                || state.is(BlockTags.WOOL) || state.is(BlockTags.STAIRS) || state.is(BlockTags.SLABS)
                || state.is(BlockTags.DOORS) || state.is(PortTags.Blocks.GLASS_BLOCKS) || state.is(net.minecraftforge.common.Tags.Blocks.GLASS_PANES)
                || state.is(ModTags.Blocks.NPC_HOUSE_CONSTITUTE);
    }

    static boolean isCurrentCutaway(ClientLevel level, BlockPos pos) {
        return published.level() == level && desired.contains(pos);
    }

    private static boolean canFade(ClientLevel level, BlockPos wall, Direction face) {
        BlockState state = level.getBlockState(wall);
        BlockPos outside = wall.relative(face);
        return isCutawayMaterial(state) && state.getRenderShape() == RenderShape.MODEL && !state.hasBlockEntity()
                && state.getFluidState().isEmpty() && level.getBlockState(outside).getCollisionShape(level, outside).isEmpty();
    }

    public static void finish(ClientLevel level) {
        if (published.level() != level) return;
        long now = level.getGameTime();
        for (BlockPos pos : desired) begin(level, pos, now, true);
        desired = Set.of();
    }

    public static void tick(ClientLevel level) {
        if (published.level() == level && !fades.isEmpty()) publish(level, level.getGameTime());
    }

    public static void reset() {
        published = new Snapshot(null, Set.of());
        fades.clear();
        desired = Set.of();
    }

    public static boolean isHidden(ClientLevel level, BlockPos pos) {
        return capture(level).contains(pos);
    }

    public static void render(Minecraft minecraft, Vec3 cameraPosition, PoseStack poses, float partialTick) {
        ClientLevel level = minecraft.level;
        if (level == null || level != published.level() || fades.isEmpty()) return;

        double time = level.getGameTime() + partialTick;
        var buffers = minecraft.renderBuffers().bufferSource();
        RenderType layer = RenderType.translucentMovingBlock();
        VertexConsumer buffer = buffers.getBuffer(layer);
        for (var entry : fades.entrySet()) {
            BlockPos pos = entry.getKey();
            Fade fade = entry.getValue();
            float alpha = fade.alpha(time);
            if (alpha < 1.0F / 255 || !LibUtils.hasChunkAt(level, pos) || level.getBlockState(pos) != fade.state() || fade.state().getRenderShape() != RenderShape.MODEL)
                continue;

            poses.pushPose();
            poses.translate(pos.getX() - cameraPosition.x, pos.getY() - cameraPosition.y, pos.getZ() - cameraPosition.z);
            minecraft.getBlockRenderer().renderBatched(fade.state(), pos, level, poses, new AlphaConsumer(buffer, alpha), true, random, net.minecraftforge.client.model.data.ModelData.EMPTY, null);
            poses.popPose();
        }
        buffers.endBatch(layer);
    }

    private static void updateDesired(ClientLevel level, Set<BlockPos> next, long now) {
        for (BlockPos pos : next) {
            if (!desired.contains(pos)) begin(level, pos, now, false);
        }
        for (BlockPos pos : desired) {
            if (!next.contains(pos)) begin(level, pos, now, true);
        }
        desired = next;
        publish(level, now);
    }

    private static void begin(ClientLevel level, BlockPos pos, long now, boolean reveal) {
        Fade previous = fades.get(pos);
        float from = previous == null ? (reveal ? 0.0F : 1.0F) : previous.alpha(now);
        fades.put(pos, new Fade(level.getBlockState(pos), now, from, reveal));
    }

    private static void publish(ClientLevel level, long now) {
        Set<BlockPos> hidden = new HashSet<>(desired);
        fades.entrySet().removeIf(entry -> {
            Fade fade = entry.getValue();
            long age = now - fade.started();
            if (fade.reveal() && age < FADE_TICKS) hidden.add(entry.getKey());
            return fade.reveal() && age >= FADE_TICKS + MESH_SETTLE_TICKS;
        });

        Set<BlockPos> old = published.hidden();
        if (!old.equals(hidden)) {
            published = new Snapshot(level, Set.copyOf(hidden));
            dirtySections(old, hidden);
        }
    }

    private static void dirtySections(Set<BlockPos> old, Set<BlockPos> next) {
        Set<BlockPos> sections = new HashSet<>();
        for (BlockPos pos : old) {
            if (!next.contains(pos)) sections.add(section(pos));
        }
        for (BlockPos pos : next) {
            if (!old.contains(pos)) sections.add(section(pos));
        }
        var renderer = Minecraft.getInstance().levelRenderer;
        for (BlockPos pos : sections)
            renderer.setSectionDirtyWithNeighbors(pos.getX(), pos.getY(), pos.getZ());
    }

    private static BlockPos section(BlockPos pos) {
        return new BlockPos(pos.getX() >> 4, pos.getY() >> 4, pos.getZ() >> 4);
    }

    private record Snapshot(Level level, Set<BlockPos> hidden) {}

    private record Fade(BlockState state, long started, float from, boolean reveal) {
        float alpha(double now) {
            float t = Mth.clamp((float) ((now - started) / FADE_TICKS), 0.0F, 1.0F);
            return Mth.lerp(t * t * (3.0F - 2.0F * t), from, reveal ? 1.0F : 0.18F);
        }
    }

    private record AlphaConsumer(VertexConsumer delegate, float alpha) implements VertexConsumer {
        @Override
        public VertexConsumer vertex(double x, double y, double z) {
            delegate.vertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer color(int r, int g, int b, int a) {
            delegate.color(r, g, b, Math.round(a * alpha));
            return this;
        }

        @Override
        public VertexConsumer uv(float u, float v) {
            delegate.uv(u, v);
            return this;
        }

        @Override
        public VertexConsumer overlayCoords(int u, int v) {
            delegate.overlayCoords(u, v);
            return this;
        }

        @Override
        public VertexConsumer uv2(int u, int v) {
            delegate.uv2(u, v);
            return this;
        }

        @Override
        public VertexConsumer normal(float x, float y, float z) {
            delegate.normal(x, y, z);
            return this;
        }

        @Override
        public void endVertex() {
            delegate.endVertex();
        }

        @Override
        public void defaultColor(int r, int g, int b, int a) {
            delegate.defaultColor(r, g, b, Math.round(a * alpha));
        }

        @Override
        public void unsetDefaultColor() {
            delegate.unsetDefaultColor();
        }
    }
}
