package org.confluence.mod.client.gui.container;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.confluence.mod.common.init.ModTags;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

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
        Set<BlockPos> next = new HashSet<>();
        // 按列或按行取迎向镜头的外表面，让整面薄墙一起过渡。
        Direction.Axis axis = face.getAxis();
        int sign = face.getAxisDirection().getStep();
        Map<BlockPos, BlockPos> edge = new HashMap<>();
        for (BlockPos pos : interior) {
            BlockPos line = switch (axis) {
                case X -> new BlockPos(0, pos.getY(), pos.getZ());
                case Y -> new BlockPos(pos.getX(), 0, pos.getZ());
                case Z -> new BlockPos(pos.getX(), pos.getY(), 0);
            };
            edge.merge(line, pos, (a, b) -> sign * a.get(axis) >= sign * b.get(axis) ? a : b);
        }
        // 家具会占掉可行走体积，但挡在家具前的同一平面仍属于这面墙。
        Set<BlockPos> wallBacking = new HashSet<>(edge.values());
        for (BlockPos pos : edge.values()) {
            for (Direction side : Direction.values()) {
                if (side.getAxis() == axis) continue;
                BlockPos neighbor = pos.relative(side);
                BlockState state = level.getBlockState(neighbor);
                if (state.is(ModTags.Blocks.NPC_HOUSE_CHAIR) || state.is(ModTags.Blocks.NPC_HOUSE_TABLE)) {
                    wallBacking.add(neighbor);
                }
            }
        }
        for (BlockPos pos : wallBacking) {
            BlockPos wall = pos.relative(face);
            if (canFade(level, wall, face)) next.add(wall);
        }
        // 室内洪泛可能绕开实心障碍。补上同一剖切平面中被两侧墙块夹住的单格。
        Set<BlockPos> gaps = new HashSet<>();
        for (BlockPos wall : next) {
            for (Direction side : Direction.values()) {
                if (side.getAxis() == axis || side.getAxisDirection() != Direction.AxisDirection.POSITIVE)
                    continue;
                BlockPos gap = wall.relative(side);
                if (!next.contains(gap) && next.contains(gap.relative(side)) && canFade(level, gap, face)) {
                    gaps.add(gap);
                }
            }
        }
        next.addAll(gaps);
        if (!next.contains(hit)) next.clear();
        updateDesired(level, next, level.getGameTime());
    }

    private static boolean canFade(ClientLevel level, BlockPos wall, Direction face) {
        BlockState state = level.getBlockState(wall);
        BlockPos outside = wall.relative(face);
        return state.getRenderShape() == RenderShape.MODEL && !state.hasBlockEntity()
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
            if (alpha < 1.0F / 255 || !level.hasChunkAt(pos) || level.getBlockState(pos) != fade.state() || fade.state().getRenderShape() != RenderShape.MODEL)
                continue;

            poses.pushPose();
            poses.translate(pos.getX() - cameraPosition.x, pos.getY() - cameraPosition.y, pos.getZ() - cameraPosition.z);
            minecraft.getBlockRenderer().renderBatched(fade.state(), pos, level, poses,
                    new AlphaConsumer(buffer, alpha), true, random);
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
