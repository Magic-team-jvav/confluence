package org.confluence.mod.client.renderer.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import org.confluence.mod.common.entity.monster.SnowFlinx;
import org.confluence.mod.common.init.entity.MonsterEntities;
import software.bernie.geckolib.cache.object.BakedGeoModel;

public final class SnowFlinxMonsterRenderer extends GeoNormalRenderer<SnowFlinx> {
    public SnowFlinxMonsterRenderer(EntityRendererProvider.Context context) {
        super(context, MonsterEntities.SNOW_FLINX.getId());
    }

    @Override
    protected void adjustPose(PoseStack poseStack, SnowFlinx flinx, BakedGeoModel model, float partialTick) {
        float angle = flinx.tumbleAngle(partialTick);
        if (angle == 0) return;
        float center = flinx.getBbHeight() * 0.5F;
        poseStack.translate(0, center, 0);
        poseStack.mulPose(Axis.XP.rotationDegrees(angle));
        poseStack.translate(0, -center, 0);
    }
}
