package org.confluence.mod.client.gui.container;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.confluence.mod.client.effect.ModRenderTypes;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

final class HouseCameraBounds {
    private static final double HORIZONTAL = 16.0;
    private static final double ABOVE = 12.0;
    private static final double BELOW = 2.0;
    private static final double CLEARANCE = 0.28;
    private static final double BOUNDARY_FADE_DISTANCE = 6.0;
    private static final double VERTICAL_FADE_DISTANCE = 2.0;

    private HouseCameraBounds() {}

    static Vec3 constrain(CollisionGetter level, Vec3 playerEye, Vec3 target) {
        return sweep(level, playerEye, clampToBounds(playerEye, target));
    }

    static Vec3 move(CollisionGetter level, Vec3 playerEye, @Nullable Vec3 previous, Vec3 target) {
        if (previous == null) return constrain(level, playerEye, target);
        Vec3 start = constrain(level, playerEye, previous);
        Vec3 end = sweep(level, start, clampToBounds(playerEye, target));
        if (start.distanceToSqr(end) < 1.0E-8 || isVisible(level, playerEye, end)) return end;

        // 目标被墙角挡住时，沿本次移动找最后可见的位置。
        double low = 0.0;
        double high = 1.0;
        for (int i = 0; i < 8; i++) {
            double middle = (low + high) * 0.5;
            if (isVisible(level, playerEye, start.lerp(end, middle))) low = middle;
            else high = middle;
        }
        return start.lerp(end, low);
    }

    private static boolean isVisible(CollisionGetter level, Vec3 from, Vec3 to) {
        return sweep(level, from, to).distanceToSqr(to) < 1.0E-10;
    }

    private static Vec3 clampToBounds(Vec3 playerEye, Vec3 target) {
        return new Vec3(
                Mth.clamp(target.x, playerEye.x - HORIZONTAL + CLEARANCE, playerEye.x + HORIZONTAL - CLEARANCE),
                Mth.clamp(target.y, playerEye.y - BELOW + CLEARANCE, playerEye.y + ABOVE - CLEARANCE),
                Mth.clamp(target.z, playerEye.z - HORIZONTAL + CLEARANCE, playerEye.z + HORIZONTAL - CLEARANCE)
        );
    }

    private static Vec3 sweep(CollisionGetter level, Vec3 start, Vec3 end) {
        double length = start.distanceTo(end);
        if (length < 1.0E-6) return end;

        // 分段查询碰撞，避免斜向拉远时遍历整个包围盒里的方块。
        int steps = Mth.ceil(length / 2.0);
        double stepLength = length / steps;
        Vec3 from = start;
        for (int step = 1; step <= steps; step++) {
            Vec3 to = start.lerp(end, (double) step / steps);
            double fraction = 1.0;
            for (var shape : level.getBlockCollisions(null, new AABB(from, to).inflate(CLEARANCE))) {
                for (AABB box : shape.toAabbs()) {
                    AABB expanded = box.inflate(CLEARANCE);
                    if (expanded.contains(from)) return from;
                    var hit = expanded.clip(from, to);
                    if (hit.isPresent()) {
                        fraction = Math.min(fraction, from.distanceTo(hit.get()) / stepLength);
                    }
                }
            }
            if (fraction < 1.0) return from.lerp(to, Math.max(0.0, fraction - 1.0E-4));
            from = to;
        }
        return end;
    }

    static void render(Minecraft minecraft, Vec3 playerEye, Vec3 camera, PoseStack poses) {
        Vec3 center = playerEye.subtract(camera);

        float minX = (float) (center.x - HORIZONTAL);
        float maxX = (float) (center.x + HORIZONTAL);
        float minZ = (float) (center.z - HORIZONTAL);
        float maxZ = (float) (center.z + HORIZONTAL);
        float bottom = (float) (center.y - BELOW);
        float top = (float) (center.y + ABOVE);
        int bottomAlpha = boundaryAlpha(Math.abs(bottom), VERTICAL_FADE_DISTANCE);
        int topAlpha = boundaryAlpha(Math.abs(top), VERTICAL_FADE_DISTANCE);
        if (bottomAlpha == 0 && topAlpha == 0 && Math.max(Math.abs(center.x), Math.abs(center.z)) < HORIZONTAL - BOUNDARY_FADE_DISTANCE)
            return;

        float scroll = (Util.getMillis() % 3000L) / 3000.0F;
        var layer = ModRenderTypes.HOUSE_CAMERA_BOUNDARY;
        var buffers = minecraft.renderBuffers().bufferSource();
        var vertices = buffers.getBuffer(layer);
        Matrix4f pose = poses.last().pose();
        drawWall(vertices, pose, minX, minZ, minX, maxZ, bottom, top, scroll, Math.abs(minX));
        drawWall(vertices, pose, maxX, maxZ, maxX, minZ, bottom, top, scroll, Math.abs(maxX));
        drawWall(vertices, pose, maxX, minZ, minX, minZ, bottom, top, scroll, Math.abs(minZ));
        drawWall(vertices, pose, minX, maxZ, maxX, maxZ, bottom, top, scroll, Math.abs(maxZ));
        drawHorizontalFace(vertices, pose, minX, maxX, minZ, maxZ, bottom, scroll, bottomAlpha);
        drawHorizontalFace(vertices, pose, minX, maxX, minZ, maxZ, top, scroll, topAlpha);
        buffers.endBatch(layer);
    }

    private static void drawWall(VertexConsumer vertices, Matrix4f pose, float x1, float z1, float x2, float z2, float bottom, float top, float scroll, float distance) {
        int alpha = boundaryAlpha(distance, BOUNDARY_FADE_DISTANCE);
        if (alpha == 0) return;
        float u = scroll + (float) HORIZONTAL;
        float v = scroll + (top - bottom) * 0.5F;
        vertices.vertex(pose, x1, bottom, z1).uv(scroll, v).color(64, 172, 255, alpha).endVertex();
        vertices.vertex(pose, x2, bottom, z2).uv(u, v).color(64, 172, 255, alpha).endVertex();
        vertices.vertex(pose, x2, top, z2).uv(u, scroll).color(64, 172, 255, alpha).endVertex();
        vertices.vertex(pose, x1, top, z1).uv(scroll, scroll).color(64, 172, 255, alpha).endVertex();
    }

    private static void drawHorizontalFace(VertexConsumer vertices, Matrix4f pose, float minX, float maxX, float minZ,
                                           float maxZ, float y, float scroll, int alpha) {
        if (alpha == 0) return;
        float uv = scroll + (float) HORIZONTAL;
        vertices.vertex(pose, minX, y, minZ).uv(scroll, scroll).color(64, 172, 255, alpha).endVertex();
        vertices.vertex(pose, maxX, y, minZ).uv(uv, scroll).color(64, 172, 255, alpha).endVertex();
        vertices.vertex(pose, maxX, y, maxZ).uv(uv, uv).color(64, 172, 255, alpha).endVertex();
        vertices.vertex(pose, minX, y, maxZ).uv(scroll, uv).color(64, 172, 255, alpha).endVertex();
    }

    private static int boundaryAlpha(float distance, double fadeDistance) {
        float proximity = Mth.clamp(1.0F - (float) (distance / fadeDistance), 0.0F, 1.0F);
        return Math.round(proximity * proximity * 200.0F);
    }
}
