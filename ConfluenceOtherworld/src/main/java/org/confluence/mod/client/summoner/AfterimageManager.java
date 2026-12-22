package org.confluence.mod.client.summoner;

import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.system.MemoryUtil;

import java.util.*;
import java.util.function.Consumer;

public final class AfterimageManager {

    private static final List<Image> IMAGES = new ArrayList<>();
    /// 只保存当前连续运动段的最后一个等距采样点。
    private static final Map<Entity, Sample> LAST_SAMPLE = new WeakHashMap<>();
    private static final Map<RenderType, BufferBuilder> MEMORY = new IdentityHashMap<>();
    private static final Matrix4f INVERSE_POSE = new Matrix4f();
    private static final Matrix3f INVERSE_NORMAL = new Matrix3f();
    private static RenderContext<?> context;
    private static Vec3 cameraPosition;
    private static double time;
    private static boolean recording;
    private static boolean capturing;

    private AfterimageManager() {
    }

    static RenderContext<?> setContext(RenderContext<?> value) {
        RenderContext<?> previous = context;
        context = value;
        return previous;
    }

    public static void renderModel(PoseStack poseStack, MultiBufferSource original, float alpha, Consumer<MultiBufferSource> draw) {
        RenderContext<?> current = context;
        AfterimageContext settings = current == null ? null : current.afterimage;
        if (settings == null || !recording || !canCapture(settings)) {
            WholeModelTransparency.render(poseStack, original, alpha, draw);
            return;
        }

        Vec3 position = current.visualNode.pos();
        Matrix4f toWorld = new Matrix4f().translation((float) (cameraPosition.x - position.x),
                (float) (cameraPosition.y - position.y), (float) (cameraPosition.z - position.z)).mul(INVERSE_POSE);
        WholeModelTransparency.render(poseStack, original, alpha, source -> {
            List<Mesh> meshes = capture(source, null, draw, toWorld, INVERSE_NORMAL);
            if (!meshes.isEmpty())
                IMAGES.add(new Image(new Sample(position, time), meshes, settings, null));
        });
    }

    private static boolean canCapture(AfterimageContext settings) {
        return settings.lifetime > 0 && settings.alpha > 0 && settings.color.getAlphaFloat() > 0
                && !capturing && !AttachmentEntityRenderDispatcher.isShadowPass();
    }

    /// @param spacing 相邻采样点的距离，单位为格
    /// @param count   同一实体保留的最大残影数
    public record Trail(double spacing, int count) {
        public Trail {
            if (!Double.isFinite(spacing) || spacing <= 0 || count < 1)
                throw new IllegalArgumentException("Invalid trail");
        }

        /// 在两次绘制间跨过多个间距时，沿实际位移补齐采样点并插值出生时间。
        /// 保留不足一个间距的余量，避免帧率改变残影密度。
        List<Sample> samples(@Nullable Sample last, Sample current) {
            if (last == null) return List.of(current);
            double distance = last.position.distanceTo(current.position);
            if (distance > spacing * count) return List.of(current);
            int steps = (int) (distance / spacing);
            if (steps == 0) return List.of();
            List<Sample> result = new ArrayList<>(steps);
            for (int i = 1; i <= steps; i++) {
                double progress = i * spacing / distance;
                result.add(new Sample(last.position.lerp(current.position, progress),
                        last.born + (current.born - last.born) * progress));
            }
            return result;
        }
    }

    record Sample(Vec3 position, double born) {}

    /// @param entity      正在绘制的实体
    /// @param enabled     当前是否处于产生残影的动作中
    /// @param trail       路径采样参数
    /// @param partialTick 当前游戏刻的插值进度
    public static boolean shouldCapture(Entity entity, boolean enabled, Trail trail, float partialTick) {
        if (capturing || AttachmentEntityRenderDispatcher.isShadowPass()) return false;
        if (!enabled || !entity.isAlive() || entity.isInvisible() || entity.level().getEntity(entity.getId()) != entity) {
            LAST_SAMPLE.remove(entity);
            return false;
        }
        Sample last = LAST_SAMPLE.get(entity);
        return last == null || last.position.distanceToSqr(entity.getPosition(partialTick)) >= trail.spacing * trail.spacing;
    }

    /// 实体在 AFTER_ENTITIES 之前绘制，使用本体入口的逆矩阵去除镜头变换。
    ///
    /// @param entity      产生残影的实体
    /// @param poses       应用模型变换前的矩阵栈
    /// @param original    本体使用的缓冲源
    /// @param body        仅记录本体材质，排除名称、拴绳等附加绘制
    /// @param partialTick 当前游戏刻的插值进度
    /// @param trail       路径采样参数
    /// @param settings    采样时的残影外观
    /// @param draw        本体绘制回调
    public static void renderEntity(Entity entity, PoseStack poses, MultiBufferSource original, @Nullable RenderType body,
                                    float partialTick, Trail trail, AfterimageContext settings, Consumer<MultiBufferSource> draw) {
        if (body == null || !canCapture(settings)) {
            draw.accept(original);
            return;
        }
        List<Mesh> meshes = capture(original, body, draw, new Matrix4f(poses.last().pose()).invert(),
                new Matrix3f(poses.last().normal()).invert());
        if (meshes.isEmpty()) return;

        Sample current = new Sample(entity.getPosition(partialTick), entity.level().getGameTime() + (double) partialTick);
        Sample last = LAST_SAMPLE.get(entity);
        if (last != null && current.born - last.born >= settings.lifetime) last = null;
        List<Sample> samples = trail.samples(last, current);
        if (samples.isEmpty()) return;
        LAST_SAMPLE.put(entity, samples.get(samples.size() - 1));

        // 只淘汰该实体最早的残影。补点共享本次不可变的网格，不重复运行动画。
        int keep = trail.count - samples.size();
        var previous = IMAGES.listIterator(IMAGES.size());
        while (previous.hasPrevious()) {
            if (previous.previous().owner == entity && keep-- <= 0) previous.remove();
        }
        for (Sample sample : samples) IMAGES.add(new Image(sample, meshes, settings, entity));
    }

    /// 在原绘制过程中复制顶点，保存相对于世界锚点的网格，回放时无需再次运行动画。
    private static List<Mesh> capture(MultiBufferSource source, @Nullable RenderType body, Consumer<MultiBufferSource> draw,
                                      Matrix4f toWorld, Matrix3f normal) {
        Capture capture = new Capture(source, body);
        capturing = true;
        try {
            draw.accept(capture);
            List<Mesh> meshes = new ArrayList<>(capture.builders.size());
            for (var entry : capture.builders.entrySet()) {
                BufferBuilder.RenderedBuffer mesh = entry.getValue().endOrDiscardIfEmpty();
                if (mesh == null) continue;
                try {
                    transform(mesh, toWorld, normal);
                    byte[] data = new byte[mesh.vertexBuffer().remaining()];
                    mesh.vertexBuffer().get(data);
                    meshes.add(new Mesh(entry.getKey(), mesh.drawState(), data));
                } finally {
                    mesh.release();
                }
            }
            return meshes;
        } finally {
            capturing = false;
        }
    }

    public static void render(ClientLevel level, Camera camera, PoseStack poseStack, float partialTick) {
        if (!AttachmentEntityRenderDispatcher.isShadowPass()) {
            double frameTime = level.getGameTime() + (double) partialTick;
            recording = cameraPosition == null || frameTime != time;
            cameraPosition = camera.getPosition();
            time = frameTime;
            INVERSE_POSE.set(poseStack.last().pose()).invert();
            INVERSE_NORMAL.set(poseStack.last().normal()).invert();
            var images = IMAGES.iterator();
            while (images.hasNext()) {
                Image image = images.next();
                double age = time - image.born;
                if (age >= image.lifetime || image.owner != null && (image.owner.isRemoved() || image.owner.level() != level)) {
                    images.remove();
                    continue;
                }
                if (age <= 0 || image.owner != null && image.owner.isInvisible()) continue;
                float progress = (float) (age / image.lifetime);
                float alpha = image.alpha * (1f - progress);
                poseStack.pushPose();
                try {
                    poseStack.translate(image.position.x - cameraPosition.x, image.position.y - cameraPosition.y, image.position.z - cameraPosition.z);
                    switch (image.fade) {
                        case LINEAR_SHRINK -> {
                            float scale = 0.97f - 0.02f * progress;
                            poseStack.scale(scale, scale, scale);
                        }
                        case QUADRATIC -> alpha *= 1f - progress;
                    }
                    WholeModelTransparency.renderAfterimage(poseStack, image.meshes, alpha, image.color);
                } finally {
                    poseStack.popPose();
                }
            }
        }
    }

    static void transform(BufferBuilder.RenderedBuffer mesh, Matrix4f pose, Matrix3f normal) {
        var state = mesh.drawState();
        var format = state.format();
        long address = MemoryUtil.memAddress(mesh.vertexBuffer());
        int positionOffset = WholeModelTransparency.offset(format, VertexFormatElement.Usage.POSITION);
        int normalOffset = WholeModelTransparency.offset(format, VertexFormatElement.Usage.NORMAL);
        Vector3f value = new Vector3f();
        for (int i = 0; i < state.vertexCount(); i++) {
            long p = address + positionOffset;
            pose.transformPosition(MemoryUtil.memGetFloat(p), MemoryUtil.memGetFloat(p + 4), MemoryUtil.memGetFloat(p + 8), value);
            MemoryUtil.memPutFloat(p, value.x);
            MemoryUtil.memPutFloat(p + 4, value.y);
            MemoryUtil.memPutFloat(p + 8, value.z);
            if (normalOffset >= 0) {
                long n = address + normalOffset;
                normal.transform(MemoryUtil.memGetByte(n) / 127f, MemoryUtil.memGetByte(n + 1) / 127f, MemoryUtil.memGetByte(n + 2) / 127f, value);
                MemoryUtil.memPutByte(n, (byte) Mth.clamp(Math.round(value.x * 127), -127, 127));
                MemoryUtil.memPutByte(n + 1, (byte) Mth.clamp(Math.round(value.y * 127), -127, 127));
                MemoryUtil.memPutByte(n + 2, (byte) Mth.clamp(Math.round(value.z * 127), -127, 127));
            }
            address += format.getVertexSize();
        }
    }

    public static void close() {
        IMAGES.clear();
        LAST_SAMPLE.clear();
        MEMORY.values().forEach(WholeModelTransparency::release);
        MEMORY.clear();
        context = null;
        cameraPosition = null;
        recording = false;
        capturing = false;
    }

    record Mesh(RenderType type, BufferBuilder.DrawState state, byte[] vertices) {
    }

    private record Image(Vec3 position, List<Mesh> meshes, int color, float alpha, int lifetime,
                         double born,
                         AfterimageContext.Fade fade, @Nullable Entity owner) {
        private Image(Sample sample, List<Mesh> meshes, AfterimageContext settings, @Nullable Entity owner) {
            this(sample.position, meshes, settings.color.argbInt(), settings.alpha * settings.color.getAlphaFloat(),
                    settings.lifetime, sample.born, settings.fade, owner);
        }
    }

    private static class Capture implements MultiBufferSource {
        final MultiBufferSource original;
        final @Nullable RenderType body;
        final Map<RenderType, BufferBuilder> builders = new LinkedHashMap<>();

        Capture(MultiBufferSource original, @Nullable RenderType body) {
            this.body = body;
            this.original = original;
        }

        @Override
        public @NotNull VertexConsumer getBuffer(@NotNull RenderType type) {
            if (body != null && type != body) return original.getBuffer(type);
            BufferBuilder builder = builders.computeIfAbsent(type, key -> {
                BufferBuilder memory = MEMORY.computeIfAbsent(key, ignored -> new BufferBuilder(Math.max(16384, key.bufferSize())));
                memory.begin(key.mode(), key.format());
                return memory;
            });
            return VertexMultiConsumer.create(original.getBuffer(type), builder);
        }
    }
}
