package org.confluence.mod.client.renderer.entity;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexMultiConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.confluence.mod.Confluence;
import org.confluence.mod.client.effect.ModRenderTypes;
import org.confluence.mod.client.summoner.AttachmentEntityRenderDispatcher;
import org.confluence.mod.common.entity.boss.EmpressOfLight;
import org.confluence.mod.common.entity.boss.EmpressOfLightProjectile;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

import static org.confluence.mod.common.entity.boss.BattlePlane.RIGHT;
import static org.confluence.mod.common.entity.boss.BattlePlane.UP;

public class EmpressOfLightProjectileRenderer extends EntityRenderer<EmpressOfLightProjectile> {
    private static final MultiBufferSource.BufferSource EMISSION = MultiBufferSource.immediate(new BufferBuilder(65536));
    private static final Matrix4f VIEW = new Matrix4f();
    private static final Matrix4f PROJECTION = new Matrix4f();
    private static boolean pendingBloom;

    /// 在世界渲染结束后集中处理本帧所有弹幕，避免每枚射弹独立模糊。
    public static void finishBloom() {
        if (!pendingBloom) return;
        pendingBloom = false;
        var matrices = RenderSystem.getModelViewStack();
        var projection = new Matrix4f(RenderSystem.getProjectionMatrix());
        var sorting = RenderSystem.getVertexSorting();
        matrices.pushPose();
        matrices.last().pose().set(VIEW);
        RenderSystem.applyModelViewMatrix();
        RenderSystem.setProjectionMatrix(PROJECTION, sorting);
        try {
            WorldBloom.render(EMISSION::endBatch);
        } finally {
            matrices.popPose();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.setProjectionMatrix(projection, sorting);
        }
    }

    // 只衰减被遮挡片元的透明度，预警和攻击共用原来的材质与轮廓。
    private static final float OCCLUDED_ALPHA = 0.32F;

    public EmpressOfLightProjectileRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    /// 按实际光束和拖尾裁剪，避免小碰撞箱触发原版距离剔除。
    @Override
    public boolean shouldRender(EmpressOfLightProjectile shot, Frustum frustum, double camX, double camY, double camZ) {
        AABB bounds = new AABB(shot.getPosition(0), shot.position());
        switch (shot.kind()) {
            case SUN ->
                    bounds = bounds.expandTowards(shot.axis(shot.age()).scale(EmpressOfLightProjectile.SUN_LENGTH));
            case LANCE -> {
                Vec3 axis = shot.axis(shot.age());
                bounds = bounds.expandTowards(axis.scale(-1.8));
                if (shot.age() < 20)
                    bounds = bounds.expandTowards(axis.scale(EmpressOfLightProjectile.LANCE_RANGE));
            }
            case BOLT, RAINBOW -> {
                for (Vec3 point : shot.trail()) bounds = bounds.minmax(new AABB(point, point));
            }
        }
        return frustum.isVisible(bounds.inflate(shot.kind() == EmpressOfLightProjectile.Kind.SUN ? 5.3 : 1));
    }

    @Override
    public ResourceLocation getTextureLocation(EmpressOfLightProjectile entity) {
        return Confluence.asResource("textures/entity/boss/empress_of_light.png");
    }

    @Override
    public void render(EmpressOfLightProjectile shot, float yaw, float partialTick, PoseStack stack, MultiBufferSource buffers, int light) {
        if (AttachmentEntityRenderDispatcher.isShadowPass()) return;
        if (!pendingBloom) {
            VIEW.set(RenderSystem.getModelViewMatrix());
            PROJECTION.set(RenderSystem.getProjectionMatrix());
            pendingBloom = true;
        }
        float age = shot.age() + partialTick;
        Vec3 axis = shot.axis(age);
        int color = switch (shot.kind()) {
            case SUN -> 0xffdaac;
            case LANCE -> 0xffadbd;
            case BOLT -> shot.spiral() ? 0xc497ff : 0x69eaff;
            case RAINBOW -> Mth.hsvToRgb((shot.getId() * 0.618034F) % 1, 0.65F, 1);
        };
        Camera camera = entityRenderDispatcher.camera;
        Vec3 origin = shot.getPosition(partialTick);
        stack.pushPose();
        if (shot.kind() == EmpressOfLightProjectile.Kind.SUN && shot.getOwner() instanceof EmpressOfLight queen) {
            Vec3 center = queen.getPosition(partialTick).add(0, queen.getBbHeight() * 0.5, 0);
            stack.translate(center.x - origin.x, center.y - origin.y, center.z - origin.z);
            origin = center;
        }
        Vec3 view = origin.subtract(camera.getPosition()).normalize();
        Vec3 hit = groundContact(shot, origin, axis, age);
        double contact = hit == null ? Double.POSITIVE_INFINITY : hit.length();
        draw(shot, partialTick, age, axis, contact, new Mesh(stack.last().pose(), buffers.getBuffer(ModRenderTypes.EMPRESS_PRISM_OCCLUDED), color, view, OCCLUDED_ALPHA));
        VertexConsumer luminous = VertexMultiConsumer.create(buffers.getBuffer(ModRenderTypes.EMPRESS_PRISM),
                EMISSION.getBuffer(ModRenderTypes.EMPRESS_PRISM));
        Mesh visible = new Mesh(stack.last().pose(), luminous, color, view, 1);
        draw(shot, partialTick, age, axis, contact, visible);
        if (hit != null) {
            double radius = switch (shot.kind()) {
                case SUN -> 2.25;
                case LANCE -> 0.88;
                default -> 0.78;
            };
            visible.ground(Style.GROUND, hit, radius, 1);
        } else if (shot.kind() != EmpressOfLightProjectile.Kind.SUN) {
            // 投影只参与正常深度测试，避免穿墙或被泛光放大。
            var floor = shot.level().clip(new ClipContext(origin, origin.add(0, -14, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, shot));
            if (floor.getType() == HitResult.Type.BLOCK && floor.getDirection() == Direction.UP) {
                Vec3 offset = floor.getLocation().subtract(origin);
                float height = (float) (-offset.y / 14);
                Mesh shadow = new Mesh(stack.last().pose(), buffers.getBuffer(ModRenderTypes.EMPRESS_PRISM), color, view, 1);
                shadow.ground(Style.SHADOW, offset.add(0, 0.015, 0), 0.55 + height * 0.85, 0.72F * (1 - height));
            }
        }
        stack.popPose();
    }

    /// 只对实际碰到方块顶面的攻击绘制贴地散射，预警不产生接触亮斑。
    private @Nullable Vec3 groundContact(EmpressOfLightProjectile shot, Vec3 origin, Vec3 axis, float age) {
        Vec3 from = origin;
        Vec3 to;
        switch (shot.kind()) {
            case SUN -> {
                if (age < 20 || axis.y >= 0) return null;
                to = origin.add(axis.scale(EmpressOfLightProjectile.SUN_LENGTH));
            }
            case LANCE -> {
                if (age < 20) return null;
                from = origin.subtract(axis.scale(1.8));
                to = origin.add(axis.scale(0.52));
            }
            default -> {
                from = origin.add(0, 0.4, 0);
                to = origin.add(0, -0.56, 0);
            }
        }
        if (from.y < to.y) {
            Vec3 swap = from;
            from = to;
            to = swap;
        }
        var hit = shot.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, shot));
        if (hit.getType() == HitResult.Type.BLOCK && hit.getDirection() == Direction.UP) {
            return hit.getLocation().subtract(origin).add(0, 0.012, 0);
        }
        return null;
    }

    private void draw(EmpressOfLightProjectile shot, float partialTick, float age, Vec3 axis, double contact, Mesh mesh) {
        switch (shot.kind()) {
            case SUN -> {
                Vec3 end = axis.scale(EmpressOfLightProjectile.SUN_LENGTH);
                if (age < 20) {
                    mesh.beam(Style.WARNING, Vec3.ZERO, end, 0.42, 0.12F + age * 0.015F);
                } else {
                    float power = Mth.clamp((60 - age) / 20, 0.25F, 1);
                    // 每轮第一束负责光环，避免所有射线在女皇身上叠加。
                    if (shot.angle(0) < Math.PI / 4) mesh.disc(Style.HALO, 5.3, power);
                    mesh.sun(axis, contact, power);
                }
            }
            case LANCE -> {
                if (age < 20)
                    mesh.beam(Style.WARNING, Vec3.ZERO, axis.scale(EmpressOfLightProjectile.LANCE_RANGE), 0.21, 0.22F + age * 0.024F);
                mesh.beam(Style.LANCE, axis.scale(-1.8), axis.scale(0.52), 0.49, 1);
                mesh.disc(Style.ORB, 0.4, 0.8F);
            }
            case BOLT, RAINBOW -> {
                boolean rainbow = shot.kind() == EmpressOfLightProjectile.Kind.RAINBOW;
                Vec3 origin = shot.getPosition(partialTick);
                Vec3 previous = Vec3.ZERO;
                Style style = rainbow ? Style.RAINBOW : Style.WAKE;
                double radius = rainbow ? 0.72 : 0.55;
                Mesh.Ring ring = null;
                float distance = 0;
                float opacity = rainbow ? 0.95F : 0.78F;
                int i = 0;
                for (Vec3 sample : shot.trail()) {
                    Vec3 point = sample.subtract(origin);
                    Vec3 segment = point.subtract(previous);
                    if (segment.lengthSqr() < 1e-7) continue;
                    Vec3 normal = mesh.side(segment).scale(radius);
                    if (ring == null) {
                        ring = mesh.tip(style, segment.normalize().scale(-1), normal, opacity);
                    }
                    float next = distance + (float) segment.length();
                    float t = ++i / (rainbow ? 25F : 7F);
                    float fade = rainbow ? 0.95F * (1 - t * t) * (1 - t * t) : 0.78F * (1 - t) * (1 - t);
                    Vec3 nextEdge = normal.scale(rainbow ? 1 - 0.65 * t : 1 - 0.8 * t);
                    Mesh.Ring nextRing = new Mesh.Ring(point, nextEdge, segment, next, fade);
                    mesh.tube(style, ring, nextRing);
                    ring = nextRing;
                    previous = point;
                    distance = next;
                }
                if (ring == null) mesh.disc(Style.ORB, radius, 0.6F);
            }
        }
    }

    /// 每种材质占用四个 UV.y 单位，中心两侧各留一个单位表示截面坐标。
    private enum Style {WAKE, RAINBOW, SUN, LANCE, WARNING, ORB, GROUND, HALO, SHADOW}

    private record Mesh(Matrix4f pose, VertexConsumer buffer, int color, Vec3 view,
                        float visibility) {
        private static final int SIDES = 12;
        private static final double[] COS = new double[SIDES];
        private static final double[] SIN = new double[SIDES];

        static {
            for (int i = 0; i < SIDES; i++) {
                COS[i] = Math.cos((Math.PI * 2) * i / SIDES);
                SIN[i] = Math.sin((Math.PI * 2) * i / SIDES);
            }
        }

        void ground(Style style, Vec3 center, double radius, float alpha) {
            vertex(style, center.add(-radius, 0, -radius), -1, -1, alpha);
            vertex(style, center.add(radius, 0, -radius), 1, -1, alpha);
            vertex(style, center.add(radius, 0, radius), 1, 1, alpha);
            vertex(style, center.add(-radius, 0, radius), -1, 1, alpha);
        }

        /// 日冕外逐渐扩散，接近地表时先衰减体积光，再过渡到半透明提示。
        ///
        /// @param axis    光束轴线
        /// @param contact 到首个地面交点的距离，无交点时为正无穷
        /// @param power   当前波次的亮度
        void sun(Vec3 axis, double contact, float power) {
            Vec3 side = side(axis);
            Ring last = new Ring(Vec3.ZERO, side.scale(0.32), axis, 0, 0);
            for (int i = 1; i <= 21; i++) {
                float x = i * 2F;
                Vec3 point = axis.scale(x);
                Vec3 next = side.scale(Math.min(3.6, 0.32 + x * 0.21));
                float surface = (float) Mth.clamp((contact - x) / 3.0, 0, 1);
                float intensity = power * (0.44F + 0.56F * surface);
                Ring ring = new Ring(point, next, axis, x, intensity);
                tube(Style.SUN, last, ring);
                last = ring;
            }
        }

        /// 负弧长是轨迹的前端，与拖尾共用零点截面和材质，避免两个发光网格重叠。
        Ring tip(Style style, Vec3 heading, Vec3 edge, float opacity) {
            Vec3 axis = heading.scale(-1);
            Ring joint = new Ring(Vec3.ZERO, edge, axis, 0, opacity);
            tube(style, new Ring(heading.scale(0.48), edge.scale(0.55), axis, -0.48F, opacity), joint);
            return joint;
        }

        /// 视线垂直截面上的径向光核和日冕。
        void disc(Style style, double radius, float alpha) {
            Vec3 right = (Math.abs(view.y) < 0.99 ? view.cross(new Vec3(0, 1, 0)) : view.cross(RIGHT)).normalize();
            Vec3 up = right.cross(view);
            Vec3 center = Vec3.ZERO;
            for (int i = 0; i < SIDES; i++) {
                int j = (i + 1) % SIDES;
                Vec3 a = right.scale(radius * COS[i]).add(up.scale(radius * SIN[i]));
                Vec3 b = right.scale(radius * COS[j]).add(up.scale(radius * SIN[j]));
                vertex(style, center, 0, 0, alpha);
                vertex(style, a, (float) COS[i], (float) SIN[i], alpha);
                vertex(style, b, (float) COS[j], (float) SIN[j], alpha);
                vertex(style, center, 0, 0, alpha);
            }
        }

        private Vec3 side(Vec3 axis) {
            Vec3 edge = axis.cross(view);
            if (edge.lengthSqr() < 1e-9)
                edge = axis.cross(Math.abs(axis.normalize().y) < 0.9 ? UP : RIGHT);
            return edge.normalize();
        }

        void beam(Style style, Vec3 start, Vec3 end, double width, float alpha) {
            Vec3 axis = end.subtract(start);
            Vec3 edge = side(axis).scale(width);
            tube(style, new Ring(start, edge, axis, 0, alpha), new Ring(end, edge, axis, (float) axis.length(), alpha));
        }

        /// 转弯时相邻段共用同一圈顶点和截面坐标，避免沿新方向重算厚度产生裂缝。
        private record Ring(Vec3[] points, float distance, float alpha) {
            Ring(Vec3 center, Vec3 edge, Vec3 axis, float distance, float alpha) {
                this(new Vec3[SIDES], distance, alpha);
                Vec3 depth = axis.normalize().cross(edge);
                for (int i = 0; i < SIDES; i++) {
                    points[i] = center.add(edge.scale(COS[i])).add(depth.scale(SIN[i]));
                }
            }
        }

        void tube(Style style, Ring start, Ring end) {
            for (int i = 0; i < SIDES; i++) {
                int j = (i + 1) % SIDES;
                vertex(style, start.points[i], start.distance, (float) COS[i], start.alpha);
                vertex(style, start.points[j], start.distance, (float) COS[j], start.alpha);
                vertex(style, end.points[j], end.distance, (float) COS[j], end.alpha);
                vertex(style, end.points[i], end.distance, (float) COS[i], end.alpha);
            }
        }

        void vertex(Style style, Vec3 p, float distance, float side, float alpha) {
            buffer.vertex(pose, (float) p.x, (float) p.y, (float) p.z)
                    .uv(distance, style.ordinal() * 4 + side).color((color & 0xFFFFFF) | (Math.round(255 * alpha * visibility) << 24)).endVertex();
        }
    }
}
