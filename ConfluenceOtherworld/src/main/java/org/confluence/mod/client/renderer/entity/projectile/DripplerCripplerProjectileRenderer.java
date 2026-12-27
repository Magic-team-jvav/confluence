package org.confluence.mod.client.renderer.entity.projectile;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.entity.projectile.flail.DripplerCripplerProjectile;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/// 滴滴怪致残者的血肉弹幕：复用链球的 Geo 模型与贴图。
public final class DripplerCripplerProjectileRenderer extends GeoEntityRenderer<DripplerCripplerProjectile> {
    private static final ResourceLocation MODEL = Confluence.asResource("geo/entity/flail/drippler_crippler.geo.json");
    private static final ResourceLocation TEXTURE = Confluence.asResource("textures/entity/projectile/drippler_crippler.png");

    public DripplerCripplerProjectileRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
        this.shadowRadius = 0.0F;
    }

    @Override
    public void render(DripplerCripplerProjectile entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        poseStack.pushPose();
        // 球体模型中心在 Y=1 像素，先对准弹幕碰撞箱中心，再随飞行自转。
        poseStack.translate(0.0F, entity.getBbHeight() * 0.5F - 1.0F / 16.0F, 0.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees((entity.tickCount + partialTick) * 24.0F));
        poseStack.mulPose(Axis.XP.rotationDegrees((entity.tickCount + partialTick) * 16.0F));
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
        poseStack.popPose();
    }

    private static final class Model extends GeoModel<DripplerCripplerProjectile> {
        @Override
        public ResourceLocation getModelResource(DripplerCripplerProjectile animatable) {
            return MODEL;
        }

        @Override
        public ResourceLocation getTextureResource(DripplerCripplerProjectile animatable) {
            return TEXTURE;
        }

        @Override
        public ResourceLocation getAnimationResource(DripplerCripplerProjectile animatable) {
            return null;
        }
    }
}
