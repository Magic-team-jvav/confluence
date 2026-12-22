package org.confluence.mod.client.camera;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.confluence.mod.common.entity.boss.BattlePlane;
import org.confluence.mod.common.entity.boss.EmpressOfLight;
import org.joml.Matrix4f;

public final class EmpressOfLightCamera implements SceneCamera.Scene {
    private static final EmpressOfLightCamera INSTANCE = new EmpressOfLightCamera();
    // 透视镜头斜向俯视，用相机基向量换算屏幕坐标。
    private static final Vec3 VIEW = Vec3.directionFromRotation(BattlePlane.PITCH, BattlePlane.YAW).normalize();
    private static final Vec3 SCREEN_UP = BattlePlane.RIGHT.cross(VIEW).normalize();
    private static final float DISTANCE = 21;
    private static final float HALF_HEIGHT = 15;
    private EmpressOfLight boss;
    private double x;
    private double y;

    private EmpressOfLightCamera() {}

    public static void tick(Minecraft minecraft) {
        LocalPlayer player = minecraft.player;
        if (player == null || !player.isAlive() || player.isSpectator() || minecraft.getCameraEntity() != player) {
            INSTANCE.boss = null;
        } else if (INSTANCE.boss == null || !INSTANCE.boss.inBattle(player)) {
            INSTANCE.boss = player.level().getEntitiesOfClass(EmpressOfLight.class, player.getBoundingBox().inflate(48),
                    queen -> queen.inBattle(player)).stream().findFirst().orElse(null);
        }
        if (INSTANCE.boss == null) {
            SceneCamera.exit(INSTANCE);
        } else if (!SceneCamera.controlsView()) {
            Vec3 delta = INSTANCE.boss.getBoundingBox().getCenter().subtract(focus(player, 1));
            double scale = DISTANCE / Math.max(1, DISTANCE + delta.dot(VIEW));
            INSTANCE.x = delta.dot(BattlePlane.RIGHT) * scale;
            INSTANCE.y = delta.dot(SCREEN_UP) * scale;
            SceneCamera.enter(INSTANCE);
        } else if (SceneCamera.isSettled(INSTANCE)) {
            aim(player, 0, 0);
        }
    }

    private static Vec3 focus(LocalPlayer player, float partialTick) {
        return player.getPosition(partialTick).add(0, player.getBbHeight() * 0.5, 0).add(SCREEN_UP.scale(3));
    }

    @Override
    public SceneCamera.View view(double deltaSeconds) {
        float partialTick = Minecraft.getInstance().getFrameTime();
        return SceneCamera.View.lookingAt(focus(Minecraft.getInstance().player, partialTick), BattlePlane.YAW, BattlePlane.PITCH, DISTANCE);
    }

    @Override
    public SceneCamera.View constrain(SceneCamera.View view, float partialTick) {
        // 固定视角下准星和玩家共用渲染帧位置，避免跟随延迟造成瞄准偏移。
        return SceneCamera.isSettled(this) ? view(partialTick) : view;
    }

    private static float halfWidth() {
        var window = Minecraft.getInstance().getWindow();
        return HALF_HEIGHT * window.getWidth() / Math.max(1, window.getHeight());
    }

    /// 仅在女皇镜头就位后替换世界投影。
    ///
    /// @param original 原版投影矩阵，原地更新以保持后续渲染一致
    /// @param culling  裁剪时略微放宽视场，避免边缘闪烁
    public static Matrix4f projection(Matrix4f original, boolean culling) {
        if (!SceneCamera.isSettled(INSTANCE)) return original;
        float fov = 2 * (float) Math.atan(HALF_HEIGHT / DISTANCE);
        return original.setPerspective(fov + (culling ? 0.08F : 0), halfWidth() / HALF_HEIGHT, 0.05F, 256);
    }

    /// 仅旋转水平输入，保留跳跃和翅膀控制。
    public static void move(LocalPlayer player, Input input) {
        if (!SceneCamera.isSettled(INSTANCE)) return;
        float a = (player.getYRot() - BattlePlane.YAW) * Mth.DEG_TO_RAD;
        float left = input.leftImpulse;
        input.leftImpulse = left * Mth.cos(a) + input.forwardImpulse * Mth.sin(a);
        input.forwardImpulse = input.forwardImpulse * Mth.cos(a) - left * Mth.sin(a);
    }

    public static boolean aim(LocalPlayer player, double dx, double dy) {
        if (!SceneCamera.isSettled(INSTANCE) || INSTANCE.boss == null) return false;
        INSTANCE.x = Mth.clamp(INSTANCE.x + dx * 0.035, -halfWidth(), halfWidth());
        INSTANCE.y = Mth.clamp(INSTANCE.y - dy * 0.035, -HALF_HEIGHT, HALF_HEIGHT);
        // 从相机穿过准星向女皇所在的瞄准面投射，补偿远近和高度造成的透视偏移。
        Vec3 camera = focus(player, 1).subtract(VIEW.scale(DISTANCE));
        Vec3 ray = VIEW.scale(DISTANCE).add(BattlePlane.RIGHT.scale(INSTANCE.x)).add(SCREEN_UP.scale(INSTANCE.y));
        Vec3 center = INSTANCE.boss.getBoundingBox().getCenter();
        double distance = center.subtract(camera).dot(VIEW) / ray.dot(VIEW);
        Vec3 dir = camera.add(ray.scale(distance)).subtract(player.getEyePosition());
        player.setYRot((float) Math.toDegrees(Math.atan2(-dir.x, dir.z)));
        player.setXRot((float) -Math.toDegrees(Math.atan2(dir.y, dir.horizontalDistance())));
        return true;
    }

    public static boolean drawCursor(GuiGraphics gui) {
        if (!SceneCamera.isSettled(INSTANCE)) return false;
        int x = (int) ((1 + INSTANCE.x / halfWidth()) * gui.guiWidth() * 0.5);
        int y = (int) ((1 - INSTANCE.y / HALF_HEIGHT) * gui.guiHeight() * 0.5);
        gui.fill(x - 5, y - 1, x + 6, y + 2, 0x99000000);
        gui.fill(x - 1, y - 5, x + 2, y + 6, 0x99000000);
        gui.fill(x - 4, y, x + 5, y + 1, -1);
        gui.fill(x, y - 4, x + 1, y + 5, -1);
        return true;
    }
}
