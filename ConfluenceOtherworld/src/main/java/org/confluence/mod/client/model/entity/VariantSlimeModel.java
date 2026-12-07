package org.confluence.mod.client.model.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.geom.ModelPart;
import org.confluence.mod.common.entity.monster.slime.VariantSlime;

/// 变体史莱姆使用同一张灰度纹理，并在渲染时乘上实体同步的颜色。
///
/// `setupAnim` 每帧先于 `renderToBuffer` 执行，因此这里缓存当前实体的颜色；
/// 受伤时原版会传入红色覆盖，仍优先使用原版颜色。
public final class VariantSlimeModel extends BaseSlimeModel<VariantSlime> {
    private final ModelPart right_eye;
    private final ModelPart left_eye;
    private final ModelPart mouth;
    private int tint = -1;

    public VariantSlimeModel(ModelPart root) {
        super(root);
        this.right_eye = root.getChild("right_eye");
        this.left_eye = root.getChild("left_eye");
        this.mouth = root.getChild("mouth");
    }

    @Override
    public void setupAnim(VariantSlime entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        this.tint = entity.getTintColor();
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay,
                               float red, float green, float blue, float alpha) {
        float r = red;
        float g = green;
        float b = blue;
        if (red == 1.0F && green == 1.0F && blue == 1.0F) {
            r = ((tint >> 16) & 0xFF) / 255.0F;
            g = ((tint >> 8) & 0xFF) / 255.0F;
            b = (tint & 0xFF) / 255.0F;
        }
        right_eye.render(poseStack, buffer, packedLight, packedOverlay, r, g, b, alpha);
        left_eye.render(poseStack, buffer, packedLight, packedOverlay, r, g, b, alpha);
        mouth.render(poseStack, buffer, packedLight, packedOverlay, r, g, b, alpha);
    }
}
