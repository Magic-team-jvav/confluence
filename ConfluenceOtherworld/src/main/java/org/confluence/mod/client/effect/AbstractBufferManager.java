package org.confluence.mod.client.effect;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;

/// 管理可重复绘制的顶点缓冲。几何变化时重建，矩阵、着色器与渲染状态由调用方决定。
public abstract class AbstractBufferManager implements AutoCloseable {
    private final VertexFormat.Mode mode;
    private final VertexFormat format;
    private final VertexBuffer.Usage usage;
    private @Nullable VertexBuffer vertexBuffer;

    protected AbstractBufferManager(VertexFormat.Mode mode, VertexFormat format, VertexBuffer.Usage usage) {
        this.mode = mode;
        this.format = format;
        this.usage = usage;
    }

    @Override
    public final void close() {
        if (vertexBuffer != null) {
            vertexBuffer.close();
            this.vertexBuffer = null;
        }
    }

    /// 在渲染线程重建。空网格清除上次的绘制内容。
    protected final void rebuild(Consumer<BufferBuilder> writer) {
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(mode, format);
        writer.accept(buffer);
        BufferBuilder.RenderedBuffer mesh = buffer.endOrDiscardIfEmpty();
        if (mesh == null) {
            close();
            return;
        }

        if (vertexBuffer == null) this.vertexBuffer = new VertexBuffer(usage);
        try {
            vertexBuffer.bind();
            vertexBuffer.upload(mesh);
        } catch (RuntimeException | Error exception) {
            close();
            throw exception;
        } finally {
            VertexBuffer.unbind();
        }
    }

    /// 仅在有几何数据时调用，回调期间缓冲已绑定。
    public final void draw(Consumer<VertexBuffer> action) {
        if (vertexBuffer == null) return;
        vertexBuffer.bind();
        try {
            action.accept(vertexBuffer);
        } finally {
            VertexBuffer.unbind();
        }
    }

    /// 在渲染线程一次性上传。构建结束后不保留写入器捕获的模型、姿态或临时顶点。
    public static final class StaticMesh extends AbstractBufferManager {
        public StaticMesh(VertexFormat.Mode mode, VertexFormat format, Consumer<BufferBuilder> writer) {
            super(mode, format, VertexBuffer.Usage.STATIC);
            rebuild(writer);
        }
    }
}
