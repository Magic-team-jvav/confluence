package org.confluence.mod.client.renderer.entity;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.confluence.mod.client.effect.ModRenderTypes;
import org.confluence.mod.client.summoner.AttachmentEntityRenderDispatcher;
import org.confluence.mod.common.entity.projectile.PrimeSkillProjectile;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL30;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.WeakHashMap;

public final class PrimeVortexRenderer {
    // 与 prime_vortex.fsh 的代理面坐标一致，遮挡核心时只绘制核心附近。
    static final float DISK_EXTENT = 4.8F;

    /// 镜头进入黑核半径的 1.25 倍以内时，场景开始弯曲。
    private static final double INTERIOR_RANGE = 1.25;
    /// 以屏幕短边为单位，准星周围保留清晰视野，外围逐渐压暗。
    private static final float CLEAR_RADIUS = 0.155F;
    private static final float DARKEN_RADIUS = 0.72F;
    private static final float EDGE_DARKNESS = 0.44F;
    /// 从黑核边缘到球心的弯曲系数。
    private static final float MIN_BEND = 3.5F;
    private static final float MAX_BEND = 8.0F;

    /// 变色和还原各用 6 刻。第二圈扫完后停止全屏绘制。
    private static final int WAVE_TICKS = 6;
    private static final WaveOrigin CENTER = new WaveOrigin(0.5F, 0.5F, 0, 0);
    private static final Map<PrimeSkillProjectile, WaveOrigin> waves = new WeakHashMap<>();
    private static final Map<PrimeSkillProjectile, BloomDraw> bloomDraws = new LinkedHashMap<>();
    private static final Matrix4f bloomView = new Matrix4f();
    private static final Matrix4f bloomProjection = new Matrix4f();
    private static TextureTarget scene;
    private static TextureTarget emission;
    private static TextureTarget horizontal;
    private static TextureTarget nearBloom;
    private static TextureTarget farHorizontal;
    private static TextureTarget farBloom;
    private static ShaderInstance bloomShader;
    private static ShaderInstance timeStopShader;

    private PrimeVortexRenderer() {}

    public static void setBloomShader(ShaderInstance shader) {
        bloomShader = shader;
    }

    public static void setTimeStopShader(ShaderInstance shader) {
        timeStopShader = shader;
    }

    /// 在世界绘制结束后处理画面，物品栏、血条和菜单保留原色。
    public static void renderEffects(RenderLevelStageEvent event) {
        renderBloom();
        Minecraft mc = Minecraft.getInstance();
        if (timeStopShader == null || mc.level == null || mc.player == null) return;
        double radius = PrimeSkillProjectile.TIME_STOP_RADIUS;
        float partial = event.getPartialTick();
        var eye = mc.player.getEyePosition(partial);
        var camera = event.getCamera().getPosition();
        // 第三人称下玩家和镜头可能分处黑核内外，近景效果只取决于镜头。
        Vector3f interior = new Vector3f();
        for (var hole : mc.level.getEntitiesOfClass(PrimeSkillProjectile.class, new AABB(camera, camera).inflate(6))) {
            double core = PrimeSkillProjectileRenderer.visualRadius(hole, partial) * PrimeSkillProjectileRenderer.CORE_RATIO;
            if (core <= 0) continue;
            var offset = hole.getPosition(partial).subtract(camera).scale(1 / core);
            // 牵引对准身体中心，第一人称视点比它高。只在镜头进入黑核后补偿这段高度。
            double distance = offset.length();
            if (!event.getCamera().isDetached() && event.getCamera().getEntity() == mc.player && distance < 1) {
                var body = mc.player.getPosition(partial).add(0, mc.player.getBbHeight() * 0.5, 0);
                var bodyOffset = hole.getPosition(partial).subtract(body).scale(1 / core);
                double weight = Mth.clamp((1 - distance) * 2, 0, 1);
                double bodyDistance = bodyOffset.length();
                // 视点和身体中心等距时平滑交接，避免转头时扭曲中心跳动。
                double blend = Mth.clamp((distance - bodyDistance) * 4, 0, 1);
                double correction = weight * weight * (3 - 2 * weight) * blend * blend * (3 - 2 * blend);
                offset = offset.lerp(bodyOffset, correction);
                distance = Mth.lerp(correction, distance, bodyDistance);
            }
            float depth = Mth.clamp((float) (1 - distance / INTERIOR_RANGE), 0, 1);
            float strength = depth * depth * (3 - 2 * depth) * hole.settings().distortion();
            if (strength <= interior.z) continue;
            // 镜头靠近球心时偏移连续归零，穿过球心也不会突然翻转方向。
            Vector3f local = event.getCamera().rotation().transformInverse(offset.toVector3f());
            interior.set(local.x, local.y, strength);
        }
        for (var shot : mc.level.getEntitiesOfClass(PrimeSkillProjectile.class, mc.player.getBoundingBox().inflate(radius),
                hole -> hole.kind() == PrimeSkillProjectile.Kind.SPLIT_SINGULARITY && hole.distanceToSqr(eye) <= radius * radius)) {
            WaveOrigin origin = waves.get(shot);
            if (origin == null) {
                // 两次扩散共用起始帧的圆心，移动镜头不会把已经扫过的区域拖回来。
                var relative = shot.getPosition(partial).subtract(event.getCamera().getPosition());
                Vector4f clip = new Vector4f(relative.toVector3f(), 1).mul(event.getPoseStack().last().pose()).mul(event.getProjectionMatrix());
                float x = 0.5F;
                float y = 0.5F;
                if (relative.lengthSqr() > shot.coreRadius() * shot.coreRadius()
                        && clip.w > 0 && Math.abs(clip.x) < clip.w && Math.abs(clip.y) < clip.w) {
                    x += clip.x / clip.w * 0.5F;
                    y += clip.y / clip.w * 0.5F;
                }
                origin = new WaveOrigin(x, y, shot.tickCount, partial);
                waves.put(shot, origin);
            }
            float progress = (shot.tickCount - origin.tick() + partial - origin.partial()) / WAVE_TICKS;
            if (progress >= 2) continue;
            renderTimeStop(mc.getMainRenderTarget(), origin, progress, interior);
            return;
        }
        if (interior.z > 0) renderTimeStop(mc.getMainRenderTarget(), CENTER, 2, interior);
    }

    static void draw(PrimeSkillProjectile vortex, PoseStack pose, MultiBufferSource buffers, float radius, float opening, float implosion) {
        if (AttachmentEntityRenderDispatcher.isShadowPass()) return;
        // 每帧只在首颗黑洞写深度之前复制一次，避免读写同一帧缓冲。
        if (bloomDraws.isEmpty()) {
            RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
            int read = GL30.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
            int draw = GL30.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
            try {
                scene = prepareTarget(scene, main.width, main.height, true);
                GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, main.frameBufferId);
                GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, scene.frameBufferId);
                GlStateManager._glBlitFrameBuffer(0, 0, main.width, main.height, 0, 0, main.width, main.height,
                        GL30.GL_COLOR_BUFFER_BIT | GL30.GL_DEPTH_BUFFER_BIT, GL30.GL_NEAREST);
            } finally {
                GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, read);
                GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, draw);
            }
            ModRenderTypes.bindVortexScene(scene.getColorTextureId(), scene.getDepthTextureId());
        }
        boolean split = opening > 0;
        pose.pushPose();
        pose.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
        // 盘面固定在世界坐标中，绕到侧面或上方时能看到不同的盘面厚度。
        Vector3f normal = new Vector3f(0.12F, 1.0F, 0.22F).normalize();
        Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation().transformInverse(normal);
        // 切缝愈合后复用透明度传递坍缩进度，泛光重绘也使用同一份顶点数据。
        int color = net.minecraft.util.FastColor.ARGB32.color(Math.round((split ? opening : implosion) * 255), Math.round((normal.x + 1) * 127.5F),
                Math.round((normal.y + 1) * 127.5F), Math.round((normal.z + 1) * 127.5F));
        Matrix4f matrix = pose.last().pose();
        float pass = split ? 16 : 0;
        float coreRadius = radius * PrimeSkillProjectile.CORE_EXTENT;
        drawRect(matrix, buffers.getBuffer(ModRenderTypes.PRIME_VORTEX_CORE), coreRadius, coreRadius, pass + 2, color);
        drawQuad(matrix, buffers.getBuffer(ModRenderTypes.PRIME_VORTEX), radius, pass, color);
        bloomDraws.put(vortex, new BloomDraw(new Matrix4f(matrix), radius, color, split));
        // AFTER_LEVEL 已弹出世界视图矩阵，泛光重绘必须沿用实体绘制时的相机。
        bloomView.set(RenderSystem.getModelViewMatrix());
        bloomProjection.set(RenderSystem.getProjectionMatrix());
        pose.popPose();
    }

    static void drawShockwave(PoseStack pose, MultiBufferSource buffers, float progress, float projectionScale) {
        pose.pushPose();
        // 与吸积盘共用世界法线，冲击波沿盘面向外扩张。
        pose.mulPose(new org.joml.Quaternionf().rotationTo(0, 0, 1, 0.12F, 1.0F, 0.22F));
        float extent = (3.5F + 20.5F * (1 - (1 - progress) * (1 - progress))) * projectionScale;
        float fade = 1 - progress;
        int color = net.minecraft.util.FastColor.ARGB32.color(Math.round(255 * fade * fade), 128, 255, 128);
        drawRect(pose.last().pose(), buffers.getBuffer(ModRenderTypes.PRIME_VORTEX), extent, extent, 32, color);
        pose.popPose();
    }

    private static void renderBloom() {
        if (bloomDraws.isEmpty()) return;
        try {
            if (bloomShader == null || AttachmentEntityRenderDispatcher.isShadowPass()) return;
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
            // 从主场景复制深度，挡在黑洞前的实体和方块也挡住泛光的发光源。
            GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, main.frameBufferId);
            GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, emission.frameBufferId);
            GlStateManager._glBlitFrameBuffer(0, 0, main.width, main.height, 0, 0, width, height,
                    GL30.GL_DEPTH_BUFFER_BIT, GL30.GL_NEAREST);
            emission.bindWrite(true);
            renderEmission();

            // 半分辨率产生贴近盘面的光晕，四分之一分辨率产生更宽、更柔的外围。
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
            bloomDraws.clear();
            if (bloomShader != null) bloomShader.clear();
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableBlend();
            RenderSystem.depthMask(true);
            RenderSystem.enableDepthTest();
            Minecraft.getInstance().getMainRenderTarget().bindWrite(true);
        }
    }

    private static void renderTimeStop(RenderTarget main, WaveOrigin origin, float progress, Vector3f interior) {
        try {
            scene = prepareTarget(scene, main.width, main.height, true);
            GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, main.frameBufferId);
            GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, scene.frameBufferId);
            GlStateManager._glBlitFrameBuffer(0, 0, main.width, main.height, 0, 0, main.width, main.height,
                    GL30.GL_COLOR_BUFFER_BIT, GL30.GL_NEAREST);
            main.bindWrite(true);
            RenderSystem.disableDepthTest();
            RenderSystem.depthMask(false);
            timeStopShader.setSampler("Source", scene.getColorTextureId());
            timeStopShader.safeGetUniform("Wave").set(origin.x(), origin.y(), progress);
            timeStopShader.safeGetUniform("Interior").set(interior.x, interior.y, interior.z);
            timeStopShader.safeGetUniform("Lens").set(CLEAR_RADIUS, DARKEN_RADIUS, EDGE_DARKNESS);
            timeStopShader.safeGetUniform("Bend").set(MIN_BEND, MAX_BEND);
            timeStopShader.apply();
            RenderSystem.disableBlend();
            drawScreen();
        } finally {
            timeStopShader.clear();
            RenderSystem.depthMask(true);
            RenderSystem.enableDepthTest();
            main.bindWrite(true);
        }
    }

    private static void renderEmission() {
        Matrix4f previousProjection = new Matrix4f(RenderSystem.getProjectionMatrix());
        VertexSorting sorting = RenderSystem.getVertexSorting();
        var view = RenderSystem.getModelViewStack();
        view.pushPose();
        view.last().pose().set(bloomView);
        RenderSystem.applyModelViewMatrix();
        RenderSystem.setProjectionMatrix(bloomProjection, sorting);
        try {
            var vertices = Tesselator.getInstance().getBuilder();
            vertices.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            for (var entry : bloomDraws.entrySet()) {
                if (entry.getKey().isRemoved()) continue;
                BloomDraw draw = entry.getValue();
                drawQuad(draw.matrix(), vertices, draw.radius(), draw.split() ? 24 : 8, draw.color());
            }
            ModRenderTypes.PRIME_VORTEX.end(vertices, sorting);
        } finally {
            view.popPose();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.setProjectionMatrix(previousProjection, sorting);
        }
    }

    private static TextureTarget prepareTarget(TextureTarget target, int width, int height, boolean depth) {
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

    private static void drawScreen() {
        var quad = Tesselator.getInstance().getBuilder();
        quad.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
        quad.vertex(0, 0, 0).endVertex();
        quad.vertex(1, 0, 0).endVertex();
        quad.vertex(1, 1, 0).endVertex();
        quad.vertex(0, 1, 0).endVertex();
        BufferUploader.draw(quad.end());
    }

    private static void drawQuad(Matrix4f matrix, VertexConsumer vertices, float radius, float uOffset, int color) {
        float extent = radius * DISK_EXTENT;
        drawRect(matrix, vertices, extent, extent, uOffset, color);
    }

    private static void drawRect(Matrix4f matrix, VertexConsumer vertices, float w, float height, float uOffset, int color) {
        vertices.vertex(matrix, -w, -height, 0).uv(uOffset, 0).color(color).endVertex();
        vertices.vertex(matrix, w, -height, 0).uv(uOffset + 1, 0).color(color).endVertex();
        vertices.vertex(matrix, w, height, 0).uv(uOffset + 1, 1).color(color).endVertex();
        vertices.vertex(matrix, -w, height, 0).uv(uOffset, 1).color(color).endVertex();
    }

    private record BloomDraw(Matrix4f matrix, float radius, int color, boolean split) {}

    private record WaveOrigin(float x, float y, int tick, float partial) {}
}
