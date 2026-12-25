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
        poses.mulPose(Axis.YP.rotationDegrees(Mth.rotLerp(partialTick, knife.yRotO, knife.getYRot())));
        poses.mulPose(Axis.XP.rotationDegrees(-Mth.rotLerp(partialTick, knife.xRotO, knife.getXRot())));
        if (knife.isSpinning())
            poses.mulPose(Axis.XP.rotationDegrees((knife.tickCount + partialTick) * 51.57F));
        // 模型的刀尖朝局部 -Z，绕护手中心旋转。
        poses.mulPose(Axis.YP.rotationDegrees(180));
        poses.translate(0, 0, -0.5 / 16.0);
    }
}
