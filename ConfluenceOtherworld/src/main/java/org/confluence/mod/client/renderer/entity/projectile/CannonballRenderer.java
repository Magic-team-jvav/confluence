package org.confluence.mod.client.renderer.entity.projectile;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.confluence.mod.Confluence;
import org.confluence.mod.client.model.entity.projectile.CannonballModel;
import org.confluence.mod.common.entity.projectile.PirateShot;

/// 海盗船长炮弹的专用模型渲染器，替换原先按煤炭物品绘制的 {@code ThrownItemRenderer}。
public class CannonballRenderer extends EntityRenderer<PirateShot> {
    private static final ResourceLocation TEXTURE = Confluence.asResource("textures/entity/cannonball.png");
    /// 模型是 8px 的立方体（0.5 格），比起 0.4 格的碰撞箱略大，缩一点更贴合。
    private static final float SCALE = 0.8F;
    private final CannonballModel model;

    public CannonballRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new CannonballModel(context.bakeLayer(CannonballModel.LAYER_LOCATION));
    }

    @Override
    public ResourceLocation getTextureLocation(PirateShot entity) {
        return TEXTURE;
    }

    @Override
    public void render(PirateShot entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        poseStack.pushPose();
        poseStack.scale(SCALE, SCALE, SCALE);
        model.renderToBuffer(poseStack, bufferSource.getBuffer(model.renderType(TEXTURE)), packedLight, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
    }
}
