package org.confluence.mod.client.renderer.entity.projectile;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.confluence.mod.Confluence;
import org.confluence.mod.client.model.entity.ExplicitGeoModel;
import org.confluence.mod.client.renderer.entity.GeoNormalRenderer;
import org.confluence.mod.common.entity.projectile.DeerclopsIcePillarProjectile;
import software.bernie.geckolib.cache.object.BakedGeoModel;

/// 使用独眼巨鹿冰刺的专用几何与贴图。
public final class DeerclopsIcePillarRenderer extends GeoNormalRenderer<DeerclopsIcePillarProjectile> {
    private static final ResourceLocation MODEL = Confluence.asResource("geo/entity/proj/ice_pillar.geo.json");
    private static final ResourceLocation TEXTURE = Confluence.asResource("textures/entity/projectile/ice_pillar.png");

    public DeerclopsIcePillarRenderer(EntityRendererProvider.Context context) {
        super(context, new ExplicitGeoModel<>(MODEL, TEXTURE, null));
        shadowRadius = 0.0F;
    }

    @Override
    protected void applyRotations(DeerclopsIcePillarProjectile entity, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick) {
        var direction = entity.getWaveDirection();
        float modelYaw = (float) Math.toDegrees(Math.atan2(-direction.x, -direction.z));
        poseStack.mulPose(Axis.YP.rotationDegrees(modelYaw));
    }

    @Override
    public void preRender(
            PoseStack poseStack, DeerclopsIcePillarProjectile entity, BakedGeoModel model, MultiBufferSource bufferSource,
            VertexConsumer buffer, boolean isReRender, float partialTick, int packedLight, int packedOverlay, float red, float green, float blue, float alpha
    ) {
        float age = entity.tickCount + partialTick;
        for (var section : DeerclopsIcePillarProjectile.SECTIONS) {
            model.getBone(section.bone()).ifPresent(bone -> {
                boolean visible = entity.isVisible(section, age);
                bone.setHidden(!visible);
                bone.setPosY(visible ? entity.heightOffset(section) * 16 : 0);
            });
        }
        super.preRender(poseStack, entity, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, red, green, blue, alpha);
    }
}
