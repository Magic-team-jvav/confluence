package org.confluence.mod.client.renderer.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.init.ModEffects;

public final class PetrifiedPlayerLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public static final ModelLayerLocation WIDE = new ModelLayerLocation(Confluence.asResource("petrified_player"), "wide");
    public static final ModelLayerLocation SLIM = new ModelLayerLocation(Confluence.asResource("petrified_player"), "slim");
    private static final RenderType STONE = RenderType.entityCutout(Confluence.asResource("textures/block/lihzahrd/lihzahrd_stone.png"));

    private final PlayerModel<AbstractClientPlayer> shell;

    public PetrifiedPlayerLayer(PlayerRenderer renderer, ModelPart root, boolean slim) {
        super(renderer);
        shell = new PlayerModel<>(root, slim);
    }

    public static LayerDefinition createLayer(boolean slim) {
        // 以原贴图的像素尺寸展开 UV，让神庙石材质在玩家模型上平铺。
        return LayerDefinition.create(PlayerModel.createMesh(new CubeDeformation(0.125F), slim), 16, 16);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (player.isInvisible() || player.isSpectator() || !player.hasEffect(ModEffects.TEMPLE_PETRIFICATION.get()))
            return;

        PlayerModel<AbstractClientPlayer> model = getParentModel();
        VertexConsumer buffer = bufferSource.getBuffer(STONE);
        renderPart(shell.hat, model.head, poseStack, buffer, packedLight);
        renderPart(shell.jacket, model.body, poseStack, buffer, packedLight);
        renderPart(shell.leftSleeve, model.leftArm, poseStack, buffer, packedLight);
        renderPart(shell.rightSleeve, model.rightArm, poseStack, buffer, packedLight);
        renderPart(shell.leftPants, model.leftLeg, poseStack, buffer, packedLight);
        renderPart(shell.rightPants, model.rightLeg, poseStack, buffer, packedLight);
    }

    private static void renderPart(ModelPart shell, ModelPart body, PoseStack poseStack, VertexConsumer buffer, int packedLight) {
        if (!body.visible) return;
        shell.copyFrom(body);
        shell.render(poseStack, buffer, packedLight, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
    }
}
