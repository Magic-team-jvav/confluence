package org.confluence.mod.client.summoner.renderer.projectile;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.confluence.mod.client.renderer.entity.WorldBloom;
import org.confluence.mod.client.summoner.AttachmentEntityRenderDispatcher;

import static org.lwjgl.opengl.GL33.*;

/// Collect the procedural ribbon on the entity pass, then draw it and the droplets against world depth.
public final class ZenithEffectPass {
    private static ByteBufferBuilder storage;
    private static BufferBuilder vertices;
    private static VertexBuffer trail;
    private static ShaderInstance shader;
    private static final float[] fog = new float[4];
    private static float fogStart;
    private static float fogEnd;
    private static int fogShape;

    private ZenithEffectPass() {}

    public static void setShader(ShaderInstance value) {
        close();
        shader = value;
    }

    static VertexConsumer trailBuffer() {
        if (vertices == null) {
            if (storage == null) {
                storage = new ByteBufferBuilder(65536);
            }
            vertices = new BufferBuilder(storage, VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        }
        return vertices;
    }

    public static void captureFog() {
        fogStart = RenderSystem.getShaderFogStart();
        fogEnd = RenderSystem.getShaderFogEnd();
        fogShape = RenderSystem.getShaderFogShape().getIndex();
        System.arraycopy(RenderSystem.getShaderFogColor(), 0, fog, 0, 4);
    }

    static void uniforms(ShaderInstance program, RenderLevelStageEvent event, boolean glow) {
        program.safeGetUniform("ModelViewMat").set(event.getModelViewMatrix());
        program.safeGetUniform("ProjMat").set(event.getProjectionMatrix());
        program.safeGetUniform("FogShape").set(fogShape);
        program.safeGetUniform("FogStart").set(fogStart);
        program.safeGetUniform("FogEnd").set(fogEnd);
        program.safeGetUniform("FogColor").set(fog[0], fog[1], fog[2], fog[3]);
        program.safeGetUniform("GlowOnly").set(glow ? 1 : 0);
    }

    public static void draw(RenderLevelStageEvent event) {
        if (AttachmentEntityRenderDispatcher.isShadowPass()) {
            return;
        }
        MeshData mesh = vertices == null ? null : vertices.build();
        vertices = null;
        if (mesh == null && !ZenithDropletPass.hasActive()) {
            return;
        }
        boolean hasTrail = mesh != null && shader != null;
        if (hasTrail) {
            mesh.sortQuads(storage, VertexSorting.DISTANCE_TO_ORIGIN);
            if (trail == null) {
                trail = new VertexBuffer(VertexBuffer.Usage.DYNAMIC);
            }
            trail.bind();
            trail.upload(mesh);
            VertexBuffer.unbind();
        } else if (mesh != null) {
            mesh.close();
        }
        Minecraft.getInstance().getMainRenderTarget().bindWrite(true);
        try {
            renderBatch(event, hasTrail, false);
            WorldBloom.render(() -> renderBatch(event, hasTrail, true));
        } finally {
            VertexBuffer.unbind();
            BufferUploader.invalidate();
            RenderSystem.enableCull();
            RenderSystem.depthMask(true);
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableBlend();
        }
    }

    private static void renderBatch(RenderLevelStageEvent event, boolean hasTrail, boolean glow) {
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(GL_ONE, GL_ONE_MINUS_SRC_ALPHA, GL_ONE, GL_ONE_MINUS_SRC_ALPHA);
        if (hasTrail) {
            uniforms(shader, event, glow);
            shader.apply();
            trail.bind();
            trail.draw();
            VertexBuffer.unbind();
            shader.clear();
        }
        ZenithDropletPass.draw(event, glow);
    }

    public static void close() {
        if (storage != null) {
            storage.close();
            storage = null;
            vertices = null;
        }
        if (trail != null) {
            trail.close();
            trail = null;
        }
    }
}
