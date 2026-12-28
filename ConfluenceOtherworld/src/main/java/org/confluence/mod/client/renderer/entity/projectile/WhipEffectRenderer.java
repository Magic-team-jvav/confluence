package org.confluence.mod.client.renderer.entity.projectile;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.model.SpiderModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.entity.projectile.whip.WhipEffectProjectile;
import org.confluence.mod.common.entity.projectile.whip.WhipEffectProjectile.Kind;

public final class WhipEffectRenderer extends EntityRenderer<WhipEffectProjectile> {
    /// TODO 美术：为蛛网鞭蜘蛛、冷鞭雪花、星坠陨星、花瓣和星座之星补齐独立素材，替换共用资源。
    private static final ResourceLocation SPIDER = ResourceLocation.tryParse("textures/entity/spider/spider.png");
    private static final ResourceLocation SNOW = Confluence.asResource("textures/particle/snow/particle_0.png");
    private static final ResourceLocation METEOR = ResourceLocation.tryParse("textures/item/fire_charge.png");
    private static final ResourceLocation PETAL = Confluence.asResource("textures/particle/flower_petal.png");
    private static final ResourceLocation STAR = Confluence.asResource("textures/entity/projectile/hallow_star_projectile.png");

    private final SpiderModel<WhipEffectProjectile> spider;

    public WhipEffectRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.spider = new SpiderModel<>(context.bakeLayer(ModelLayers.SPIDER));
    }

    @Override
    public ResourceLocation getTextureLocation(WhipEffectProjectile shot) {
        return switch (shot.kind()) {
            case SPIDER -> SPIDER;
            case SNOWFLAKE -> SNOW;
            case METEOR -> METEOR;
            case PETAL -> PETAL;
            case STAR -> STAR;
            case REAP, BEAM -> MissingTextureAtlasSprite.getLocation();
        };
    }

    @Override
    public void render(WhipEffectProjectile shot, float yaw, float partialTick, PoseStack poses, MultiBufferSource buffers, int light) {
        Kind kind = shot.kind();
        // TODO 美术：私有物之眼、暗黑收割镰刀缺少专用素材，目前只显示攻击粒子。
        if (kind == Kind.REAP || kind == Kind.BEAM) return;
        float age = shot.tickCount + partialTick;
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(getTextureLocation(shot)));
        poses.pushPose();
        if (kind == Kind.SPIDER) {
            poses.scale(-0.4F, -0.4F, 0.4F);
            poses.translate(0, -1.2, 0);
            spider.setupAnim(shot, age, 0.7F, age, 0, 0);
            spider.renderToBuffer(poses, buffer, light, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
        } else {
            poses.mulPose(entityRenderDispatcher.cameraOrientation());
            poses.mulPose(Axis.ZP.rotationDegrees(age * 15));
            float size = kind == Kind.METEOR ? 0.6F : kind == Kind.PETAL ? 0.18F : 0.35F;
            PoseStack.Pose pose = poses.last();
            vertex(buffer, pose, -size, -size, 0, 1);
            vertex(buffer, pose, size, -size, 1, 1);
            vertex(buffer, pose, size, size, 1, 0);
            vertex(buffer, pose, -size, size, 0, 0);
        }
        poses.popPose();
    }

    private static void vertex(VertexConsumer buffer, PoseStack.Pose pose, float x, float y, float u, float v) {
        buffer.vertex(pose.pose(), x, y, 0).color(255, 255, 255, 255).uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(pose.normal(), 0, 0, 1).endVertex();
    }
}
