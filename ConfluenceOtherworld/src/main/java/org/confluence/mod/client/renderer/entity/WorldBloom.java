package org.confluence.mod.client.renderer.entity;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import org.lwjgl.opengl.GL30;

/// 世界特效共享的双尺度泛光，每批只采集自己的发光源，不影响界面和其他实体。
public final class WorldBloom {
    private static TextureTarget emission;
    private static TextureTarget horizontal;
    private static TextureTarget nearBloom;
    private static TextureTarget farHorizontal;
    private static TextureTarget farBloom;
    private static ShaderInstance bloomShader;

    private WorldBloom() {}

    public static void setBloomShader(ShaderInstance shader) {
        bloomShader = shader;
    }

    /// 在复制了场景深度的独立缓冲区内绘制发光源，再将两层模糊结果叠回主画面。
    ///
    /// @param drawEmission 提交本批可见发光网格的绘制操作
    static void render(Runnable drawEmission) {
        try {
            if (bloomShader == null) return;
            RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
            int width = Math.max(1, main.width / 2);
            int height = Math.max(1, main.height / 2);
            emission = prepareTarget(emission, width, height, true);
            horizontal = prepareTarget(horizontal, width, height, false);
            nearBloom = prepareTarget(nearBloom, width, height, false);
            farHorizontal = prepareTarget(farHorizontal, Math.max(1, width / 2), Math.max(1, height / 2), false);
            farBloom = prepareTarget(farBloom, farHorizontal.width, farHorizontal.height, false);

            emission.setClearColor(0, 0, 0, 0);
            emission.clear(Minecraft.ON_OSX);
            // 从主场景复制深度，挡在光源前的实体和方块也挡住泛光的发光源。
            GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, main.frameBufferId);
            GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, emission.frameBufferId);
            GlStateManager._glBlitFrameBuffer(0, 0, main.width, main.height, 0, 0, width, height,
                    GL30.GL_DEPTH_BUFFER_BIT, GL30.GL_NEAREST);
            emission.bindWrite(true);
            drawEmission.run();

            // 半分辨率产生贴近光源的光晕，四分之一分辨率产生更宽、更柔的外围。
            RenderSystem.disableDepthTest();
            RenderSystem.depthMask(false);
            blur(emission, horizontal, 1, 0);
            blur(horizontal, nearBloom, 0, 1);
            blur(nearBloom, farHorizontal, 2, 0);
            blur(farHorizontal, farBloom, 0, 2);

            main.bindWrite(true);
            bloomShader.setSampler("Source", nearBloom.getColorTextureId());
            bloomShader.setSampler("WideBloom", farBloom.getColorTextureId());
            bloomShader.safeGetUniform("Direction").set(0.0F, 0.0F);
            bloomShader.apply();
            RenderSystem.enableBlend();
            RenderSystem.blendFuncSeparate(GL30.GL_ONE, GL30.GL_ONE, GL30.GL_ZERO, GL30.GL_ONE);
            drawScreen();
        } finally {
            if (bloomShader != null) bloomShader.clear();
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableBlend();
            RenderSystem.depthMask(true);
            RenderSystem.enableDepthTest();
            Minecraft.getInstance().getMainRenderTarget().bindWrite(true);
        }
    }

    static TextureTarget prepareTarget(TextureTarget target, int width, int height, boolean depth) {
        if (target == null) target = new TextureTarget(width, height, depth, Minecraft.ON_OSX);
        else if (target.width != width || target.height != height)
            target.resize(width, height, Minecraft.ON_OSX);
        else return target;
        target.setFilterMode(GL30.GL_LINEAR);
        return target;
    }

    private static void blur(TextureTarget source, TextureTarget destination, float x, float y) {
        destination.bindWrite(true);
        bloomShader.setSampler("Source", source.getColorTextureId());
        bloomShader.setSampler("WideBloom", source.getColorTextureId());
        bloomShader.safeGetUniform("Direction").set(x / source.width, y / source.height);
        bloomShader.apply();
        RenderSystem.disableBlend();
        drawScreen();
    }

    static void drawScreen() {
        var quad = Tesselator.getInstance().getBuilder();
        quad.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
        quad.vertex(0, 0, 0).endVertex();
        quad.vertex(1, 0, 0).endVertex();
        quad.vertex(1, 1, 0).endVertex();
        quad.vertex(0, 1, 0).endVertex();
        BufferUploader.draw(quad.end());
    }

}
