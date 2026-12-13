package org.confluence.mod.client.renderer.entity;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.fml.ModList;
import org.confluence.mod.client.effect.CameraShake;
import org.confluence.mod.client.effect.ModRenderTypes;
import org.confluence.mod.client.summoner.AttachmentEntityRenderDispatcher;
import org.confluence.mod.common.entity.projectile.PrimeVortexProjectile;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL30;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

public final class PrimeVortexRenderer {
    // 与 prime_vortex.fsh 的代理面坐标一致，遮挡核心时只绘制核心附近。
    static final float DISK_EXTENT = 4.8F;
    static final Vec3 DISK_NORMAL = new Vec3(0.12, 1, 0.22).normalize();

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
    private static final @Nullable MethodHandle SHADER_PACK_QUERY = shaderPackQuery();
    private static final WaveOrigin CENTER = new WaveOrigin(0.5F, 0.5F, 0, 0);
    private static final Map<PrimeVortexProjectile, WaveOrigin> waves = new WeakHashMap<>();
    private static final Map<PrimeVortexProjectile, VortexDraw> draws = new LinkedHashMap<>();
    private static final Matrix4f worldView = new Matrix4f();
    private static final Matrix4f worldProjection = new Matrix4f();
    private static final MultiBufferSource.BufferSource deferredBuffers = createDeferredBuffers();
    private static boolean deferred;
    private static @Nullable TextureTarget history;
    private static @Nullable CoreSound rumble;
    private static int nearestId = -1;
    private static boolean inside;
    private static boolean historyReady;
    private static float entryAge;
    private static float orbitAngle;
    private static float orbitStep;
    private static float compression;
    private static float lastFrame;
    private static float lastPulse;
    private static float frameTicks;
    private static TextureTarget scene;
    private static TextureTarget emission;
    private static TextureTarget horizontal;
    private static TextureTarget nearBloom;
    private static TextureTarget farHorizontal;
    private static TextureTarget farBloom;
    private static ShaderInstance bloomShader;
    private static ShaderInstance vortexPostShader;

    private PrimeVortexRenderer() {}

    public static void setBloomShader(ShaderInstance shader) {
        bloomShader = shader;
    }

    public static void setVortexPostShader(ShaderInstance shader) {
        vortexPostShader = shader;
    }

    /// 在世界绘制结束后处理画面，物品栏、血条和菜单保留原色。
    public static void renderEffects(RenderLevelStageEvent event) {
        finishVortices();
        Minecraft mc = Minecraft.getInstance();
        if (vortexPostShader == null || mc.level == null || mc.player == null) return;
        double radius = PrimeVortexProjectile.VORTEX_EFFECT_RADIUS;
        float partial = event.getPartialTick();
        var eye = mc.player.getEyePosition(partial);
        var camera = event.getCamera().getPosition();
        // 第三人称下玩家和镜头可能分处黑核内外，近景效果只取决于镜头。
        Vector3f interior = new Vector3f();
        PrimeVortexProjectile strongest = null;
        double coreDistance = 0;
        for (var hole : mc.level.getEntitiesOfClass(PrimeVortexProjectile.class, new AABB(camera, camera).inflate(6))) {
            if (hole.forming()) continue;
            double core = PrimeVortexProjectileRenderer.visualRadius(hole, partial) * PrimeVortexProjectileRenderer.CORE_RATIO;
            if (core <= 0) continue;
            // 牵引范围在坍缩期间保持不变。用原半径计算镜头深度，压缩到亮点时再淡出。
            float compression = hole.implosionProgress(partial);
            if (compression > 0)
                core = hole.renderRadius() * PrimeVortexProjectileRenderer.CORE_RATIO;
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
            float strength = depth * depth * (3 - 2 * depth) * hole.settings().distortion() * (1 - compression * compression);
            if (strength <= interior.z) continue;
            // 镜头靠近球心时偏移连续归零，穿过球心也不会突然翻转方向。
            Vector3f local = event.getCamera().rotation().transformInverse(offset.toVector3f());
            interior.set(local.x, local.y, strength);
            strongest = hole;
            coreDistance = distance;
        }
        updateInterior(mc, strongest, coreDistance, partial, interior.z);
        var bounds = mc.player.getBoundingBox().inflate(radius);
        var holes = mc.level.getEntitiesOfClass(PrimeVortexProjectile.class, bounds, hole -> hole.distanceToSqr(eye) <= radius * radius);
        boolean finale = prepareCollapse(event, holes, partial);
        for (var shot : holes) {
            if (shot.kind() != PrimeVortexProjectile.Kind.SPLIT_SINGULARITY || shot.implosionAge(partial) > 0)
                continue;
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
            renderVortexPost(mc.getMainRenderTarget(), origin, progress, interior);
            return;
        }
        if (interior.z > 0 || finale)
            renderVortexPost(mc.getMainRenderTarget(), CENTER, 2, interior);
    }

    public static void clearInterior() {
        nearestId = -1;
        inside = false;
        historyReady = false;
        if (rumble != null) {
            rumble.intensity = 0;
            rumble = null;
        }
        if (history != null) {
            history.destroyBuffers();
            history = null;
        }
    }

    static void draw(
            PrimeVortexProjectile vortex, PoseStack pose, MultiBufferSource buffers, float radius, float opening, float implosion, float formation
    ) {
        if (AttachmentEntityRenderDispatcher.isShadowPass()) return;
        // 每帧只在首颗黑洞写深度之前复制一次，避免读写同一帧缓冲。
        if (draws.isEmpty()) {
            deferred = isShaderPackActive();
            if (!deferred) captureScene();
        }
        if (deferred) buffers = deferredBuffers;
        boolean forming = formation < 1;
        pose.pushPose();
        pose.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
        // 盘面固定在世界坐标中，绕到侧面或上方时能看到不同的盘面厚度。
        Vector3f normal = DISK_NORMAL.toVector3f();
        Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation().transformInverse(normal);
        // 成形、劈裂和坍缩共用一个进度通道，泛光重绘沿用同一阶段。
        int color = FastColor.ARGB32.color(
                Math.round((forming ? formation : opening > 0 ? opening : implosion) * 255),
                Math.round((normal.x + 1) * 127.5F), Math.round((normal.y + 1) * 127.5F), Math.round((normal.z + 1) * 127.5F)
        );
        Matrix4f matrix = pose.last().pose();
        float pass = forming ? 4 : opening > 0 ? 16 : 0;
        float coreRadius = radius * PrimeVortexProjectile.CORE_EXTENT;
        drawRect(matrix, buffers.getBuffer(ModRenderTypes.PRIME_VORTEX_CORE), coreRadius, coreRadius, pass + 2, color);
        drawQuad(matrix, buffers.getBuffer(ModRenderTypes.PRIME_VORTEX), radius, pass, color);
        draws.put(vortex, new VortexDraw(new Matrix4f(matrix), radius, color, pass));
        // AFTER_LEVEL 已弹出世界视图矩阵，泛光重绘必须沿用实体绘制时的相机。
        worldView.set(RenderSystem.getModelViewMatrix());
        worldProjection.set(RenderSystem.getProjectionMatrix());
        pose.popPose();
    }

    static void drawShockwave(PoseStack pose, MultiBufferSource buffers, float progress, float projectionScale) {
        if (AttachmentEntityRenderDispatcher.isShadowPass()) return;
        if (isShaderPackActive()) buffers = deferredBuffers;
        pose.pushPose();
        // 与吸积盘共用世界法线，冲击波沿盘面向外扩张。
        pose.mulPose(new Quaternionf().rotationTo(new Vector3f(0, 0, 1), DISK_NORMAL.toVector3f()));
        float extent = (3.5F + 20.5F * (1 - (1 - progress) * (1 - progress))) * projectionScale;
        float fade = 1 - progress;
        int color = FastColor.ARGB32.color(Math.round(255 * fade * fade), 128, 255, 128);
        drawRect(pose.last().pose(), buffers.getBuffer(ModRenderTypes.PRIME_VORTEX), extent, extent, 32, color);
        pose.popPose();
    }

    // Oculus 的不同版本使用过两个 Iris API 包名。只缓存查询方法，光影开关可以在游戏中切换。
    private static @Nullable MethodHandle shaderPackQuery() {
        if (!ModList.get().isLoaded("oculus") && !ModList.get().isLoaded("iris")) return null;
        for (String name : List.of("net.irisshaders.iris.api.v0.IrisApi", "net.coderbot.iris.api.v0.IrisApi")) {
            try {
                Class<?> api = Class.forName(name);
                Object instance = api.getMethod("getInstance").invoke(null);
                return MethodHandles.publicLookup().findVirtual(api, "isShaderPackInUse", MethodType.methodType(boolean.class)).bindTo(instance);
            } catch (ReflectiveOperationException ignored) {
            }
        }
        return null;
    }

    private static boolean isShaderPackActive() {
        if (SHADER_PACK_QUERY == null) return false;
        try {
            return (boolean) SHADER_PACK_QUERY.invokeExact();
        } catch (Throwable e) {
            throw new IllegalStateException("Failed to query Iris shader pack state", e);
        }
    }

    private static MultiBufferSource.BufferSource createDeferredBuffers() {
        var layers = new LinkedHashMap<RenderType, BufferBuilder>();
        layers.put(ModRenderTypes.PRIME_VORTEX_CORE, new BufferBuilder(1024));
        return MultiBufferSource.immediateWithBuffers(layers, new BufferBuilder(4096));
    }

    private static void captureScene() {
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

    private static void finishVortices() {
        if (draws.isEmpty()) return;
        try {
            // Iris 合成世界后再取景，避免把光影的中间纹理当成最终画面。
            if (deferred) {
                Minecraft.getInstance().getMainRenderTarget().bindWrite(true);
                captureScene();
                renderBatch(false);
            }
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
            // 从主场景复制深度，挡在黑洞前的实体和方块也挡住泛光的发光源。
            GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, main.frameBufferId);
            GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, emission.frameBufferId);
            GlStateManager._glBlitFrameBuffer(0, 0, main.width, main.height, 0, 0, width, height,
                    GL30.GL_DEPTH_BUFFER_BIT, GL30.GL_NEAREST);
            emission.bindWrite(true);
            renderBatch(true);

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
            draws.clear();
            if (bloomShader != null) bloomShader.clear();
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableBlend();
            RenderSystem.depthMask(true);
            RenderSystem.enableDepthTest();
            Minecraft.getInstance().getMainRenderTarget().bindWrite(true);
        }
    }

    private static void updateInterior(Minecraft mc, @Nullable PrimeVortexProjectile hole, double distance, float partial, float strength) {
        if (hole == null) {
            if (nearestId != -1) clearInterior();
            return;
        }
        float age = hole.tickCount + partial;
        if (nearestId != hole.getId()) {
            clearInterior();
            nearestId = hole.getId();
            lastFrame = age;
            entryAge = -20;
            orbitAngle = 0;
            compression = hole.implosionProgress(partial);
        }
        if (rumble == null || rumble.isStopped()) {
            rumble = new CoreSound();
            mc.getSoundManager().play(rumble);
        }
        float collapse = hole.implosionProgress(partial);
        rumble.intensity = strength;
        // 出界后留一段缓冲，避免镜头在边界晃动时反复触发入界音效。
        if (distance > 1.12) inside = false;
        if (!inside && distance <= 1) {
            inside = true;
            entryAge = lastPulse = age;
            float power = hole.settings().distortion();
            CameraShake.start(mc.level, mc.player.getEyePosition(), 1, 4, power * 1.35F);
            mc.player.playSound(SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), power * 0.72F, 0.58F);
        } else if (inside && collapse < 0.99F && age - lastPulse >= 9) {
            lastPulse = age;
            CameraShake.start(mc.level, mc.player.getEyePosition(), 1, 9, strength * 0.17F);
        }
        frameTicks = age - lastFrame;
        // 入界后用 0.8 秒减速。按两帧的进度差计算转角，避免帧率改变旋转速度。
        float from = Mth.clamp(1 - (lastFrame - entryAge) / 16, 0, 1);
        float to = Math.max(0, 1 - (age - entryAge) / 16);
        float entry = inside ? 1.15F * (from * from - to * to) : 0;
        orbitStep = entry + 0.006F * frameTicks + 3.2F * (collapse * collapse - compression * compression);
        orbitAngle += orbitStep;
        compression = collapse;
        lastFrame = age;
    }

    /// 爆炸跟随世界坐标。镜头位于黑核内时，冲击波从画面中央向外扫过。
    private static boolean prepareCollapse(RenderLevelStageEvent event, List<PrimeVortexProjectile> holes, float partial) {
        var camera = event.getCamera().getPosition();
        double nearest = Double.MAX_VALUE;
        var finale = vortexPostShader.safeGetUniform("Finale");
        finale.set(0F, 0F, 0F, 0F);
        for (var hole : holes) {
            float age = hole.implosionAge(partial);
            if (age <= 0) continue;
            var relative = hole.getPosition(partial).subtract(camera);
            double distance = relative.length();
            if (distance >= nearest) continue;
            var timing = hole.collapse();
            float release = (age - timing.burstTick()) / timing.afterglow();
            if (release >= 1) continue;
            float x = 0.5F;
            float y = 0.5F;
            float extent = 0.95F;
            if (distance > hole.coreRadius()) {
                Vector4f clip = new Vector4f(relative.toVector3f(), 1).mul(event.getPoseStack().last().pose()).mul(event.getProjectionMatrix());
                if (clip.w <= 0) continue;
                x += 0.5F * clip.x / clip.w;
                y += 0.5F * clip.y / clip.w;
                extent = Math.min(extent, hole.renderRadius() * Math.abs(event.getProjectionMatrix().m11()) / clip.w);
            }
            nearest = distance;
            // 0 到 1 积蓄能量，1 到 2 释放冲击波并衰减。
            float phase = release < 0 ? timing.progress(age) * 0.99F : 1 + release;
            finale.set(x, y, extent, phase);
        }
        return nearest < Double.MAX_VALUE;
    }

    private static void renderVortexPost(RenderTarget main, WaveOrigin origin, float progress, Vector3f interior) {
        try {
            scene = prepareTarget(scene, main.width, main.height, true);
            GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, main.frameBufferId);
            GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, scene.frameBufferId);
            GlStateManager._glBlitFrameBuffer(0, 0, main.width, main.height, 0, 0, main.width, main.height,
                    GL30.GL_COLOR_BUFFER_BIT, GL30.GL_NEAREST);
            main.bindWrite(true);
            RenderSystem.disableDepthTest();
            RenderSystem.depthMask(false);
            vortexPostShader.setSampler("Source", scene.getColorTextureId());
            int w = Math.max(1, main.width / 2);
            int h = Math.max(1, main.height / 2);
            boolean reuse = historyReady && history != null && history.width == w && history.height == h && progress >= 2;
            vortexPostShader.setSampler("History", reuse ? history.getColorTextureId() : scene.getColorTextureId());
            float impact = Mth.clamp(1 - (lastFrame - entryAge) / 4, 0, 1);
            vortexPostShader.safeGetUniform("Flow").set(lastFrame * 0.05F, impact * impact, reuse ? frameTicks : 0.0F);
            vortexPostShader.safeGetUniform("Orbit").set(orbitAngle, orbitStep, compression);
            vortexPostShader.safeGetUniform("Wave").set(origin.x(), origin.y(), progress);
            vortexPostShader.safeGetUniform("Interior").set(interior.x, interior.y, interior.z);
            vortexPostShader.safeGetUniform("Lens").set(CLEAR_RADIUS, DARKEN_RADIUS, EDGE_DARKNESS);
            vortexPostShader.safeGetUniform("Bend").set(MIN_BEND, MAX_BEND);
            vortexPostShader.apply();
            RenderSystem.disableBlend();
            drawScreen();
            // 变色波纹不写入残影，避免白边拖尾。
            historyReady = interior.z > 0 && progress >= 2;
            if (historyReady) {
                history = prepareTarget(history, w, h, false);
                GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, main.frameBufferId);
                GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, history.frameBufferId);
                GlStateManager._glBlitFrameBuffer(0, 0, main.width, main.height, 0, 0, w, h, GL30.GL_COLOR_BUFFER_BIT, GL30.GL_LINEAR);
            }
        } finally {
            vortexPostShader.clear();
            RenderSystem.depthMask(true);
            RenderSystem.enableDepthTest();
            main.bindWrite(true);
        }
    }

    private static void renderBatch(boolean glow) {
        Matrix4f previousProjection = new Matrix4f(RenderSystem.getProjectionMatrix());
        VertexSorting sorting = RenderSystem.getVertexSorting();
        var view = RenderSystem.getModelViewStack();
        view.pushPose();
        view.last().pose().set(worldView);
        RenderSystem.applyModelViewMatrix();
        RenderSystem.setProjectionMatrix(worldProjection, sorting);
        try {
            if (!glow) {
                deferredBuffers.endBatch(ModRenderTypes.PRIME_VORTEX_CORE);
                deferredBuffers.endBatch();
                return;
            }
            var vertices = Tesselator.getInstance().getBuilder();
            vertices.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            for (var entry : draws.entrySet()) {
                if (entry.getKey().isRemoved()) continue;
                VortexDraw draw = entry.getValue();
                drawQuad(draw.matrix(), vertices, draw.radius(), draw.pass() + 8, draw.color());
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

    private static final class CoreSound extends AbstractTickableSoundInstance {
        private float intensity;

        private CoreSound() {
            super(SoundEvents.CONDUIT_AMBIENT, SoundSource.HOSTILE, SoundInstance.createUnseededRandom());
            this.looping = true;
            this.relative = true;
            this.volume = 0.01F;
        }

        @Override
        public void tick() {
            this.pitch = 0.8F - intensity * 0.28F;
            this.volume = Mth.approach(volume, intensity * 0.65F, 0.08F);
            if (volume == 0 && intensity == 0) stop();
        }
    }

    private record VortexDraw(Matrix4f matrix, float radius, int color, float pass) {}

    private record WaveOrigin(float x, float y, int tick, float partial) {}
}
