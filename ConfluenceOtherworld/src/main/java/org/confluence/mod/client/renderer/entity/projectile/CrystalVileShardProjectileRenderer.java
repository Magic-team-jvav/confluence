package org.confluence.mod.client.renderer.entity.projectile;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.confluence.mod.Confluence;
import org.confluence.mod.client.effect.ModRenderTypes;
import org.confluence.mod.client.model.entity.GeoNormalModel;
import org.confluence.mod.client.renderer.entity.GeoNegativeVolumeRenderer;
import org.confluence.mod.common.entity.projectile.strip.CrystalVileShardProjectile;
import org.mesdag.portlib.diff.Diff;
import software.bernie.geckolib.core.object.Color;

import java.util.List;

public class CrystalVileShardProjectileRenderer extends GeoNegativeVolumeRenderer<CrystalVileShardProjectile> {
    public CrystalVileShardProjectileRenderer(EntityRendererProvider.Context context) {
        // 实体注册名与资源名并不相同，必须明确指定模型和纹理共同使用的资源路径。
        super(context, new GeoNormalModel<>(Confluence.asResource("crystal_vile_shard_projectile"), true, Confluence.asResource("crystal_vile_shard_projectile").withPrefix("projectile/")));
        setBoneToGlow(List.of("Outline"), List.of("Internal"));
    }

    @Override
    public Color getRenderColor(CrystalVileShardProjectile animatable, float partialTick, int packedLight) {
        return Color.ofRGBA(255, 255, 255, animatable.getAlpha());
    }

    @Override
    public void render(CrystalVileShardProjectile entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        float[] rot = entity.getRot();
        poseStack.pushPose();
        poseStack.translate(0, 0.375F, 0);
        poseStack.mulPose(Axis.YP.rotation(rot[0] + Mth.PI));
        poseStack.mulPose(Axis.XP.rotation(rot[1]));
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, 0xF000F0);
        poseStack.popPose();
    }

    @Diff
    @Override
    protected void applyRotations(CrystalVileShardProjectile animatable, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick) {}

    @Override
    protected RenderType getGlowRenderType(CrystalVileShardProjectile animatable, ResourceLocation texture) {
        return ModRenderTypes.EYES.apply(texture, RenderType.TRANSLUCENT_TRANSPARENCY);
    }
}
