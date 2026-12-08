package org.confluence.mod.client.effect;

import net.minecraft.world.phys.Vec3;

import java.util.SplittableRandom;

public final class ArcSurgeSparks {
    public static final int PER_CAST = 12, PER_TICK = 24, CAPACITY = 128;
    private static final double COS_MIN = Math.cos(Math.toRadians(45));
    private static final double COS_MAX = Math.cos(Math.toRadians(10));

    private ArcSurgeSparks() {}

    public static Vec3 velocity(Vec3 tangent, SplittableRandom random) {
        Vec3 axis = tangent.lengthSqr() < 1.0E-12 ? new Vec3(0, 0, 1) : tangent.normalize();
        Vec3 side = axis.cross(Math.abs(axis.y) < 0.9 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0)).normalize();
        Vec3 up = side.cross(axis);
        double cos = random.nextDouble(COS_MIN, COS_MAX);
        double sin = Math.sqrt(1 - cos * cos), azimuth = random.nextDouble(0, Math.PI * 2);
        Vec3 direction = axis.scale(cos).add(side.scale(sin * Math.cos(azimuth)))
                .add(up.scale(sin * Math.sin(azimuth)));
        return new Vec3(direction.x, Math.min(direction.y, Math.max(0, axis.y) + 0.12), direction.z)
                .scale(random.nextDouble(0.2, 0.4));
    }

    public static int color(SplittableRandom random) {
        double brightness = random.nextDouble(0.8, 1);
        return ((int) Math.round(255 * brightness) << 16)
                | ((int) Math.round(55 * brightness) << 8) | (int) Math.round(65 * brightness);
    }
}
