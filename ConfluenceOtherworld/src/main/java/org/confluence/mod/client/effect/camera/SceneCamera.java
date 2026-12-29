package org.confluence.mod.client.effect.camera;

import net.minecraft.client.Camera;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/// 镜头场景提供目标构图。相机接管结束后，从当前画面平滑回到原版镜头。
public final class SceneCamera {
    private static final double TRANSITION_SECONDS = 0.22;
    private static @Nullable Scene active;
    private static @Nullable View previous;
    private static @Nullable Scene constraint;
    private static double blend;
    private static long lastFrame;

    private SceneCamera() {}

    public static void enter(Scene scene) {
        active = scene;
        constraint = scene;
    }

    public static void exit(Scene scene) {
        if (active == scene) active = null;
    }

    public static void reset() {
        active = null;
        constraint = null;
        previous = null;
        blend = 0;
        lastFrame = 0;
    }

    public static @Nullable View update(Camera vanilla, float partialTick) {
        long now = System.nanoTime();
        double delta = lastFrame == 0 ? 1.0 / 60.0 : Mth.clamp((now - lastFrame) * 1e-9, 0, 0.05);
        lastFrame = now;
        if (active != null) {
            active.updateInput(delta);
            View target = active.view(partialTick);
            double smoothing = 1.0 - Math.exp(-delta * 18.0);
            previous = previous == null ? target : interpolate(previous, target, smoothing);
            blend = Math.min(1.0, blend + delta / TRANSITION_SECONDS);
        } else {
            blend = Math.max(0.0, blend - delta / TRANSITION_SECONDS);
        }
        if (blend == 0 || previous == null) {
            previous = null;
            if (active == null) constraint = null;
            return null;
        }

        double eased = blend * blend * (3.0 - 2.0 * blend);
        View view = interpolate(new View(vanilla.getPosition(), vanilla.getYRot(), vanilla.getXRot()), previous, eased);
        return constraint == null ? view : constraint.constrain(view, partialTick);
    }

    public static boolean controlsView() {
        return active != null || blend > 0.0;
    }

    public static boolean isSettled(Scene scene) {
        return active == scene && blend == 1.0;
    }

    private static View interpolate(View from, View to, double amount) {
        return new View(from.position().lerp(to.position(), amount),
                Mth.rotLerp((float) amount, from.yaw(), to.yaw()),
                Mth.lerp((float) amount, from.pitch(), to.pitch()));
    }

    @FunctionalInterface
    public interface Scene {
        /// 输入按帧间隔（秒）推进。实体位置仍按当前游戏刻的插值进度采样。
        default void updateInput(double deltaSeconds) {}

        View view(float partialTick);

        default View constrain(View view, float partialTick) {
            return view;
        }
    }

    public record View(Vec3 position, float yaw, float pitch) {
        public static View lookingAt(Vec3 focus, float yaw, float pitch, double distance) {
            return new View(focus.subtract(Vec3.directionFromRotation(pitch, yaw).scale(distance)), yaw, pitch);
        }
    }
}
