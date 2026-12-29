package org.confluence.mod.client.summoner.renderer.projectile;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexMultiConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.confluence.mod.client.renderer.entity.WorldBloom;
import org.confluence.mod.client.summoner.AttachmentEntityRenderDispatcher;
import org.confluence.mod.client.summoner.LyraRenderTypes;
import org.joml.Matrix4f;

/// Reuse the world bloom targets, extracting highlights only from visible Zenith effects.
public final class ZenithEffectPass {
    private static final MultiBufferSource.BufferSource emission = MultiBufferSource.immediate(new BufferBuilder(65536));
    private static final Matrix4f view = new Matrix4f();
    private static final Matrix4f projection = new Matrix4f();
    private static boolean pending;

    private ZenithEffectPass() {}

    static VertexConsumer ribbon(MultiBufferSource buffers) {
        VertexConsumer normal = buffers.getBuffer(LyraRenderTypes.ZENITH_TRAIL);
        if (WorldBloom.available() && !AttachmentEntityRenderDispatcher.isShadowPass()) {
            if (!pending) {
                view.set(RenderSystem.getModelViewMatrix());
                projection.set(RenderSystem.getProjectionMatrix());
                pending = true;
            }
            return VertexMultiConsumer.create(normal, emission.getBuffer(LyraRenderTypes.ZENITH_TRAIL));
        }
        return normal;
    }

    public static void finishBloom(RenderLevelStageEvent event) {
        if (WorldBloom.available() && (pending || ZenithDropletPass.hasActive())) {
            WorldBloom.render(() -> {
                if (pending) {
                    pending = false;
                    var matrices = RenderSystem.getModelViewStack();
                    var previousProjection = new Matrix4f(RenderSystem.getProjectionMatrix());
                    var sorting = RenderSystem.getVertexSorting();
                    matrices.pushPose();
                    matrices.last().pose().set(view);
                    RenderSystem.applyModelViewMatrix();
                    RenderSystem.setProjectionMatrix(projection, sorting);
                    var glow = LyraRenderTypes.zenithTrailShader.safeGetUniform("GlowOnly");
                    glow.set(1);
                    try {
                        emission.endBatch();
                    } finally {
                        glow.set(0);
                        matrices.popPose();
                        RenderSystem.applyModelViewMatrix();
                        RenderSystem.setProjectionMatrix(previousProjection, sorting);
                    }
                }
                ZenithDropletPass.draw(event, true);
            });
        }
    }
}
