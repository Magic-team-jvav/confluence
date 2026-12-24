package org.confluence.mod.client.renderer.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import org.confluence.mod.Confluence;
import org.confluence.mod.client.model.entity.ExplicitGeoModel;
import org.confluence.mod.client.renderer.entity.slime.GeoSlimeRenderer;
import org.confluence.mod.common.entity.mount.AbstractMountEntity;
import org.confluence.mod.common.entity.mount.ChargingMountEntity;
import org.confluence.mod.common.entity.mount.RideableSlimeMountEntity;
import software.bernie.geckolib.animatable.GeoEntity;

public final class MountGeoRenderer<T extends AbstractMountEntity & GeoEntity> extends GeoNormalRenderer<T> {
    public MountGeoRenderer(EntityRendererProvider.Context context, ExplicitGeoModel<T> model) {
        super(context, model);
    }

    /// 只有史莱姆坐骑使用胶体分层，朝向与普通坐骑共用骑手插值。
    public static GeoNormalRenderer<RideableSlimeMountEntity> slime(EntityRendererProvider.Context context) {
        ExplicitGeoModel<RideableSlimeMountEntity> model = new ExplicitGeoModel<>(
                Confluence.asResource("geo/entity/rideable/rideable_slime.geo.json"),
                Confluence.asResource("textures/entity/rideable/rideable_slime.png"),
                Confluence.asResource("animations/entity/rideable/rideable_slime.animation.json")
        );
        return new GeoSlimeRenderer<>(context, model, 1) {
            @Override
            protected void applyRotations(RideableSlimeMountEntity mount, PoseStack poses, float age, float yaw, float partialTick, float scale) {
                super.applyRotations(mount, poses, age, riderYaw(mount, partialTick), partialTick, scale);
            }
        }.withScale(2.4F).setShadowRadius(0.35F);
    }

    @Override
    protected float getRenderYaw(T mount, float partialTick) {
        if (mount instanceof ChargingMountEntity chargingMount)
            return chargingMount.getRenderBodyYaw(partialTick);
        return riderYaw(mount, partialTick);
    }

    private static float riderYaw(AbstractMountEntity mount, float partialTick) {
        return mount.getFirstPassenger() instanceof Player player ? player.getViewYRot(partialTick)
                : Mth.rotLerp(partialTick, mount.yRotO, mount.getYRot());
    }

    @Override
    protected void applyRotations(T mount, PoseStack poseStack, float ageInTicks, float ignoredBodyYaw, float partialTick, float nativeScale) {
        super.applyRotations(mount, poseStack, ageInTicks, getRenderYaw(mount, partialTick), partialTick, nativeScale);
        if (mount.tiltsWithMovement()) {
            poseStack.mulPose(Axis.XP.rotationDegrees(Mth.rotLerp(partialTick, mount.xRotO, mount.getXRot())));
        }
        if (mount instanceof ChargingMountEntity chargingMount) {
            poseStack.mulPose(Axis.ZP.rotationDegrees(chargingMount.getRenderBank(partialTick)));
        }
    }

    @Override
    public MountGeoRenderer<T> withScale(float scale) {
        super.withScale(scale);
        return this;
    }

    @Override
    public MountGeoRenderer<T> setShadowRadius(float shadowRadius) {
        super.setShadowRadius(shadowRadius);
        return this;
    }
}
