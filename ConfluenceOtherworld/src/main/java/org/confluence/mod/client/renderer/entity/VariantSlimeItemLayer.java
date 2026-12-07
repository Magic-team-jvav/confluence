package org.confluence.mod.client.renderer.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.confluence.mod.client.model.entity.BaseSlimeModel;
import org.confluence.mod.common.entity.monster.slime.VariantSlime;

/// 把变体史莱姆“装着”的物品画在身体里，复刻泰拉史莱姆体内能看到额外掉落的表现。
///
/// 该层必须排在 {@link BaseSlimeOuterLayer} 之前：内核 → 内容物 → 半透明外壳，
/// 这样物品会被外壳罩住，看起来像在史莱姆体内。
public final class VariantSlimeItemLayer extends RenderLayer<VariantSlime, BaseSlimeModel<VariantSlime>> {
    private final ItemRenderer itemRenderer;

    public VariantSlimeItemLayer(RenderLayerParent<VariantSlime, BaseSlimeModel<VariantSlime>> parent, ItemRenderer itemRenderer) {
        super(parent);
        this.itemRenderer = itemRenderer;
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, VariantSlime slime,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        ItemStack carried = slime.getCarriedStack();
        if (carried.isEmpty() || slime.isInvisible()) return;
        poseStack.pushPose();
        poseStack.mulPose(Axis.ZP.rotation(Mth.PI));
        poseStack.translate(0.0F, -1.35, 0.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees((slime.tickCount + partialTick) * 6.0F));
        itemRenderer.renderStatic(carried, ItemDisplayContext.GROUND, packedLight, OverlayTexture.NO_OVERLAY, poseStack, bufferSource, slime.level(), slime.getId());
        poseStack.popPose();
    }
}
