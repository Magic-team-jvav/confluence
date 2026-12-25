package org.confluence.mod.client.renderer.entity.projectile;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import org.confluence.mod.Confluence;
import org.confluence.mod.client.model.entity.ExplicitGeoModel;
import org.confluence.mod.client.renderer.entity.GeoNormalRenderer;
import org.confluence.mod.common.entity.projectile.FlyingKnifeProjectile;

public final class FlyingKnifeRenderer extends GeoNormalRenderer<FlyingKnifeProjectile> {
    public FlyingKnifeRenderer(EntityRendererProvider.Context context) {
        super(context, new ExplicitGeoModel<>(Confluence.asResource("geo/entity/projectile/flying_knife.geo.json"),
                Confluence.asResource("textures/entity/projectile/flying_knife.png"), null));
    }

    @Override
    protected void applyRotations(FlyingKnifeProjectile knife, PoseStack poses, float age, float yaw, float partialTick, float scale) {
        float time = knife.tickCount + partialTick;
        float bladeYaw = Mth.rotLerp(partialTick, knife.yRotO, knife.getYRot());
        float pitch = Mth.rotLerp(partialTick, knife.xRotO, knife.getXRot());
        // 模型刀尖沿局部 -Z，转到实体视线方向后再围绕护手旋转。
        poses.mulPose(Axis.YP.rotationDegrees(180.0F - bladeYaw));
        poses.mulPose(Axis.XP.rotationDegrees(-pitch));
        if (knife.isSpinning()) {
            poses.mulPose(Axis.XP.rotationDegrees(-time * 51.57F));
        } else {
            float hover = knife.getHoverAmount(partialTick);
            // 悬停时刀尖略离开目标面，刀柄轻摆。位移只作用于模型。
            poses.translate(0, 0, hover * (0.13F + 0.025F * Mth.sin(time * 0.16F)));
            poses.mulPose(Axis.ZP.rotationDegrees(hover * 4.0F * Mth.sin(time * 0.11F)));
            poses.mulPose(Axis.XP.rotationDegrees(hover * 1.6F * Mth.sin(time * 0.19F)));
        }
        poses.translate(0, 0, -0.5 / 16.0);
    }
}
