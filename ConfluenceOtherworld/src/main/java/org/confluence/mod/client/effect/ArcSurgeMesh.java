package org.confluence.mod.client.effect;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.confluence.mod.common.item.mana.ArcSurgePattern;
import org.joml.Matrix4f;

import java.util.List;
import java.util.SplittableRandom;

final class ArcSurgeMesh {
    private static final int SIDES = 4;
    private static final Vec3 LIGHT = new Vec3(-0.4, 1, -0.3).normalize();

    private record Shell(double radius, int green, int blue, int alpha, boolean core) {}

    private static final Shell[] SHELLS = {
            new Shell(0.31, 0, 4, 34, false),
            new Shell(0.22, 3, 10, 74, false),
            new Shell(0.145, 12, 22, 140, false),
            new Shell(0.085, 228, 235, 255, true)
    };

    private record Ring(Vec3 center, Vec3[] corners, double width, float opacity, float flash) {}

    private ArcSurgeMesh() {}

    static void draw(List<ArcSurgePattern.Path> paths, Vec3 camera, Matrix4f pose, VertexConsumer out, float fade, long seed, boolean corePass) {
        var random = new SplittableRandom(seed);
        for (var path : paths) {
            var points = path.points();
            int last = points.size() - 1;
            if (last < 1) continue;

            double phase = random.nextDouble(2 * Math.PI);
            double scale = Math.pow(0.66, path.depth());
            double length = 0;
            Vec3 side = Vec3.ZERO;
            Ring previous = null;
            for (int i = 0; i <= last; i++) {
                Vec3 center = points.get(i).subtract(camera);
                Vec3 tangent = points.get(Math.min(i + 1, last))
                        .subtract(points.get(Math.max(i - 1, 0))).normalize();
                if (tangent.lengthSqr() < 1.0E-8) tangent = new Vec3(0, 0, 1);
                // 把上一截面的方向投影到当前截面，折角处的壳体保持相接。
                side = side.subtract(tangent.scale(side.dot(tangent))).normalize();
                if (side.lengthSqr() < 1.0E-8) {
                    side = tangent.cross(Math.abs(tangent.y) < 0.85 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0)).normalize();
                }
                Vec3 across = tangent.cross(side);
                Vec3 halfDepth = across.scale(0.53);
                Vec3[] corners = {
                        side.add(halfDepth), halfDepth.subtract(side),
                        side.add(halfDepth).scale(-1), side.subtract(halfDepth)
                };

                if (previous != null) length += center.distanceTo(previous.center);
                double wave = 0.6 * Math.sin(length * 4.2 + phase) + 0.4 * Math.sin(length * 8.7 - phase);
                float flash = (float) Mth.clamp((wave + 0.18) / 0.9, 0, 1);
                double taper = path.depth() == 0 ? 1 : 1.0 - 0.85 * i / last;
                if (i == last) taper *= 0.3;
                double distance = center.length();
                double near = Mth.clamp((distance - 0.35) / 1.65, 0, 1);
                double width = 1.5 * near * scale * Math.sqrt(taper) * (0.86 + 0.25 * flash)
                        * Mth.clamp(distance / 18, 1, 2);
                float opacity = fade * (float) (near * Math.sqrt(taper) * (0.65 + 0.35 * Math.sqrt(scale)));
                Ring ring = new Ring(center, corners, width, opacity, flash * flash * (float) scale);
                if (previous != null && center.distanceToSqr(previous.center) > 1.0E-10)
                    drawSegment(previous, ring, out, pose, corePass);
                previous = ring;
            }
        }
    }

    private static void drawSegment(Ring a, Ring b, VertexConsumer out, Matrix4f pose, boolean corePass) {
        if (Math.max(a.opacity, b.opacity) < 1.0F / 255.0F) return;
        for (Shell shell : SHELLS) {
            if (corePass != shell.core) continue;
            for (int side = 0; side < SIDES; side++) {
                int next = (side + 1) % SIDES;
                vertex(out, pose, a, side, shell);
                vertex(out, pose, a, next, shell);
                vertex(out, pose, b, next, shell);
                vertex(out, pose, b, side, shell);
            }
        }
    }

    private static void vertex(VertexConsumer out, Matrix4f pose, Ring ring, int side, Shell shell) {
        Vec3 corner = ring.corners[side];
        Vec3 normal = corner.normalize();
        Vec3 point = ring.center.add(corner.scale(ring.width * shell.radius));
        float light = (float) (0.5 + 0.5 * normal.dot(LIGHT));
        float white = 0.75F + 0.25F * ring.flash * light;
        int red = shell.core ? Mth.lerpInt(light, 243, 255) : 255;
        int green = shell.core ? Mth.lerpInt(white, shell.green, 250) : shell.green;
        int blue = shell.core ? Mth.lerpInt(white, shell.blue, 252) : shell.blue;
        int alpha = Math.round(shell.alpha * ring.opacity);
        float x = (float) point.x, y = (float) point.y, z = (float) point.z;
        out.vertex(pose, x, y, z).color(red, green, blue, alpha).endVertex();
    }
}
