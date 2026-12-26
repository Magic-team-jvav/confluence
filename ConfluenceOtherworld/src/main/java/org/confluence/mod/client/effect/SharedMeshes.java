package org.confluence.mod.client.effect;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.confluence.mod.client.effect.AbstractBufferManager.StaticMesh;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

/// 共享固定几何。首次绘制时才占用显存，分辨率、相机和纹理变化不需要重建。
public final class SharedMeshes {
    private static @Nullable StaticMesh screen;
    private static @Nullable StaticMesh skyCube;

    private SharedMeshes() {}

    /// 全屏后处理使用 0 到 1 的顶点坐标，调用方负责绑定渲染目标和应用着色器。
    public static void drawScreen() {
        if (screen == null) {
            screen = new StaticMesh(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION, builder -> {
                builder.vertex(0, 0, 0).endVertex();
                builder.vertex(1, 0, 0).endVertex();
                builder.vertex(1, 1, 0).endVertex();
                builder.vertex(0, 1, 0).endVertex();
            });
        }
        screen.draw(VertexBuffer::draw);
    }

    /// 天空盒共用单位立方体，半边长以格为单位。切换群系时两次绘制分别传入纹理和淡入淡出系数。
    public static void drawSkyCube(RenderLevelStageEvent event, ResourceLocation texture, float alpha, float halfSize) {
        if (alpha <= 0) return;
        if (skyCube == null) {
            skyCube = new StaticMesh(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR, SharedMeshes::buildSkyCube);
        }

        Matrix4f modelView = new Matrix4f(RenderSystem.getModelViewMatrix()).rotate(event.getPoseStack().last().pose().getUnnormalizedRotation(new Quaternionf())).scale(halfSize);
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, texture);
        float[] color = RenderSystem.getShaderColor();
        float originalAlpha = color[3];
        RenderSystem.setShaderColor(color[0], color[1], color[2], originalAlpha * alpha);
        try {
            skyCube.draw(buffer -> buffer.drawWithShader(modelView, RenderSystem.getProjectionMatrix(), GameRenderer.getPositionTexColorShader()));
        } finally {
            RenderSystem.setShaderColor(color[0], color[1], color[2], originalAlpha);
        }
    }

    public static void clear() {
        if (screen != null) {
            screen.close();
            screen = null;
        }
        if (skyCube != null) {
            skyCube.close();
            skyCube = null;
        }
    }

    private static void buildSkyCube(BufferBuilder builder) {
        // 3 × 2 图集，上排为顶、底、后，下排为左、前、右。
        face(builder, 0, 0, -1, 1, -1, 1, 1, -1, 1, 1, 1, -1, 1, 1);
        face(builder, 1, 0, -1, -1, 1, 1, -1, 1, 1, -1, -1, -1, -1, -1);
        face(builder, 2, 0, 1, -1, -1, -1, -1, -1, -1, 1, -1, 1, 1, -1);
        face(builder, 0, 1, -1, -1, -1, -1, -1, 1, -1, 1, 1, -1, 1, -1);
        face(builder, 1, 1, -1, -1, 1, 1, -1, 1, 1, 1, 1, -1, 1, 1);
        face(builder, 2, 1, 1, -1, 1, 1, -1, -1, 1, 1, -1, 1, 1, 1);
    }

    private static void face(
            BufferBuilder builder, int column, int row,
            float x0, float y0, float z0, float x1, float y1, float z1,
            float x2, float y2, float z2, float x3, float y3, float z3
    ) {
        float u0 = column / 3.0F;
        float u1 = (column + 1) / 3.0F;
        float v0 = row / 2.0F;
        float v1 = (row + 1) / 2.0F;
        builder.vertex(x0, y0, z0).uv(u0, v0).color(255, 255, 255, 255).endVertex();
        builder.vertex(x1, y1, z1).uv(u1, v0).color(255, 255, 255, 255).endVertex();
        builder.vertex(x2, y2, z2).uv(u1, v1).color(255, 255, 255, 255).endVertex();
        builder.vertex(x3, y3, z3).uv(u0, v1).color(255, 255, 255, 255).endVertex();
    }
}
