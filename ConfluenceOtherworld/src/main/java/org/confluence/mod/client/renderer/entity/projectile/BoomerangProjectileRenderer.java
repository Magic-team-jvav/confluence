package org.confluence.mod.client.renderer.entity.projectile;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import org.confluence.mod.common.entity.projectile.BoomerangProjectile;
import org.confluence.mod.common.item.boomerang.LightDiscItem;

/// 沿回旋镖的插值轨迹渲染物品模型。
public class BoomerangProjectileRenderer extends EntityRenderer<BoomerangProjectile> {
    public BoomerangProjectileRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(BoomerangProjectile entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.options.getCameraType().isFirstPerson() && minecraft.player != null && entity.belongsTo(minecraft.player)
                && entity.getPosition(partialTick).distanceToSqr(entityRenderDispatcher.camera.getPosition()) < 0.64)
            return;
        poseStack.pushPose();
        Vec3 offset = entity.flightOffset(partialTick);
        poseStack.translate(offset.x, offset.y, offset.z);
        boolean customDimensions = entity.getConfiguredDimensions() != null;
        boolean flat = customDimensions && entity.getBbHeight() < entity.getBbWidth();
        if (customDimensions) {
            poseStack.translate(0.0, entity.getBbHeight() * 0.5, 0.0);
        }
        Vec3 motion = entity.flightTangent(partialTick);
        double horizontal = motion.x * motion.x + motion.z * motion.z;
        if (horizontal > 1.0E-7) {
            float yaw = (float) Math.atan2(motion.z, motion.x);
            poseStack.mulPose(Axis.YN.rotation(yaw + (entity.isReturning() ? (float) Math.PI : 0.0F)));
        }

        // 先把物品片放平，再围绕片面法线自转。垂直速度只影响轨迹。
        float animation = entity.tickCount + partialTick + entity.getVisualRotationOffset();
        poseStack.mulPose(Axis.XN.rotationDegrees(flat ? 90.0F : (float) (90.0F - 20.0F * Math.cos(animation / 10.0F))));
        poseStack.mulPose(Axis.ZN.rotation(entity.tickCount + partialTick));
        int light = entity.getWeapon().getItem() instanceof LightDiscItem ? LightTexture.FULL_BRIGHT : packedLight;
        Minecraft.getInstance().getItemRenderer().renderStatic(entity.getWeapon(), ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, poseStack, bufferSource, entity.level(), entity.getId());
        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(BoomerangProjectile entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
