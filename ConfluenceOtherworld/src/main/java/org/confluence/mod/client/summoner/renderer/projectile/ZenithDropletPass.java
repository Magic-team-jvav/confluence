package org.confluence.mod.client.summoner.renderer.projectile;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.platform.GlStateManager;
import org.confluence.mod.client.summoner.AttachmentEntityRenderDispatcher;
import com.mojang.blaze3d.vertex.BufferUploader;
import org.confluence.mod.common.summoner.attachmentEntity.AttachmentEntity;
import org.confluence.mod.common.summoner.attachmentEntity.PathNode;
import org.confluence.mod.common.summoner.attachmentEntity.RenderKeyframe;
import org.confluence.mod.common.init.ModAttachmentTypes;
import org.confluence.mod.common.summoner.projectile.Zenith;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.joml.Vector3f;
import org.lwjgl.opengl.ARBInstancedArrays;
import org.lwjgl.opengl.GL;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;

import static org.lwjgl.opengl.GL33.*;

/**
 * 纯客户端、GPU 实例化着色器驱动的圆润水滴渲染管线（1.20.1 Forge）。
 */
@OnlyIn(Dist.CLIENT)
public final class ZenithDropletPass {

    private static final int STRIDE = 44; // 2 * vec4(float) + vec2(float) + 4 * ubyte(color)
    private static final int VERTICES_PER_DROPLET = 6; // 2 个三角形的定向面片
    private static final int MAX_DROPLETS = 8192;
    private static final double MAX_EMIT_DISTANCE_SQR = 96.0 * 96.0;

    private static final Map<RegionKey, Batch> batches = new LinkedHashMap<>();
    private static final SplittableRandom random = new SplittableRandom();
    private static final Vector3f cameraRight = new Vector3f();

    private static ShaderInstance shader;
    private static long clock;
    private static int totalCount;

    private ZenithDropletPass() {
    }

    public static void setShader(ShaderInstance value) {
        close();
        shader = value;
    }

    public static void tick(ClientLevel level) {
        if (shader == null || !(GL.getCapabilities().OpenGL33 || GL.getCapabilities().GL_ARB_instanced_arrays)) {
            return;
        }
        clock++;
        var iterator = batches.values().iterator();
        while (iterator.hasNext()) {
            Batch batch = iterator.next();
            int removed = batch.expire(clock);
            totalCount -= removed;
            if (batch.count == 0) {
                batch.close();
                iterator.remove();
            }
        }
        Minecraft minecraft = Minecraft.getInstance();
        Vec3 focus = minecraft.gameRenderer.getMainCamera().getPosition();
        for (AbstractClientPlayer player : level.players()) {
            if (player.position().distanceToSqr(focus) > MAX_EMIT_DISTANCE_SQR) {
                continue;
            }
            var entities = player.getData(ModAttachmentTypes.SUMMONER_ATTACHMENT_ENTITY_DATA).getRenderCache();
            for (AttachmentEntity entity : entities) {
                if (entity instanceof Zenith zenith) {
                    emitForSword(zenith);
                }
            }
        }
    }

    private static void emitForSword(Zenith zenith) {
        zenith.recordClientKeyframes();
        int tick = zenith.getTickCount();
        int emitEndTick = Math.max(1, Math.round(zenith.getFlightTicks() * 0.8F));
        if (tick < 1 || tick > emitEndTick || tick <= zenith.lastDropletTick || zenith.powerSource == null) {
            return;
        }
        List<RenderKeyframe> frames = zenith.getRenderKeyframes();
        if (frames.isEmpty()) {
            zenith.lastDropletTick = tick;
            return;
        }
        double segmentDist = 0.0;
        for (int i = 1; i < frames.size(); i++) {
            segmentDist += frames.get(i - 1).node().pos().distanceTo(frames.get(i).node().pos());
        }
        int length = Mth.clamp((int) Math.ceil(segmentDist * 2.0), 4, 16);
        int colorRgb = zenith.powerSource.getColorRGB();
        for (int i = 1; i < length; i++) {
            if (random.nextInt(8) != 0) {
                continue;
            }
            if (totalCount >= MAX_DROPLETS) {
                zenith.lastDropletTick = tick;
                return;
            }
            float sub = (float) i / length;
            PathNode currentNode = RenderKeyframe.interpolate(frames, sub);
            PathNode nextNode = RenderKeyframe.interpolate(frames, Math.min(sub + 0.02F, 1.0F));

            double factor = -2.3 * random.nextDouble();
            Vec3 currDir = Vec3.directionFromRotation(currentNode.pitch(), currentNode.yaw());
            Vec3 nextDir = Vec3.directionFromRotation(nextNode.pitch(), nextNode.yaw());
            double cx = currentNode.pos().x + currDir.x * factor;
            double cy = currentNode.pos().y + currDir.y * factor;
            double cz = currentNode.pos().z + currDir.z * factor;
            double sx = nextNode.pos().x + nextDir.x * factor - cx;
            double sy = nextNode.pos().y + nextDir.y * factor - cy;
            double sz = nextNode.pos().z + nextDir.z * factor - cz;

            double sLen = Math.sqrt(sx * sx + sy * sy + sz * sz);
            double invS = sLen > 1.0E-6 ? 1.0 / sLen : 0.0;
            double vx = sx + sx * invS + (random.nextDouble() * 0.2 - 0.1);
            double vy = sy + sy * invS + (random.nextDouble() * 0.2 - 0.1);
            double vz = sz + sz * invS + (random.nextDouble() * 0.2 - 0.1);
            double vLen = Math.sqrt(vx * vx + vy * vy + vz * vz);
            if (vLen < 1.0E-6) {
                vx = 0.0;
                vy = 1.0;
                vz = 0.0;
                vLen = 1.0;
            }
            double speed = 0.3 + random.nextDouble() * 0.3;
            double scaleVel = speed / vLen;
            float scale = (float) (0.01 + random.nextDouble() * 0.02);
            float friction = (float) (0.5 + random.nextDouble() * 0.25);
            int lifetime = random.nextInt(5, 15) + i * 2;

            add(cx, cy, cz, (float) (vx * scaleVel), (float) (vy * scaleVel), (float) (vz * scaleVel),
                    friction, scale, lifetime, colorRgb);
        }
        zenith.lastDropletTick = tick;
    }

    public static void add(double x, double y, double z, float vx, float vy, float vz,
                           float friction, float scale, int lifetime, int colorRgb) {
        if (totalCount >= MAX_DROPLETS) {
            return;
        }
        long birth = Math.max(0L, clock - 1L);
        RegionKey key = new RegionKey(Mth.floor(x / 256.0), Mth.floor(y / 256.0), Mth.floor(z / 256.0), birth / 4096L);
        Batch batch = batches.computeIfAbsent(key, Batch::new);
        batch.append(x, y, z, birth, vx, vy, vz, friction, scale, lifetime, colorRgb);
        totalCount++;
    }

    static boolean hasActive() {
        return shader != null && totalCount > 0;
    }

    public static void draw(RenderLevelStageEvent event, boolean glowOnly) {
        if (shader == null || totalCount == 0 || AttachmentEntityRenderDispatcher.isShadowPass()) {
            return;
        }
        Vec3 camera = event.getCamera().getPosition();
        float partialTick = event.getPartialTick();
        cameraRight.set(1.0F, 0.0F, 0.0F).rotate(event.getCamera().rotation());
        shader.safeGetUniform("GlowOnly").set(glowOnly ? 1 : 0);
        if (!glowOnly) {
            shader.safeGetUniform("ModelViewMat").set(event.getPoseStack().last().pose());
            shader.safeGetUniform("ProjMat").set(event.getProjectionMatrix());
            shader.safeGetUniform("FogStart").set(RenderSystem.getShaderFogStart());
            shader.safeGetUniform("FogEnd").set(RenderSystem.getShaderFogEnd());
            shader.safeGetUniform("FogShape").set(RenderSystem.getShaderFogShape().getIndex());
            float[] fog = RenderSystem.getShaderFogColor();
            shader.safeGetUniform("FogColor").set(fog[0], fog[1], fog[2], fog[3]);
            shader.safeGetUniform("CameraRight").set(cameraRight.x, cameraRight.y, cameraRight.z);
        }
        int previousVao = glGetInteger(GL_VERTEX_ARRAY_BINDING);
        int previousBuffer = glGetInteger(GL_ARRAY_BUFFER_BINDING);
        int previousProgram = glGetInteger(GL_CURRENT_PROGRAM);
        boolean depthTest = glIsEnabled(GL_DEPTH_TEST);
        boolean depthWrite = glGetBoolean(GL_DEPTH_WRITEMASK);
        boolean cull = glIsEnabled(GL_CULL_FACE);
        boolean blend = glIsEnabled(GL_BLEND);
        int srcRgb = glGetInteger(GL_BLEND_SRC_RGB);
        int dstRgb = glGetInteger(GL_BLEND_DST_RGB);
        int srcAlpha = glGetInteger(GL_BLEND_SRC_ALPHA);
        int dstAlpha = glGetInteger(GL_BLEND_DST_ALPHA);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GL_ONE, GL_ONE_MINUS_SRC_ALPHA);
        try {
            for (Batch batch : batches.values()) {
                if (batch.count == 0) {
                    continue;
                }
                batch.upload(shader);
                RegionKey key = batch.key;
                shader.safeGetUniform("Origin").set(
                        (float) (key.x * 256.0 - camera.x),
                        (float) (key.y * 256.0 - camera.y),
                        (float) (key.z * 256.0 - camera.z));
                shader.safeGetUniform("Time").set((float) (clock - key.epoch * 4096L), partialTick);
                shader.apply();
                glBindVertexArray(batch.vao);
                glDrawArraysInstanced(GL_TRIANGLES, 0, VERTICES_PER_DROPLET, batch.count);
            }
        } finally {
            shader.clear();
            BufferUploader.invalidate();
            glBindVertexArray(previousVao);
            glBindBuffer(GL_ARRAY_BUFFER, previousBuffer);
            GlStateManager._glUseProgram(previousProgram);
            RenderSystem.depthMask(depthWrite);
            if (!depthTest) {
                RenderSystem.disableDepthTest();
            }
            if (cull) {
                RenderSystem.enableCull();
            }
            RenderSystem.blendFuncSeparate(srcRgb, dstRgb, srcAlpha, dstAlpha);
            if (!blend) {
                RenderSystem.disableBlend();
            }
        }
    }

    public static void close() {
        for (Batch batch : batches.values()) {
            batch.close();
        }
        batches.clear();
        totalCount = 0;
        clock = 0;
    }

    private record RegionKey(int x, int y, int z, long epoch) {
    }

    private static final class Batch {
        private final RegionKey key;
        private ByteBuffer data;
        private long[] expireTicks = new long[0];


        private int capacity;
        private int count;
        private int dirtyStart = Integer.MAX_VALUE;


        private int vao;
        private int vbo;
        private int gpuCapacity;

        private Batch(RegionKey key) {
            this.key = key;
        }

        private void append(double x, double y, double z, long birth, float vx, float vy, float vz,
                            float friction, float scale, int lifetime, int colorRgb) {
            ensureCapacity(count + 1);
            int offset = count * STRIDE;
            data.putFloat(offset, (float) (x - key.x * 256.0));
            data.putFloat(offset + 4, (float) (y - key.y * 256.0));
            data.putFloat(offset + 8, (float) (z - key.z * 256.0));
            data.putFloat(offset + 12, (float) (birth - key.epoch * 4096L));
            data.putFloat(offset + 16, vx);
            data.putFloat(offset + 20, vy);
            data.putFloat(offset + 24, vz);
            data.putFloat(offset + 28, friction);
            data.putFloat(offset + 32, scale);
            data.putFloat(offset + 36, lifetime);
            data.put(offset + 40, (byte) ((colorRgb >> 16) & 0xFF));
            data.put(offset + 41, (byte) ((colorRgb >> 8) & 0xFF));
            data.put(offset + 42, (byte) (colorRgb & 0xFF));
            data.put(offset + 43, (byte) 255);

            expireTicks[count] = birth + lifetime;
            if (count < dirtyStart) {
                dirtyStart = count;
            }
            count++;
        }

        private int expire(long currentClock) {
            int removed = 0;
            int i = 0;
            while (i < count) {
                if (currentClock > expireTicks[i]) {
                    int last = count - 1;
                    if (i != last) {
                        long baseAddr = MemoryUtil.memAddress(data);
                        MemoryUtil.memCopy(baseAddr + (long) last * STRIDE, baseAddr + (long) i * STRIDE, STRIDE);
                        expireTicks[i] = expireTicks[last];


                        if (i < dirtyStart) {
                            dirtyStart = i;
                        }
                    }
                    count = last;
                    removed++;
                } else {
                    i++;
                }
            }
            return removed;
        }

        private void ensureCapacity(int required) {
            if (required <= capacity) {
                return;
            }
            int next = Math.max(256, Math.max(required, capacity * 2));
            ByteBuffer nextData = MemoryUtil.memAlloc(next * STRIDE);
            if (data != null) {
                if (count > 0) {
                    MemoryUtil.memCopy(MemoryUtil.memAddress(data), MemoryUtil.memAddress(nextData), (long) count * STRIDE);
                }
                MemoryUtil.memFree(data);
            }
            data = nextData;
            expireTicks = Arrays.copyOf(expireTicks, next);


            capacity = next;
        }

        private void upload(ShaderInstance program) {
            if (vao == 0) {
                vao = glGenVertexArrays();
                vbo = glGenBuffers();
                glBindVertexArray(vao);
                glBindBuffer(GL_ARRAY_BUFFER, vbo);
                bindFloat(program, "InstancePosition", 4, 0);
                bindFloat(program, "InstanceVelocity", 4, 16);
                bindFloat(program, "InstanceProperties", 2, 32);
                int colorLoc = glGetAttribLocation(program.getId(), "InstanceColor");
                if (colorLoc >= 0) {
                    glEnableVertexAttribArray(colorLoc);
                    glVertexAttribPointer(colorLoc, 4, GL_UNSIGNED_BYTE, true, STRIDE, 40L);
                    setDivisor(colorLoc);
                }
                dirtyStart = 0;
            }
            if (dirtyStart < count) {
                int neededBytes = count * STRIDE;
                glBindBuffer(GL_ARRAY_BUFFER, vbo);
                if (gpuCapacity < neededBytes) {
                    gpuCapacity = Math.max(neededBytes, Math.max(256 * STRIDE, gpuCapacity * 2));
                    glBufferData(GL_ARRAY_BUFFER, gpuCapacity, GL_DYNAMIC_DRAW);
                    data.position(0).limit(neededBytes);
                    glBufferSubData(GL_ARRAY_BUFFER, 0, data);
                } else {
                    int startByte = dirtyStart * STRIDE;
                    data.position(startByte).limit(neededBytes);
                    glBufferSubData(GL_ARRAY_BUFFER, startByte, data);
                }
                data.clear();
                dirtyStart = Integer.MAX_VALUE;
            }
        }

        private static void bindFloat(ShaderInstance program, String name, int size, long offset) {
            int location = glGetAttribLocation(program.getId(), name);
            if (location >= 0) {
                glEnableVertexAttribArray(location);
                glVertexAttribPointer(location, size, GL_FLOAT, false, STRIDE, offset);
                setDivisor(location);
            }
        }

        private static void setDivisor(int location) {
            if (GL.getCapabilities().OpenGL33) {
                glVertexAttribDivisor(location, 1);
            } else {
                ARBInstancedArrays.glVertexAttribDivisorARB(location, 1);
            }
        }

        private void close() {
            if (vao != 0) {
                glDeleteVertexArrays(vao);
                glDeleteBuffers(vbo);
                vao = 0;
                vbo = 0;
                gpuCapacity = 0;
            }
            if (data != null) {
                MemoryUtil.memFree(data);
                data = null;
            }
            capacity = 0;
            count = 0;
        }
    }
}
