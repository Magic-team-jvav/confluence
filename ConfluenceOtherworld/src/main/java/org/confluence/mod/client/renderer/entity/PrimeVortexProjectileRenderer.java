package org.confluence.mod.client.renderer.entity;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.confluence.mod.common.entity.boss.SkeletronPrime;
import org.confluence.mod.common.entity.boss.SkeletronPrimeArm;
import org.confluence.mod.common.entity.projectile.PrimeVortexProjectile;

public final class PrimeVortexProjectileRenderer extends EntityRenderer<PrimeVortexProjectile> {
    /// 对应 prime_vortex.fsh 中黑核的边界。
    static final float CORE_RATIO = 0.46F;
    /// 黑核直径最多占画面高度的 30%，吸积盘和透镜按相同比例投影。
    private static final float MAX_SCREEN_HEIGHT = 0.30F;

    public PrimeVortexProjectileRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public boolean shouldRender(PrimeVortexProjectile entity, Frustum frustum, double x, double y, double z) {
        if (!entity.shouldRender(x, y, z)) return false;
        float radius = entity.renderRadius();
        if (entity.kind() == PrimeVortexProjectile.Kind.SPLIT_SINGULARITY)
            radius *= PrimeVortexProjectile.BURST_PEAK_SCALE;
        // 黑洞中心离开视野时，仍需绘制尚在画面内的盘面。
        return frustum.isVisible(new AABB(entity.position(), entity.position()).inflate(radius * PrimeVortexRenderer.DISK_EXTENT));
    }

    @Override
    public void render(PrimeVortexProjectile entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        float formation = entity.formationProgress(partialTick);
        if (formation <= 0) return;
        float radius = visualRadius(entity, partialTick);
        var camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        Vec3 position = entity.getPosition(partialTick);
        Vec3 center = entity.forming() ? formationCenter(entity, partialTick, position) : position;
        Vec3 relative = center.subtract(camera.getPosition());
        double depth = relative.dot(new Vec3(camera.getLookVector()));
        // 镜头进入球体后改由屏幕边缘表现引力，不再从内部绘制黑核。
        if (radius <= 0 || depth <= 0 || !entity.forming() && relative.length() <= radius * CORE_RATIO)
            return;
        float focal = Math.abs(RenderSystem.getProjectionMatrix().m11());
        float projected = Math.min(radius, (float) (MAX_SCREEN_HEIGHT * depth / (CORE_RATIO * focal)));
        float opening = 0;
        var kind = entity.kind();
        boolean burst = kind == PrimeVortexProjectile.Kind.SPLIT_SINGULARITY;
        if (burst || kind == PrimeVortexProjectile.Kind.COLLAPSING_SINGULARITY) {
            float age = Math.max(0, entity.collapseAge(partialTick) - PrimeVortexProjectile.COLLAPSE_TICKS);
            opening = Mth.clamp((PrimeVortexProjectile.SHOCKWAVE_TICKS - age) / (PrimeVortexProjectile.SHOCKWAVE_TICKS - 3F), 0, 1);
            if (burst && age < PrimeVortexProjectile.SHOCKWAVE_TICKS) {
                PrimeVortexRenderer.drawShockwave(pose, buffers, age / PrimeVortexProjectile.SHOCKWAVE_TICKS, projected / radius);
            }
        }
        pose.pushPose();
        pose.translate(center.x - position.x, center.y - position.y, center.z - position.z);
        PrimeVortexRenderer.draw(entity, pose, buffers, projected, opening, entity.implosionProgress(partialTick), formation);
        pose.popPose();
        super.render(entity, yaw, partialTick, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(PrimeVortexProjectile entity) {
        return InventoryMenu.BLOCK_ATLAS;
    }

    static float visualRadius(PrimeVortexProjectile entity, float partialTick) {
        float radius = entity.renderRadius() * entity.implosionScale(partialTick);
        return switch (entity.kind()) {
            case COLLAPSING_SINGULARITY ->
                    radius * Mth.lerp(Mth.clamp(entity.collapseAge(partialTick)
                            / PrimeVortexProjectile.COLLAPSE_TICKS, 0, 1), 1.0F, 0.82F);
            case SPLIT_SINGULARITY -> {
                float age = Math.max(0, entity.collapseAge(partialTick) - PrimeVortexProjectile.COLLAPSE_TICKS);
                float peak = Mth.lerp(Mth.clamp(age / 3, 0, 1), 0.82F, PrimeVortexProjectile.BURST_PEAK_SCALE);
                yield radius * Mth.lerp(Mth.clamp((age - 3) / (PrimeVortexProjectile.SHOCKWAVE_TICKS - 3), 0, 1), peak, 1.0F);
            }
            default -> radius;
        };
    }

    // 与手臂模型共用插值后的关节，避免快速抬手时黑核落在掌心后面。
    private static Vec3 formationCenter(PrimeVortexProjectile shot, float partialTick, Vec3 position) {
        if (!(shot.getOwner() instanceof SkeletronPrime owner)) return position;
        SkeletronPrimeArm arm = owner.getArm(SkeletronPrimeArm.VICE);
        if (arm == null) return position;
        float yaw = Mth.rotLerp(partialTick, owner.yBodyRotO, owner.yBodyRot);
        var weapon = arm.renderFrame(Vec3.ZERO, yaw, partialTick).weapon();
        return owner.getPosition(partialTick).add(0, owner.getBbHeight() * 0.5, 0)
                .add(weapon.muzzle(SkeletronPrimeArm.VICE).scale(owner.getScale()));
    }
}
