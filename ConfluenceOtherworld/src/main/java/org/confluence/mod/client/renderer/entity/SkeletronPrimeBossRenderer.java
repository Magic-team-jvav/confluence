package org.confluence.mod.client.renderer.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.confluence.mod.Confluence;
import org.confluence.mod.client.effect.ModRenderTypes;
import org.confluence.mod.client.model.entity.ExplicitGeoModel;
import org.confluence.mod.common.entity.boss.PrimeDrill;
import org.confluence.mod.common.entity.boss.SkeletronPrime;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.BakedGeoModel;

/// 两阶段共用头部模型，阶段切换时更换贴图。
public class SkeletronPrimeBossRenderer extends PrimeGeoRenderer<SkeletronPrime> {
    // 两阶段与拆分模型共用同一张发光图集。
    static final ResourceLocation GLOW_TEXTURE = Confluence.asResource("textures/entity/boss/skeletron_prime_glow.png");
    private static final ResourceLocation HEAD = Confluence.asResource("geo/entity/boss/skeletron_prime_head.geo.json");
    private static final ResourceLocation PHASE_ONE_TEXTURE = Confluence.asResource("textures/entity/boss/skeletron_prime_phase1.png");
    private static final ResourceLocation PHASE_TWO_TEXTURE = Confluence.asResource("textures/entity/boss/skeletron_prime_phase2.png");

    public SkeletronPrimeBossRenderer(EntityRendererProvider.Context context) {
        super(context, new ExplicitGeoModel<SkeletronPrime>(HEAD, PHASE_ONE_TEXTURE, null) {
            @Override
            public ResourceLocation getTextureResource(SkeletronPrime boss) {
                return texture(boss);
            }
        });
    }

    @Override
    public RenderType getRenderType(SkeletronPrime boss, ResourceLocation texture, MultiBufferSource buffers, float partialTick) {
        return ModRenderTypes.entityNoShadeCull(texture);
    }

    /// 机械表面受击使用火花反馈，不叠加生物受伤红色。
    @Override
    public int getPackedOverlay(SkeletronPrime entity, float u, float partialTick) {
        return OverlayTexture.NO_OVERLAY;
    }

    @Override
    protected boolean usesInterpolatedLight(SkeletronPrime boss) {
        return true;
    }

    @Override
    protected void applyRotations(SkeletronPrime boss, PoseStack pose, float age, float yaw, float partialTick, float scale) {
        super.applyRotations(boss, pose, age, yaw, partialTick, scale);
        float center = boss.getBbHeight() * 0.5F / boss.getScale();
        pose.translate(0, center, 0);
        pose.mulPose(Axis.YP.rotationDegrees(-boss.headYawOffset(partialTick)));
        pose.mulPose(Axis.XP.rotationDegrees(-boss.headPitch(partialTick)));
        pose.translate(0, -center, 0);
    }

    @Override
    protected void adjustPose(PoseStack poseStack, SkeletronPrime boss, BakedGeoModel model, float partialTick) {
        if (boss.isParalyzed()) {
            poseStack.mulPose(Axis.ZP.rotationDegrees(boss.empShake(partialTick)));
            return;
        }
        if (!boss.isSpinning()) return;
        float center = boss.getBbHeight() * 0.5F / boss.getScale();
        poseStack.translate(0, center, 0);
        if (boss.drilling()) {
            poseStack.mulPose(Axis.of(boss.drillAxis().toVector3f()).rotation(PrimeDrill.roll(boss.drillAge(partialTick))));
        } else {
            float yaw = Mth.rotLerp(partialTick, boss.yBodyRotO, boss.yBodyRot) * Mth.DEG_TO_RAD;
            poseStack.mulPose(Axis.of(new Vector3f((float) Math.cos(yaw), 0.0F, (float) Math.sin(yaw))).rotationDegrees((boss.tickCount + partialTick) * 36.0F));
        }
        poseStack.translate(0, -center, 0);
    }

    static ResourceLocation texture(SkeletronPrime boss) {
        return boss != null && boss.isSecondPhase() ? PHASE_TWO_TEXTURE : PHASE_ONE_TEXTURE;
    }
}
