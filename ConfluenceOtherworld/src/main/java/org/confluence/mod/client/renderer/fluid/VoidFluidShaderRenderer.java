package org.confluence.mod.client.renderer.fluid;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.event.AddSectionGeometryEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.confluence.mod.client.effect.ModRenderTypes;
import org.confluence.mod.common.init.block.ModBlocks;
import org.joml.Matrix4f;
import java.util.HashMap;
import java.util.Map;

/// Geometry changes only on section rebuilds; noise animation runs entirely on the GPU.
public final class VoidFluidShaderRenderer {
    private static final Map<BlockPos, Long> REQUESTS = new HashMap<>();
    private static final Map<BlockPos, VertexBuffer> BUFFERS = new HashMap<>();
    private static long generation;
    private static ShaderInstance shader;
    private VoidFluidShaderRenderer() {}
    public static ShaderInstance shader() { return shader; }
    public static void setShader(ShaderInstance value) { clear(); shader = value; }

    public static void addSection(AddSectionGeometryEvent event) {
        var level = event.getLevel();
        if (level != Minecraft.getInstance().level) return;
        BlockPos origin = event.getSectionOrigin().immutable();
        long version = ++generation;
        REQUESTS.put(origin, version);
        var section = level.getChunkAt(origin).getSection(level.getSectionIndex(origin.getY()));
        if (!section.maybeHas(state -> state.is(ModBlocks.VOID.get()))) {
            REQUESTS.remove(origin);
            close(origin);
            return;
        }
        event.addRenderer(context -> {
            ByteBufferBuilder storage = new ByteBufferBuilder(65536);
            MeshData mesh;
            try {
                BufferBuilder vertices = new BufferBuilder(storage, VertexFormat.Mode.QUADS, DefaultVertexFormat.BLOCK);
                for (BlockPos pos : BlockPos.betweenClosed(origin, origin.offset(15, 15, 15))) {
                    var state = context.getRegion().getBlockState(pos);
                    if (state.is(ModBlocks.VOID.get())) VoidFluidRenderer.render(state.getFluidState(), context.getRegion(), pos, vertices, state);
                }
                mesh = vertices.build();
            } catch (RuntimeException | Error failure) {
                storage.close();
                throw failure;
            }
            RenderSystem.recordRenderCall(() -> {
                try {
                    if (Minecraft.getInstance().level != level || !Long.valueOf(version).equals(REQUESTS.get(origin))) {
                        if (mesh != null) mesh.close();
                        return;
                    }
                    close(origin);
                    if (mesh != null) {
                        VertexBuffer buffer = new VertexBuffer(VertexBuffer.Usage.STATIC);
                        try {
                            buffer.bind();
                            buffer.upload(mesh);
                            BUFFERS.put(origin, buffer);
                        } catch (RuntimeException | Error failure) {
                            buffer.close();
                            throw failure;
                        } finally { VertexBuffer.unbind(); }
                    }
                } finally { storage.close(); }
            });
        });
    }

    public static void render(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (shader == null || mc.level == null || BUFFERS.isEmpty()) return;
        var camera = event.getCamera().getPosition();
        float seconds = (float) ((mc.level.getGameTime() + (double) event.getPartialTick().getGameTimeDeltaPartialTick(false)) / 20.0);
        ModRenderTypes.VOID_FLUID.setupRenderState();
        try {
            shader.safeGetUniform("NoiseTime").set(seconds);
            shader.safeGetUniform("CameraPosition").set((float) camera.x, (float) camera.y, (float) camera.z);
            for (var entry : BUFFERS.entrySet()) {
                BlockPos origin = entry.getKey();
                if (!event.getFrustum().isVisible(new AABB(origin.getX(), origin.getY(), origin.getZ(), origin.getX() + 16, origin.getY() + 16, origin.getZ() + 16))) continue;
                shader.safeGetUniform("SectionOrigin").set((float) origin.getX(), (float) origin.getY(), (float) origin.getZ());
                Matrix4f view = new Matrix4f(event.getModelViewMatrix()).translate((float) (origin.getX() - camera.x), (float) (origin.getY() - camera.y), (float) (origin.getZ() - camera.z));
                entry.getValue().bind();
                entry.getValue().drawWithShader(view, event.getProjectionMatrix(), shader);
            }
        } finally {
            VertexBuffer.unbind();
            ModRenderTypes.VOID_FLUID.clearRenderState();
        }
    }

    public static void unloadChunk(int x, int z) {
        REQUESTS.keySet().removeIf(pos -> pos.getX() >> 4 == x && pos.getZ() >> 4 == z);
        var iterator = BUFFERS.entrySet().iterator();
        while (iterator.hasNext()) {
            var entry = iterator.next();
            if (entry.getKey().getX() >> 4 == x && entry.getKey().getZ() >> 4 == z) {
                entry.getValue().close();
                iterator.remove();
            }
        }
    }
    private static void close(BlockPos pos) {
        VertexBuffer buffer = BUFFERS.remove(pos);
        if (buffer != null) buffer.close();
    }
    public static void clear() {
        REQUESTS.clear();
        BUFFERS.values().forEach(VertexBuffer::close);
        BUFFERS.clear();
    }
}
