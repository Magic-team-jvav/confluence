package org.confluence.mod.client.effect;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/// 保留贴图明度和透明度，用原版实体顶点色承载空间渐变，不依赖自定义着色器。
public final class DivaSlimeVertexConsumer implements VertexConsumer {
    private final VertexConsumer delegate;
    private final Matrix4f localTransform;
    private final float time;
    private final Vector3f position = new Vector3f();
    private int tint = 0xFFFFFF;

    public DivaSlimeVertexConsumer(VertexConsumer delegate, Matrix4f localTransform, float time) {
        this.delegate = delegate;
        this.localTransform = localTransform;
        this.time = time;
    }

    @Override
    public VertexConsumer addVertex(float x, float y, float z) {
        localTransform.transformPosition(position.set(x, y, z));
        float hue = time + position.y * 0.65F + position.x * 0.25F;
        tint = Mth.hsvToRgb(hue - Mth.floor(hue), 0.60F, 1.0F);
        delegate.addVertex(x, y, z);
        return this;
    }

    @Override
    public VertexConsumer setColor(int red, int green, int blue, int alpha) {
        delegate.setColor(red * (tint >> 16 & 255) / 255, green * (tint >> 8 & 255) / 255,
                blue * (tint & 255) / 255, alpha);
        return this;
    }

    @Override
    public VertexConsumer setUv(float u, float v) {
        delegate.setUv(u, v);
        return this;
    }

    @Override
    public VertexConsumer setUv1(int u, int v) {
        delegate.setUv1(u, v);
        return this;
    }

    @Override
    public VertexConsumer setUv2(int u, int v) {
        delegate.setUv2(u, v);
        return this;
    }

    @Override
    public VertexConsumer setNormal(float x, float y, float z) {
        delegate.setNormal(x, y, z);
        return this;
    }
}
